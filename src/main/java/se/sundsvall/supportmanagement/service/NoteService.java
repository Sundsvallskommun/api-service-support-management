package se.sundsvall.supportmanagement.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.api.model.note.FindNotesRequest;
import se.sundsvall.supportmanagement.api.model.note.FindNotesResponse;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.RW;
import static java.util.Collections.emptyList;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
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
 */
@Service
public class NoteService {

	private static final Logger LOG = LoggerFactory.getLogger(NoteService.class);
	private static final String NOTE_NOT_FOUND = "A note with id '%s' could not be found in errand with id '%s'";
	private static final String MISSING_CALLER = "A note can only be written by a caller named in the '%s' header";

	private final NoteRepository noteRepository;
	private final NoteValidator noteValidator;
	private final AccessControlService accessControlService;

	NoteService(final NoteRepository noteRepository, final NoteValidator noteValidator, final AccessControlService accessControlService) {
		this.noteRepository = noteRepository;
		this.noteValidator = noteValidator;
		this.accessControlService = accessControlService;
	}

	@Transactional
	public String createNote(final String namespace, final String municipalityId, final String errandId, final Note note) {
		final var caller = requireCaller();
		final var errandEntity = accessControlService.getErrand(namespace, municipalityId, errandId, true, ProtectedResource.NOTE, RW);
		noteValidator.validateCategory(namespace, municipalityId, note.getCategory());

		return noteRepository.save(toNoteEntity(note, errandEntity, namespace, municipalityId).withCreatedBy(caller)).getId();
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
	 * changes the note sets its modifier and its modified time, and moves its version.
	 */
	@Transactional
	public Note updateNote(final String namespace, final String municipalityId, final String errandId, final String noteId, final String ifMatch, final Note note) {
		final var caller = requireCaller();
		accessControlService.getErrand(namespace, municipalityId, errandId, true, ProtectedResource.NOTE, RW);

		final var entity = findNoteOrElseThrow(namespace, municipalityId, errandId, noteId);
		logMissingIfMatch(ifMatch, "PATCH", namespace, municipalityId, errandId, noteId);
		validateIfMatch(ifMatch, entity.getVersion());
		ofNullable(note.getCategory())
			.filter(not(String::isEmpty))
			.filter(category -> !category.equals(entity.getCategory()))
			.ifPresent(category -> noteValidator.validateCategory(namespace, municipalityId, category));

		final var before = toNote(entity);
		updateNoteEntity(entity, note);
		if (!before.equals(toNote(entity))) {
			entity.setModifiedBy(caller);
			entity.markModified();
		}

		return toNote(noteRepository.saveAndFlush(entity));
	}

	@Transactional
	public void deleteNote(final String namespace, final String municipalityId, final String errandId, final String noteId, final String ifMatch) {
		requireCaller();
		accessControlService.getErrand(namespace, municipalityId, errandId, true, ProtectedResource.NOTE, RW);

		final var entity = findNoteOrElseThrow(namespace, municipalityId, errandId, noteId);
		logMissingIfMatch(ifMatch, "DELETE", namespace, municipalityId, errandId, noteId);
		validateIfMatch(ifMatch, entity.getVersion());

		noteRepository.delete(entity);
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
}
