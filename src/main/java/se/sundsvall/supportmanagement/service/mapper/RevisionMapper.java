package se.sundsvall.supportmanagement.service.mapper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;

import static java.util.Collections.emptyList;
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
	 * The snapshot of a note: its fields and its participants, but neither the errand it belongs to nor its version.
	 */
	public static String toSerializedSnapshot(final NoteEntity entity) {
		return Optional.ofNullable(entity)
			.map(GSON::toJson)
			.orElse(null);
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
