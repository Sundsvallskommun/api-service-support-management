package se.sundsvall.supportmanagement.service;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ContainerNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flipkart.zjsonpatch.DiffFlags;
import com.flipkart.zjsonpatch.JsonDiff;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.api.model.revision.DifferenceResponse;
import se.sundsvall.supportmanagement.api.model.revision.Operation;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;
import se.sundsvall.supportmanagement.integration.db.RevisionRepository;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.IdProjection;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;
import se.sundsvall.supportmanagement.integration.notes.NotesClient;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.mapper.ErrandNoteMapper;
import se.sundsvall.supportmanagement.service.mapper.RevisionMapper;
import se.sundsvall.supportmanagement.service.model.RevisionResult;
import tools.jackson.databind.ObjectMapper;

import static com.flipkart.zjsonpatch.DiffFlags.ADD_ORIGINAL_VALUE_ON_REPLACE;
import static com.flipkart.zjsonpatch.DiffFlags.OMIT_COPY_OPERATION;
import static com.flipkart.zjsonpatch.DiffFlags.OMIT_MOVE_OPERATION;
import static com.jayway.jsonpath.Configuration.defaultConfiguration;
import static com.jayway.jsonpath.Option.SUPPRESS_EXCEPTIONS;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static org.apache.commons.lang3.ObjectUtils.anyNull;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
import static se.sundsvall.supportmanagement.model.enums.ErrandLifecycle.ACTIVE;
import static se.sundsvall.supportmanagement.service.mapper.RevisionMapper.toRevision;
import static se.sundsvall.supportmanagement.service.mapper.RevisionMapper.toRevisionEntity;

@Service
public class RevisionService {

	private static final com.fasterxml.jackson.databind.ObjectMapper JACKSON2_MAPPER = new com.fasterxml.jackson.databind.ObjectMapper();

	private static final EnumSet<DiffFlags> DIFF_SETTINGS = EnumSet.of(ADD_ORIGINAL_VALUE_ON_REPLACE, OMIT_COPY_OPERATION, OMIT_MOVE_OPERATION);

	private static final Configuration JSONPATH_CONFIG = defaultConfiguration().addOptions(SUPPRESS_EXCEPTIONS);

	private static final Logger LOG = LoggerFactory.getLogger(RevisionService.class);

	/** The attributes left out when two snapshots are compared or diffed, whether a snapshot carries them or not. */
	private static final List<String> EXCLUDED_ATTRIBUTES = List.of("$..stakeholders[*].id", "$..attachments[*].id", "$..attachments[*].file", "$..attachments[*].sequenceNumber", "$..modified",
		"$..touched", "$..labels[*].metadataLabel", "$.tempPreviousStatus");

	/** The collections of an errand with no order of their own, each with the field its elements are sorted by. */
	private static final Map<String, String> UNORDERED_COLLECTIONS = Map.of(
		"labels", "metadataLabelId",
		"accessLabels", "metadataLabelId",
		"externalTags", "key");

	private static final String LIFECYCLE_ATTRIBUTE = "lifecycle";
	private static final String ATTACHMENTS_ATTRIBUTE = "attachments";
	private static final String RECEIVED_ATTRIBUTE = "received";
	private static final String CREATED_ATTRIBUTE = "created";

	private static final String COMPARISON_ERROR_LOG_MESSAGE = "An error occurred during comparison";

	private static final String COMPARISON_ERROR_PROBLEM = "An error occurred when comparing version %s to version %s of entityId '%s'";

	private static final String VERSION_DOES_NOT_EXIST = "The version requested for the %s revision does not exist";

	private final AccessControlService accessControlService;

	private final RevisionRepository revisionRepository;

	private final ObjectMapper objectMapper;

	private final NotesClient notesClient;
	private final ErrandNoteService errandNoteService;
	private final ChunkedDeleter chunkedDeleter;
	private final NoteRepository noteRepository;

	public RevisionService(final AccessControlService accessControlService,
		final RevisionRepository revisionRepository, final ObjectMapper objectMapper,
		final NotesClient notesClient, final ErrandNoteService errandNoteService,
		final ChunkedDeleter chunkedDeleter, final NoteRepository noteRepository) {
		this.accessControlService = accessControlService;
		this.revisionRepository = revisionRepository;
		this.objectMapper = objectMapper;
		this.notesClient = notesClient;
		this.errandNoteService = errandNoteService;
		this.chunkedDeleter = chunkedDeleter;
		this.noteRepository = noteRepository;
	}

	/**
	 * Create a new revision.
	 * <p>
	 * A new revision will be created if: - the last revisions serialized-snapshot differs from the current (i.e. provided)
	 * entity. - no previous revisions exist for the provided entity.
	 *
	 * @param  entity the entity that will have a new revision.
	 * @return        the created revision.
	 */
	@Transactional
	public RevisionResult createErrandRevision(final ErrandEntity entity) {
		return createRevision(toRevisionEntity(entity));
	}

	/**
	 * Creates a revision of a note stored in SupportManagement, when the note differs from its latest revision or has none.
	 * The snapshots are compared, and the revisions numbered, as for {@link #createErrandRevision(ErrandEntity)}.
	 *
	 * @param  entity the note, as saved.
	 * @return        the revision written and the one before it, which is null for revision 0. Null when the note is as its
	 *                latest revision has it, and no revision is written.
	 */
	@Transactional
	public RevisionResult createNoteRevision(final NoteEntity entity) {
		return createRevision(toRevisionEntity(entity));
	}

	/**
	 * Writes the revision as revision 0 of an entity without revisions, or as the version after the latest one when its
	 * snapshot differs from that of the latest one.
	 *
	 * @param  newRevision the revision to write, without a version.
	 * @return             the revision written and the one before it, or null when nothing was written.
	 */
	private RevisionResult createRevision(final RevisionEntity newRevision) {
		final var lastRevision = revisionRepository.findFirstByNamespaceAndMunicipalityIdAndEntityIdOrderByVersionDesc(newRevision.getNamespace(), newRevision.getMunicipalityId(),
			newRevision.getEntityId());

		if (lastRevision.isPresent() && jsonEquals(newRevision.getSerializedSnapshot(), lastRevision.get().getSerializedSnapshot())) {
			return null;
		}

		newRevision.setVersion(lastRevision.map(revision -> revision.getVersion() + 1).orElse(0));
		return new RevisionResult(lastRevision.map(RevisionMapper::toRevision).orElse(null), toRevision(revisionRepository.save(newRevision)));
	}

	private boolean jsonEquals(final String currentSnapshot, final String previousSnapshot) {
		if (anyNull(currentSnapshot, previousSnapshot)) {
			return false;
		}

		try {
			return withoutEmptyCollections(toJsonNode(currentSnapshot)).equals(withoutEmptyCollections(toJsonNode(previousSnapshot)));
		} catch (final Exception e) { // If something fails, log and return the json objects as unequal to force creation of a new revision
			LOG.error(COMPARISON_ERROR_LOG_MESSAGE, e);
		}

		return false;
	}

	/**
	 * Returns all existing revisions for an errand.
	 *
	 * @param  errandId id of the errand to fetch revisions for.
	 * @return          a list of Revision objects containing information on every revision of the errand.
	 */
	@Transactional(readOnly = true)
	public List<Revision> getErrandRevisions(final String namespace, final String municipalityId, final String errandId) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.REVISION, LR);

		return RevisionMapper.toRevisions(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(namespace, municipalityId, errandId));
	}

	/**
	 * Removes every revision of an errand. No access check is made here; any authorization is up to the caller.
	 * <p>
	 * The ids are read first and the revisions removed a chunk at a time, without loading them. This empties the
	 * persistence context as it goes, so an entity a caller was holding may be detached once this returns.
	 *
	 * @param namespace      namespace of the errand.
	 * @param municipalityId id of the municipality of the errand.
	 * @param errandId       id of the errand to remove the revisions of.
	 */
	@Transactional
	public void deleteErrandRevisions(final String namespace, final String municipalityId, final String errandId) {
		final var count = deleteRevisions(revisionRepository.findIdsByNamespaceAndMunicipalityIdAndEntityId(namespace, municipalityId, errandId));

		LOG.debug("Removed {} revisions for errand {} in namespace {} for municipality {}", count, sanitizeForLogging(errandId), sanitizeForLogging(namespace), sanitizeForLogging(municipalityId));
	}

	/**
	 * Removes every revision of a note stored in SupportManagement. No access check is made here; any authorization is up
	 * to the caller.
	 * <p>
	 * The revisions are removed as {@link #deleteErrandRevisions(String, String, String)} removes those of an errand, so
	 * an entity a caller was holding may be detached once this returns.
	 *
	 * @param namespace      namespace of the note.
	 * @param municipalityId id of the municipality of the note.
	 * @param noteId         id of the note to remove the revisions of.
	 */
	@Transactional
	public void deleteNoteRevisions(final String namespace, final String municipalityId, final String noteId) {
		final var count = deleteRevisions(revisionRepository.findIdsByNamespaceAndMunicipalityIdAndEntityId(namespace, municipalityId, noteId));

		LOG.debug("Removed {} revisions for note {} in namespace {} for municipality {}", count, sanitizeForLogging(noteId), sanitizeForLogging(namespace), sanitizeForLogging(municipalityId));
	}

	/**
	 * Removes every revision of every note an errand has stored in SupportManagement. No access check is made here; any
	 * authorization is up to the caller.
	 * <p>
	 * The notes are found through the errand, so this is to be called while they are still there, before the errand is
	 * removed. The revisions are removed as {@link #deleteErrandRevisions(String, String, String)} removes those of an
	 * errand, so an entity a caller was holding may be detached once this returns.
	 *
	 * @param namespace      namespace of the errand.
	 * @param municipalityId id of the municipality of the errand.
	 * @param errandId       id of the errand to remove the revisions of the notes of.
	 */
	@Transactional
	public void deleteNoteRevisionsOfErrand(final String namespace, final String municipalityId, final String errandId) {
		final var noteIds = idsOf(noteRepository.findIdsByNamespaceAndMunicipalityIdAndErrandEntityId(namespace, municipalityId, errandId));
		if (noteIds.isEmpty()) {
			return;
		}

		final var count = deleteRevisions(revisionRepository.findIdsByNamespaceAndMunicipalityIdAndEntityIdIn(namespace, municipalityId, noteIds));

		LOG.debug("Removed {} revisions of {} notes for errand {} in namespace {} for municipality {}", count, noteIds.size(), sanitizeForLogging(errandId), sanitizeForLogging(namespace),
			sanitizeForLogging(municipalityId));
	}

	/**
	 * Removes the revisions a chunk at a time, without loading them.
	 *
	 * @return how many revisions were removed.
	 */
	private int deleteRevisions(final List<IdProjection> revisionIds) {
		final var ids = idsOf(revisionIds);
		chunkedDeleter.deleteInChunks(ids, revisionRepository::deleteAllByIdInBatch);
		return ids.size();
	}

	private static List<String> idsOf(final List<IdProjection> projections) {
		return projections.stream()
			.map(IdProjection::getId)
			.toList();
	}

	/**
	 * Returns the latest (current) revision of the errand
	 *
	 * @param  entity Errand entity.
	 * @return        the latest revision for the errand or null if errand does not exist.
	 */
	@Transactional(readOnly = true)
	public Revision getLatestErrandRevision(final ErrandEntity entity) {
		return getLatestRevision(entity.getNamespace(), entity.getMunicipalityId(), entity.getId());
	}

	/**
	 * Compares two revision versions of an errand.
	 *
	 * @param  namespace      namespace of the errand owning the note to compare.
	 * @param  municipalityId id of the municipality owning the errand.
	 * @param  errandId       id of the errand to compare.
	 * @param  sourceVersion  version that will act as source in the comparison.
	 * @param  targetVersion  version that will act as target in the comparison.
	 * @return                response containing the difference between the source version and the target version.
	 */
	@Transactional(readOnly = true)
	public DifferenceResponse compareErrandRevisionVersions(final String namespace, final String municipalityId, final String errandId, final int sourceVersion, final int targetVersion) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.REVISION, LR);

		return compareRevisionVersions(namespace, municipalityId, errandId, sourceVersion, targetVersion);
	}

	/**
	 * Returns the latest revision of a note stored in SupportManagement.
	 *
	 * @param  entity the note.
	 * @return        the latest revision of the note, or null for a note without revisions.
	 */
	@Transactional(readOnly = true)
	public Revision getLatestNoteRevision(final NoteEntity entity) {
		return getLatestRevision(entity.getNamespace(), entity.getMunicipalityId(), entity.getId());
	}

	private Revision getLatestRevision(final String namespace, final String municipalityId, final String entityId) {
		return revisionRepository.findFirstByNamespaceAndMunicipalityIdAndEntityIdOrderByVersionDesc(namespace, municipalityId, entityId)
			.map(RevisionMapper::toRevision)
			.orElse(null);
	}

	/**
	 * Returns every revision of a note stored in SupportManagement, oldest first.
	 * <p>
	 * Answers 404 when the errand is gone or soft deleted, or when the note is not one of its notes, and 403 when the
	 * caller may not read the revisions of the notes of the errand.
	 *
	 * @param  namespace      namespace of the errand owning the note.
	 * @param  municipalityId id of the municipality owning the errand.
	 * @param  errandId       id of the errand owning the note.
	 * @param  noteId         id of the note to fetch revisions for.
	 * @return                every revision of the note.
	 */
	@Transactional(readOnly = true)
	public List<Revision> getStoredNoteRevisions(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		verifyStoredNoteOnErrand(namespace, municipalityId, errandId, noteId);

		return RevisionMapper.toRevisions(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(namespace, municipalityId, noteId));
	}

	/**
	 * Compares two revision versions of a note stored in SupportManagement, as
	 * {@link #compareErrandRevisionVersions(String, String, String, int, int)} compares those of an errand.
	 * <p>
	 * Answers 404 and 403 as {@link #getStoredNoteRevisions} does, and 404 when either version does not exist.
	 *
	 * @param  namespace      namespace of the errand owning the note.
	 * @param  municipalityId id of the municipality owning the errand.
	 * @param  errandId       id of the errand owning the note.
	 * @param  noteId         id of the note to compare.
	 * @param  sourceVersion  version that will act as source in the comparison.
	 * @param  targetVersion  version that will act as target in the comparison.
	 * @return                response containing the difference between the source version and the target version.
	 */
	@Transactional(readOnly = true)
	public DifferenceResponse compareStoredNoteRevisionVersions(final String namespace, final String municipalityId, final String errandId, final String noteId, final int sourceVersion,
		final int targetVersion) {
		verifyStoredNoteOnErrand(namespace, municipalityId, errandId, noteId);

		return compareRevisionVersions(namespace, municipalityId, noteId, sourceVersion, targetVersion);
	}

	/**
	 * Verifies that the caller may read the revisions of the notes of the errand, and that the note is one of them.
	 */
	private void verifyStoredNoteOnErrand(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.NOTE_REVISION, LR);

		if (!noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(namespace, municipalityId, errandId, noteId)) {
			throw Problem.valueOf(NOT_FOUND, NoteService.NOTE_NOT_FOUND.formatted(noteId, errandId));
		}
	}

	private DifferenceResponse compareRevisionVersions(final String namespace, final String municipalityId, final String entityId, final int sourceVersion, final int targetVersion) {
		final var sourceRevision = revisionRepository.findByNamespaceAndMunicipalityIdAndEntityIdAndVersion(namespace, municipalityId, entityId, sourceVersion)
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, String.format(VERSION_DOES_NOT_EXIST, "source")));

		final var targetRevision = revisionRepository.findByNamespaceAndMunicipalityIdAndEntityIdAndVersion(namespace, municipalityId, entityId, targetVersion)
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, String.format(VERSION_DOES_NOT_EXIST, "target")));

		try {
			// Deserialize revisions to JsonNodes
			final var sourceJson = toJsonNode(sourceRevision.getSerializedSnapshot());
			final var targetJson = toJsonNode(targetRevision.getSerializedSnapshot());

			// Perform diff
			final var differences = JsonDiff.asJson(sourceJson, targetJson, DIFF_SETTINGS);

			// Return result
			return DifferenceResponse.create().withOperations(List.of(objectMapper.readValue(differences.toString(), Operation[].class)));
		} catch (final Exception e) {
			LOG.error(COMPARISON_ERROR_LOG_MESSAGE, e);
			throw Problem.valueOf(INTERNAL_SERVER_ERROR, String.format(COMPARISON_ERROR_PROBLEM, sourceVersion, targetVersion, entityId));
		}
	}

	/**
	 * Returns all existing revisions for a note kept by the notes service.
	 *
	 * @param  namespace      namespace of the errand owning the note to compare.
	 * @param  municipalityId id of the municipality owning the errand.
	 * @param  errandId       id of the errand owning the note to compare.
	 * @param  noteId         id of the note to fetch revisions for.
	 * @return                a list of Revision objects containing information on every revision of the note.
	 */
	@Transactional(readOnly = true)
	public List<Revision> getNoteRevisions(final String namespace, final String municipalityId, final String errandId, final String noteId) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.NOTE_REVISION, LR);
		// Revisions expose the historical bodies of the note, so the note must belong to this errand.
		errandNoteService.findNoteOnErrand(municipalityId, errandId, noteId);

		return ErrandNoteMapper.toRevisions(notesClient.findAllNoteRevisions(municipalityId, noteId));
	}

	/**
	 * Compares two revision versions of a note kept by the notes service.
	 *
	 * @param  namespace      namespace of the errand owning the note to compare.
	 * @param  municipalityId id of the municipality owning the errand.
	 * @param  errandId       id of the errand owning the note to compare.
	 * @param  noteId         id of the note to compare.
	 * @param  sourceVersion  version that will act as source in the comparison.
	 * @param  targetVersion  version that will act as target in the comparison.
	 * @return                response containing the difference between the source version and the target version.
	 */
	@Transactional(readOnly = true)
	public DifferenceResponse compareNoteRevisionVersions(final String namespace, final String municipalityId, final String errandId, final String noteId, final int sourceVersion, final int targetVersion) {
		accessControlService.verifyExistingErrandAndAuthorization(namespace, municipalityId, errandId, ProtectedResource.NOTE_REVISION, LR);
		errandNoteService.findNoteOnErrand(municipalityId, errandId, noteId);

		return ErrandNoteMapper.toDifferenceResponse(notesClient.compareNoteRevisions(municipalityId, noteId, sourceVersion, targetVersion));
	}

	/**
	 * Reads a snapshot the way two of them are compared and diffed: the attributes that say nothing about the errand are
	 * left out, the collections without an order of their own are sorted by the field that tells their elements apart,
	 * a snapshot without a life cycle reads as an active errand, and an attachment without a received date reads as
	 * received when it was created.
	 */
	private com.fasterxml.jackson.databind.JsonNode toJsonNode(final String value) {
		try {
			final var document = JsonPath.using(JSONPATH_CONFIG).parse(value);
			EXCLUDED_ATTRIBUTES.forEach(document::delete);

			final var snapshot = JACKSON2_MAPPER.readTree(document.jsonString());
			UNORDERED_COLLECTIONS.forEach((name, sortKey) -> sortBy(snapshot.get(name), sortKey));

			if (snapshot instanceof final ObjectNode object && !object.has(LIFECYCLE_ATTRIBUTE)) {
				object.put(LIFECYCLE_ATTRIBUTE, ACTIVE.name());
			}
			snapshot.findValues(ATTACHMENTS_ATTRIBUTE).forEach(RevisionService::receivedWhenCreated);

			return snapshot;
		} catch (final Exception e) {
			throw Problem.valueOf(INTERNAL_SERVER_ERROR, e.getMessage());
		}
	}

	/**
	 * Gives each attachment in the list that has no received date the date it was created.
	 */
	private static void receivedWhenCreated(final com.fasterxml.jackson.databind.JsonNode attachments) {
		if (attachments instanceof final ArrayNode list) {
			list.forEach(attachment -> {
				if (attachment instanceof final ObjectNode object && !object.has(RECEIVED_ATTRIBUTE) && object.has(CREATED_ATTRIBUTE)) {
					object.set(RECEIVED_ATTRIBUTE, object.get(CREATED_ATTRIBUTE).deepCopy());
				}
			});
		}
	}

	/**
	 * Removes the empty collections from the node, at every level, so that a collection that is null and one that is empty
	 * compare as equal. Used only when deciding whether to write a revision; a diff of two revisions keeps them.
	 */
	private static com.fasterxml.jackson.databind.JsonNode withoutEmptyCollections(final com.fasterxml.jackson.databind.JsonNode node) {
		if (node instanceof final ObjectNode object) {
			object.remove(object.propertyStream()
				.filter(property -> property.getValue() instanceof final ArrayNode array && array.isEmpty())
				.map(Map.Entry::getKey)
				.toList());
		}

		if (node instanceof ContainerNode<?>) {
			node.forEach(RevisionService::withoutEmptyCollections);
		}

		return node;
	}

	private static void sortBy(final com.fasterxml.jackson.databind.JsonNode node, final String sortKey) {
		if (node instanceof final ArrayNode array) {
			final var sorted = array.valueStream()
				.sorted(Comparator.comparing(element -> element.path(sortKey).asText()))
				.toList();

			array.removeAll();
			array.addAll(sorted);
		}
	}
}
