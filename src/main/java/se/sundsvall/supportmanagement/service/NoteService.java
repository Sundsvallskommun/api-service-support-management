package se.sundsvall.supportmanagement.service;

import generated.se.sundsvall.eventlog.EventType;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.model.note.FindNotesRequest;
import se.sundsvall.supportmanagement.api.model.note.FindNotesResponse;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.model.RevisionResult;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.RW;
import static generated.se.sundsvall.eventlog.EventType.CREATE;
import static generated.se.sundsvall.eventlog.EventType.DELETE;
import static generated.se.sundsvall.eventlog.EventType.UPDATE;
import static java.util.Collections.emptyList;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
import static se.sundsvall.supportmanagement.Constants.EVENT_LOG_CREATE_ERRAND_NOTE;
import static se.sundsvall.supportmanagement.Constants.EVENT_LOG_DELETE_ERRAND_NOTE;
import static se.sundsvall.supportmanagement.Constants.EVENT_LOG_UPDATE_ERRAND_NOTE;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;
import static se.sundsvall.supportmanagement.integration.db.NoteRepository.NEWEST_FIRST;
import static se.sundsvall.supportmanagement.integration.db.specification.NoteSpecification.ofErrand;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toFindNotesResponse;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toNote;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toNoteEntity;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.updateNoteEntity;
import static se.sundsvall.supportmanagement.service.util.ETagUtil.validateIfMatch;
import static se.sundsvall.supportmanagement.service.util.ServiceUtil.getCallerIdentity;

/**
 * The notes of an errand, stored in SupportManagement.
 * <p>
 * A note is reached through its errand and never past it: the errand is fetched and authorized first, and the note is
 * then looked up by namespace, municipality, errand and id together. Asking for a note of another errand is answered
 * with 404.
 * <p>
 * A write names its caller in the {@code X-Sent-By} header, and is refused with 400 before anything is read when it
 * does
 * not. The caller is stored as the author of the note, or of the change to it.
 * <p>
 * The errand is left alone: a note is a resource of its own with a version of its own, and a change to a note moves
 * neither the version nor the modified time of the errand.
 * <p>
 * Creating a note, changing it and deleting it each write an event in the history of the errand, with the subtype
 * {@code NOTE} and the notifications of {@link EventService#createErrandNoteEvent}. Creating and changing a note also
 * write a revision of it, which the event points at, and a patch that changes nothing writes neither. Deleting a note
 * removes its revisions along with it, and its event, written once the note is gone, points at the latest of them. The
 * events of a deleted note stay in the history of the errand, while the revisions they point at can no longer be read.
 * An event log that answers with an error leaves the note as it was written, while a failure to store the
 * notifications of the event rolls the change of the note back.
 * <p>
 * The attachments of a note are attachments of the errand that the note links to. Linking one and unlinking one are
 * changes of the note, written like any other change of it, and the attachment itself stays on the errand. An
 * attachment a note links cannot be removed from the errand until the note unlinks it.
 * <p>
 * Linking and unlinking need read/write access to the notes of the errand and no access to its attachments, while
 * storing a new attachment through the note needs read/write access to the attachments of the errand as well. A note
 * shows what the errand holds about the attachments it links, without their content, to anyone who may read the note.
 */
@Service
public class NoteService {

	private static final Logger LOG = LoggerFactory.getLogger(NoteService.class);
	static final String NOTE_NOT_FOUND = "A note with id '%s' could not be found in errand with id '%s'";
	private static final String MISSING_CALLER = "A note can only be written by a caller named in the '%s' header";

	private final NoteRepository noteRepository;
	private final NoteValidator noteValidator;
	private final AccessControlService accessControlService;
	private final RevisionService revisionService;
	private final EventService eventService;
	private final ArtefactAttachmentService artefactAttachmentService;

	NoteService(final NoteRepository noteRepository, final NoteValidator noteValidator, final AccessControlService accessControlService, final RevisionService revisionService,
		final EventService eventService, final ArtefactAttachmentService artefactAttachmentService) {
		this.noteRepository = noteRepository;
		this.noteValidator = noteValidator;
		this.accessControlService = accessControlService;
		this.revisionService = revisionService;
		this.eventService = eventService;
		this.artefactAttachmentService = artefactAttachmentService;
	}

	@Transactional
	public String createNote(final String namespace, final String municipalityId, final String errandId, final Note note) {
		final var caller = requireCaller();
		final var errandEntity = accessControlService.getErrand(namespace, municipalityId, errandId, true, ProtectedResource.NOTE, RW);
		noteValidator.validateCategory(namespace, municipalityId, note.getCategory());

		final var entity = noteRepository.saveAndFlush(toNoteEntity(note, errandEntity, namespace, municipalityId).withCreatedBy(caller));
		createNoteEvent(CREATE, EVENT_LOG_CREATE_ERRAND_NOTE, errandEntity, entity.getId(), revisionService.createNoteRevision(entity));

		return entity.getId();
	}

	@Transactional(readOnly = true)
	public Note readNote(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.NOTE, LR);
		return toNote(findNoteOrElseThrow(namespace, municipalityId, errandId, noteId));
	}

	/**
	 * Finds a page of the notes of an errand, newest first, narrowed to the values the request carries. A page past the
	 * last one holds no notes, and for a page whose offset does not fit an int only the total is counted, without fetching
	 * the page.
	 */
	@Transactional(readOnly = true)
	public FindNotesResponse findNotes(final String namespace, final String municipalityId, final String errandId, final FindNotesRequest request) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.NOTE, LR);

		final var specification = ofErrand(namespace, municipalityId, errandId, request.getRole(), request.getCategory());
		final var pageable = PageRequest.of(request.getPage() - 1, request.getLimit(), NEWEST_FIRST);

		return toFindNotesResponse(pageable.getOffset() > Integer.MAX_VALUE
			? new PageImpl<>(emptyList(), pageable, noteRepository.count(specification))
			: noteRepository.findAll(specification, pageable));
	}

	/**
	 * Applies the fields the patch carries. A category the patch changes to must be one the namespace has registered,
	 * while the category the note already holds is accepted as it is, and an empty category removes it. Only a patch that
	 * changes the note sets its modifier and its modified time, moves its version, and writes a revision and an event. The
	 * first change of a note without revisions writes revision 0, and an event without a previous revision.
	 */
	@Transactional
	public Note updateNote(final String namespace, final String municipalityId, final String errandId, final String noteId, final String ifMatch, final Note note) {
		final var change = lockForChange(namespace, municipalityId, errandId, noteId);
		final var entity = change.note();
		logMissingIfMatch(ifMatch, "PATCH", namespace, municipalityId, errandId, noteId);
		validateIfMatch(ifMatch, entity.getVersion());
		ofNullable(note.getCategory())
			.filter(not(String::isEmpty))
			.filter(category -> !category.equals(entity.getCategory()))
			.ifPresent(category -> noteValidator.validateCategory(namespace, municipalityId, category));

		final var before = toNote(entity);
		updateNoteEntity(entity, note);
		final var saved = before.equals(toNote(entity)) ? noteRepository.saveAndFlush(entity) : saveChange(change);

		return toNote(saved);
	}

	/**
	 * Deletes the note and its revisions, so that nothing of what the note held is kept, and then writes the event of the
	 * deletion, which points at the latest revision the note had, if any. The events of the note stay in the history of the
	 * errand, and the revisions they point at can no longer be read.
	 */
	@Transactional
	public void deleteNote(final String namespace, final String municipalityId, final String errandId, final String noteId, final String ifMatch) {
		final var change = lockForChange(namespace, municipalityId, errandId, noteId);
		final var errandEntity = change.errandEntity();
		final var entity = change.note();
		logMissingIfMatch(ifMatch, "DELETE", namespace, municipalityId, errandId, noteId);
		validateIfMatch(ifMatch, entity.getVersion());

		final var latestRevision = revisionService.getLatestNoteRevision(entity);
		// The removal of the revisions detaches the errand, and the event is built from its external tags
		Hibernate.initialize(errandEntity.getExternalTags());

		noteRepository.delete(entity);
		revisionService.deleteNoteRevisions(namespace, municipalityId, noteId);

		createNoteEvent(DELETE, EVENT_LOG_DELETE_ERRAND_NOTE, errandEntity, noteId, new RevisionResult(null, latestRevision));
	}

	/**
	 * Stores the file as an attachment of the errand and links it to the note. Storing it needs read/write access to the
	 * attachments of the errand besides that to its notes, and writes the revision and the event of the errand that any
	 * new attachment of the errand writes. Linking it is a change of the note.
	 *
	 * @return the id of the attachment.
	 */
	@Transactional
	public String createNoteAttachment(final String namespace, final String municipalityId, final String errandId, final String noteId, final MultipartFile file) {
		final var change = lockForChange(namespace, municipalityId, errandId, noteId);

		final var attachmentId = artefactAttachmentService.uploadAndLink(namespace, municipalityId, errandId, file, change.note().getAttachments());
		saveChange(change);

		return attachmentId;
	}

	/**
	 * Links an attachment of the errand to the note, as a change of the note. An attachment the errand does not have is
	 * answered with 404, and one the note already links with 409.
	 */
	@Transactional
	public ErrandAttachment linkNoteAttachment(final String namespace, final String municipalityId, final String errandId, final String noteId, final String attachmentId) {
		final var change = lockForChange(namespace, municipalityId, errandId, noteId);

		final var attachment = artefactAttachmentService.link(namespace, municipalityId, errandId, attachmentId, change.note().getAttachments());
		saveChange(change);

		return attachment;
	}

	/**
	 * Removes the link between the note and the attachment, as a change of the note, and leaves the attachment on the
	 * errand. An attachment the note does not link is answered with 404.
	 */
	@Transactional
	public void unlinkNoteAttachment(final String namespace, final String municipalityId, final String errandId, final String noteId, final String attachmentId) {
		final var change = lockForChange(namespace, municipalityId, errandId, noteId);

		artefactAttachmentService.unlink(attachmentId, change.note().getAttachments());
		saveChange(change);
	}

	/**
	 * Starts a change of a note: names the caller, locks the errand for the change and finds the note. A request naming no
	 * caller is answered with 400 before anything is read, a caller without read/write access to the notes of the errand
	 * with 403, and an errand or a note that cannot be found with 404.
	 */
	private NoteChange lockForChange(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		final var caller = requireCaller();
		final var errandEntity = accessControlService.getErrand(namespace, municipalityId, errandId, true, ProtectedResource.NOTE, RW);
		return new NoteChange(caller, errandEntity, findNoteOrElseThrow(namespace, municipalityId, errandId, noteId));
	}

	/**
	 * Saves the change of the note. The caller becomes its modifier and its modified time is set, which moves its version.
	 * A revision of the note is then written, with an event pointing at it, unless the note is as its latest revision
	 * holds it.
	 */
	private NoteEntity saveChange(final NoteChange change) {
		final var entity = change.note();
		entity.setModifiedBy(change.caller());
		entity.markModified();

		final var saved = noteRepository.saveAndFlush(entity);
		ofNullable(revisionService.createNoteRevision(saved))
			.ifPresent(revisions -> createNoteEvent(UPDATE, EVENT_LOG_UPDATE_ERRAND_NOTE, change.errandEntity(), saved.getId(), revisions));

		return saved;
	}

	/**
	 * Writes the event of a note in the history of its errand, and notifies those it is to notify. An event log that
	 * answers with an error, or an event that cannot be built, is logged and leaves the note as it was written. A failure
	 * to store the notifications of the event rolls the change of the note back with it.
	 *
	 * @param revisions the revision the event points at and the one before it, either of them null.
	 */
	private void createNoteEvent(final EventType eventType, final String message, final ErrandEntity errandEntity, final String noteId, final RevisionResult revisions) {
		try {
			eventService.createErrandNoteEvent(eventType, message, errandEntity.getId(), errandEntity, noteId, revisions.latest(), revisions.previous());
		} catch (final Exception e) {
			LOG.warn("Failed to log {} note event for errand {} note {}: {}", eventType, sanitizeForLogging(errandEntity.getId()), sanitizeForLogging(noteId), sanitizeForLogging(e.getMessage()));
		}
	}

	/**
	 * The identity of the caller writing the note, as the {@code X-Sent-By} header names it.
	 *
	 * @throws se.sundsvall.dept44.problem.ThrowableProblem 400 when the request names no caller.
	 */
	private static String requireCaller() {
		return ofNullable(getCallerIdentity())
			.filter(not(String::isBlank))
			.orElseThrow(() -> Problem.valueOf(BAD_REQUEST, MISSING_CALLER.formatted(SENT_BY_HEADER)));
	}

	private NoteEntity findNoteOrElseThrow(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		return noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(namespace, municipalityId, errandId, noteId)
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, NOTE_NOT_FOUND.formatted(noteId, errandId)));
	}

	private void logMissingIfMatch(final String ifMatch, final String method, final String namespace, final String municipalityId, final String errandId, final String noteId) {
		if (ifMatch == null) {
			LOG.debug("{} /errands/{}/errand-notes/{} received without If-Match header (namespace={}, municipalityId={})", method, sanitizeForLogging(errandId), sanitizeForLogging(noteId),
				sanitizeForLogging(namespace), sanitizeForLogging(municipalityId));
		}
	}

	/**
	 * A change of a note under way: the caller making it, the errand of the note, locked for the change, and the note.
	 */
	private record NoteChange(String caller, ErrandEntity errandEntity, NoteEntity note) {}
}
