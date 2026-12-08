package se.sundsvall.supportmanagement.service.mapper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;

import static java.util.Collections.emptyList;
import static java.util.Comparator.comparing;
import static java.util.Optional.ofNullable;

public class RevisionMapper {

	private static final Gson GSON = new GsonBuilder()
		.registerTypeAdapter(OffsetDateTime.class, OffsetDateTimeSerializer.create())
		.registerTypeAdapter(LocalDate.class, LocalDateSerializer.create())
		.registerTypeAdapterFactory(new HibernateProxyAdapterFactory())
		.addSerializationExclusionStrategy(CircularReferenceExclusionStrategy.create())
		.addSerializationExclusionStrategy(AttachmentExclusionStrategy.create())
		.addSerializationExclusionStrategy(VersionExclusionStrategy.create())
		.create();

	private static final String ATTACHMENT_LINKS = "attachmentLinks";

	private RevisionMapper() {}

	/**
	 * A revision of an errand, holding the snapshot {@link #toSerializedSnapshot(ErrandEntity)} writes. The version is
	 * left unset, for the one writing the revision to give it.
	 */
	public static RevisionEntity toRevisionEntity(final ErrandEntity entity) {
		return RevisionEntity.create()
			.withNamespace(entity.getNamespace())
			.withMunicipalityId(entity.getMunicipalityId())
			.withEntityId(entity.getId())
			.withEntityType(entity.getClass().getSimpleName())
			.withSerializedSnapshot(toSerializedSnapshot(entity));
	}

	public static String toSerializedSnapshot(final ErrandEntity entity) {

		return Optional.ofNullable(entity)
			.map(GSON::toJson)
			.orElse(null);
	}

	/**
	 * A revision of a note stored in SupportManagement, of the type {@code NoteEntity} and holding the snapshot
	 * {@link #toSerializedSnapshot(NoteEntity)} writes. The version is left unset, for the one writing the revision to
	 * give it.
	 */
	public static RevisionEntity toRevisionEntity(final NoteEntity entity) {
		return RevisionEntity.create()
			.withNamespace(entity.getNamespace())
			.withMunicipalityId(entity.getMunicipalityId())
			.withEntityId(entity.getId())
			.withEntityType(NoteEntity.class.getSimpleName())
			.withSerializedSnapshot(toSerializedSnapshot(entity));
	}

	/**
	 * The snapshot of a note: its fields, its participants and a link to each attachment it uses, but neither the errand it
	 * belongs to nor its version. A link names the attachment by its id and its file name, and the links are held in the
	 * order of the ids, whatever order the note holds the attachments in. The rest of what an attachment holds belongs to
	 * the snapshot of the errand.
	 */
	public static String toSerializedSnapshot(final NoteEntity entity) {
		return Optional.ofNullable(entity)
			.map(note -> withAttachmentLinks(GSON.toJsonTree(note).getAsJsonObject(), note.getAttachments()))
			.map(GSON::toJson)
			.orElse(null);
	}

	private static JsonObject withAttachmentLinks(final JsonObject snapshot, final List<AttachmentEntity> attachments) {
		ofNullable(attachments)
			.map(RevisionMapper::toAttachmentLinks)
			.ifPresent(links -> snapshot.add(ATTACHMENT_LINKS, links));
		return snapshot;
	}

	private static JsonArray toAttachmentLinks(final List<AttachmentEntity> attachments) {
		final var links = new JsonArray();
		attachments.stream()
			.sorted(comparing(AttachmentEntity::getId))
			.map(RevisionMapper::toAttachmentLink)
			.forEach(links::add);
		return links;
	}

	private static JsonObject toAttachmentLink(final AttachmentEntity attachment) {
		final var link = new JsonObject();
		link.addProperty("id", attachment.getId());
		link.addProperty("fileName", attachment.getFileName());
		return link;
	}

	public static List<Revision> toRevisions(final List<RevisionEntity> entities) {
		return ofNullable(entities).orElse(emptyList()).stream()
			.map(RevisionMapper::toRevision)
			.filter(Objects::nonNull)
			.toList();
	}

	public static Revision toRevision(final RevisionEntity entity) {
		return ofNullable(entity)
			.map(e -> Revision.create()
				.withCreated(e.getCreated())
				.withEntityId(e.getEntityId())
				.withEntityType(e.getEntityType())
				.withId(e.getId())
				.withVersion(e.getVersion()))
			.orElse(null);
	}

}
