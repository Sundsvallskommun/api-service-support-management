package se.sundsvall.supportmanagement.service.mapper;

import java.time.ZoneId;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import se.sundsvall.supportmanagement.api.model.metadata.AttachmentPurpose;
import se.sundsvall.supportmanagement.api.model.metadata.Category;
import se.sundsvall.supportmanagement.api.model.metadata.ContactReason;
import se.sundsvall.supportmanagement.api.model.metadata.DecisionOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.ExternalIdType;
import se.sundsvall.supportmanagement.api.model.metadata.Label;
import se.sundsvall.supportmanagement.api.model.metadata.LabelAttribute;
import se.sundsvall.supportmanagement.api.model.metadata.Labels;
import se.sundsvall.supportmanagement.api.model.metadata.MeasureType;
import se.sundsvall.supportmanagement.api.model.metadata.NoteCategory;
import se.sundsvall.supportmanagement.api.model.metadata.Phase;
import se.sundsvall.supportmanagement.api.model.metadata.PhaseTransition;
import se.sundsvall.supportmanagement.api.model.metadata.ResolutionCode;
import se.sundsvall.supportmanagement.api.model.metadata.Role;
import se.sundsvall.supportmanagement.api.model.metadata.StatementOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.Status;
import se.sundsvall.supportmanagement.api.model.metadata.Type;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentPurposeEntity;
import se.sundsvall.supportmanagement.integration.db.model.CategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.ContactReasonEntity;
import se.sundsvall.supportmanagement.integration.db.model.DecisionOutcomeEntity;
import se.sundsvall.supportmanagement.integration.db.model.ExternalIdTypeEntity;
import se.sundsvall.supportmanagement.integration.db.model.LabelAttributeEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.MeasureTypeEntity;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteCategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.PhaseEntity;
import se.sundsvall.supportmanagement.integration.db.model.PhaseTransitionEntity;
import se.sundsvall.supportmanagement.integration.db.model.ResolutionCodeEntity;
import se.sundsvall.supportmanagement.integration.db.model.RoleEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatementOutcomeEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatusEntity;
import se.sundsvall.supportmanagement.integration.db.model.TypeEntity;

import static java.time.OffsetDateTime.now;
import static java.util.Collections.emptyList;
import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsFirst;
import static java.util.Objects.isNull;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.toCollection;
import static org.apache.commons.lang3.ObjectUtils.anyNull;
import static org.apache.commons.lang3.StringUtils.trim;

public class MetadataMapper {

	private MetadataMapper() {}

	// =================================================================
	// Category and Type operations
	// =================================================================

	public static Category toCategory(final CategoryEntity entity) {
		return ofNullable(entity)
			.map(e -> Category.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withDisplayName(e.getDisplayName())
				.withSortOrder(e.getSortOrder())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDeprecated(e.isDeprecated())
				.withTypes(toTypes(e.getTypes()))).orElse(null);
	}

	public static CategoryEntity toCategoryEntity(final String namespace, final String municipalityId, final Category category) {
		if (anyNull(namespace, municipalityId, category)) {
			return null;
		}
		final var entity = CategoryEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withDisplayName(category.getDisplayName())
			.withSortOrder(category.getSortOrder())
			.withName(category.getName())
			.withTypes(toTypeEntities(category.getTypes()));
		ofNullable(category.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	private static List<Type> toTypes(final List<TypeEntity> typeEntities) {
		return ofNullable(typeEntities).orElse(emptyList()).stream()
			.map(MetadataMapper::toType)
			.filter(Objects::nonNull)
			.sorted(comparing(Type::getDisplayName, nullsFirst(naturalOrder())))
			.toList();
	}

	public static Type toType(final TypeEntity entity) {
		return ofNullable(entity)
			.map(e -> Type.create()
				.withCreated(e.getCreated())
				.withDisplayName(e.getDisplayName())
				.withEscalationEmail(e.getEscalationEmail())
				.withModified(e.getModified())
				.withDeprecated(e.isDeprecated())
				.withName(e.getName()))
			.orElse(null);
	}

	public static List<TypeEntity> toTypeEntities(final List<Type> types) {
		return ofNullable(types).orElse(emptyList()).stream()
			.map(MetadataMapper::toTypeEntity)
			.filter(Objects::nonNull)
			.toList();
	}

	private static TypeEntity toTypeEntity(final Type type) {
		return ofNullable(type)
			.map(e -> {
				final var entity = TypeEntity.create()
					.withDisplayName(e.getDisplayName())
					.withEscalationEmail(e.getEscalationEmail())
					.withName(e.getName());
				ofNullable(e.getDeprecated()).ifPresent(entity::setDeprecated);
				return entity;
			})
			.orElse(null);
	}

	// =================================================================
	// Status operations
	// =================================================================

	public static Status toStatus(final StatusEntity entity) {
		return ofNullable(entity)
			.map(e -> Status.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withDisplayName(e.getDisplayName())
				.withExternalDisplayName(e.getExternalDisplayName())
				.withSortOrder(e.getSortOrder())
				.withModified(e.getModified())
				.withDeprecated(e.isDeprecated())
				.withName(e.getName()))
			.orElse(null);
	}

	public static StatusEntity toStatusEntity(final String namespace, final String municipalityId, final Status status) {
		if (anyNull(namespace, municipalityId, status)) {
			return null;
		}

		final var entity = StatusEntity.create()
			.withDisplayName(status.getDisplayName())
			.withExternalDisplayName(status.getExternalDisplayName())
			.withSortOrder(status.getSortOrder())
			.withMunicipalityId(municipalityId)
			.withName(status.getName())
			.withNamespace(namespace);
		ofNullable(status.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	// =================================================================
	// Role operations
	// =================================================================

	public static Role toRole(final RoleEntity entity) {
		return ofNullable(entity)
			.map(e -> Role.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static RoleEntity toRoleEntity(final String namespace, final String municipalityId, final Role role) {
		if (anyNull(namespace, municipalityId, role)) {
			return null;
		}

		final var entity = RoleEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(role.getName())
			.withDisplayName(role.getDisplayName())
			.withSortOrder(role.getSortOrder())
			.withNamespace(namespace);
		ofNullable(role.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	// =================================================================
	// ExternalIdType operations
	// =================================================================

	public static ExternalIdType toExternalIdType(final ExternalIdTypeEntity entity) {
		return ofNullable(entity)
			.map(e -> ExternalIdType.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withDisplayName(e.getDisplayName())
				.withSortOrder(e.getSortOrder())
				.withModified(e.getModified())
				.withDeprecated(e.isDeprecated())
				.withName(e.getName()))
			.orElse(null);
	}

	public static ExternalIdTypeEntity toExternalIdTypeEntity(final String namespace, final String municipalityId, final ExternalIdType externalIdType) {
		if (anyNull(namespace, municipalityId, externalIdType)) {
			return null;
		}

		final var entity = ExternalIdTypeEntity.create()
			.withDisplayName(externalIdType.getDisplayName())
			.withSortOrder(externalIdType.getSortOrder())
			.withMunicipalityId(municipalityId)
			.withName(externalIdType.getName())
			.withNamespace(namespace);
		ofNullable(externalIdType.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static CategoryEntity updateEntity(final CategoryEntity entity, final Category category) {
		if (isNull(category)) {
			return entity;
		}

		ofNullable(category.getName()).ifPresent(entity::setName);
		ofNullable(category.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(category.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(category.getDeprecated()).ifPresent(entity::setDeprecated);
		ofNullable(category.getTypes()).ifPresent(value -> updateTypes(entity, value));

		return entity;
	}

	public static RoleEntity updateRoleEntity(final RoleEntity entity, final Role role) {
		if (isNull(role)) {
			return entity;
		}

		ofNullable(role.getName()).ifPresent(entity::setName);
		ofNullable(role.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(role.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(role.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	public static StatusEntity updateStatusEntity(final StatusEntity entity, final Status status) {
		if (isNull(status)) {
			return entity;
		}

		ofNullable(status.getName()).ifPresent(entity::setName);
		ofNullable(status.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(status.getExternalDisplayName()).ifPresent(entity::setExternalDisplayName);
		ofNullable(status.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(status.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	public static ExternalIdTypeEntity updateExternalIdTypeEntity(final ExternalIdTypeEntity entity, final ExternalIdType externalIdType) {
		if (isNull(externalIdType)) {
			return entity;
		}

		ofNullable(externalIdType.getName()).ifPresent(entity::setName);
		ofNullable(externalIdType.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(externalIdType.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(externalIdType.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	private static void updateTypes(final CategoryEntity entity, final List<Type> types) {
		final var existingTypes = Stream.ofNullable(entity.getTypes())
			.flatMap(Collection::stream)
			.collect(Collectors.toMap(TypeEntity::getName, Function.identity()));

		final var updatedTypes = toTypeEntities(types);
		updatedTypes.stream()
			.filter(type -> existingTypes.containsKey(type.getName()))
			.forEach(type -> {
				type.setId(existingTypes.get(type.getName()).getId());
				type.setCreated(existingTypes.get(type.getName()).getCreated());
			});

		entity.setTypes(updatedTypes);
	}

	// =================================================================
	// Label operations
	// =================================================================

	public static Labels toLabels(List<MetadataLabelEntity> metadataLabelEntityList) {
		final var labelList = ofNullable(metadataLabelEntityList)
			.orElse(emptyList())
			.stream()
			.map(MetadataMapper::toLabel)
			.filter(Objects::nonNull)
			.toList();

		if (labelList.isEmpty()) {
			return null;
		}

		return Labels.create().withLabelStructure(labelList);
	}

	private static Label toLabel(MetadataLabelEntity entity) {

		if (isNull(entity)) {
			return null;
		}

		var label = Label.create()
			.withId(entity.getId())
			.withVersion(entity.getVersion())
			.withClassification(entity.getClassification())
			.withDisplayName(entity.getDisplayName())
			.withResourceName(entity.getResourceName())
			.withResourcePath(entity.getResourcePath())
			.withAttributes(toLabelAttributes(entity.getAttributes()))
			.withResourcePath(entity.getResourcePath())
			.withDeprecated(entity.isDeprecated());

		var children = ofNullable(entity.getMetadataLabels())
			.orElse(emptyList())
			.stream()
			.map(MetadataMapper::toLabel)
			.toList();

		return label.withLabels(children);
	}

	static List<LabelAttribute> toLabelAttributes(List<LabelAttributeEmbeddable> embeddables) {
		return ofNullable(embeddables).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.map(e -> LabelAttribute.create().withKey(e.getKey()).withValue(e.getValue()))
			.toList();
	}

	private static List<LabelAttributeEmbeddable> toLabelAttributeEmbeddables(List<LabelAttribute> attributes) {
		return ofNullable(attributes).orElse(emptyList()).stream()
			.filter(Objects::nonNull)
			.map(a -> LabelAttributeEmbeddable.create().withKey(a.getKey()).withValue(a.getValue()))
			.toList();
	}

	public static List<MetadataLabelEntity> toMetadataLabelEntityList(String namespace, String municipalityId, List<Label> labels) {
		return ofNullable(labels).orElse(emptyList()).stream()
			.map(labelObj -> toMetadataLabelEntityFromLabel(namespace, municipalityId, labelObj))
			.filter(Objects::nonNull)
			.toList();
	}

	private static MetadataLabelEntity toMetadataLabelEntityFromLabel(String namespace, String municipalityId, Label label) {
		if (isNull(label)) {
			return null;
		}

		final var entity = MetadataLabelEntity.create()
			.withId(label.getId())
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withClassification(label.getClassification())
			.withDisplayName(label.getDisplayName())
			.withResourceName(trim(label.getResourceName()))
			.withAttributes(toLabelAttributeEmbeddables(label.getAttributes()))
			.withResourceName(trim(label.getResourceName()));
		ofNullable(label.getDeprecated()).ifPresent(entity::setDeprecated);

		// Map children recursively
		final var children = ofNullable(label.getLabels()).orElse(emptyList())
			.stream()
			.map(child -> toMetadataLabelEntityFromLabel(namespace, municipalityId, child))
			.toList();

		// Connect children (manages parent pointer)
		entity.withMetadataLabels(children);

		return entity;
	}

	public static void updateMetadataLabelEntities(List<MetadataLabelEntity> existingEntities, List<Label> incomingLabels, String namespace, String municipalityId) {
		updateMetadataLabelEntities(existingEntities, incomingLabels, namespace, municipalityId, null);
	}

	private static void updateMetadataLabelEntities(List<MetadataLabelEntity> existingEntities, List<Label> incomingLabels, String namespace, String municipalityId,
		MetadataLabelEntity parent) {
		final var incoming = ofNullable(incomingLabels).orElse(emptyList());

		// Build a map of existing entities by id for quick lookup
		final var existingById = existingEntities.stream()
			.filter(e -> e.getId() != null)
			.collect(Collectors.toMap(MetadataLabelEntity::getId, Function.identity(), (a, _) -> a));

		// Remove entities whose id is not in the incoming list
		existingEntities.removeIf(entity -> incoming.stream()
			.noneMatch(label -> Objects.equals(label.getId(), entity.getId())));

		for (final var label : incoming) {
			final var existing = label.getId() != null ? existingById.get(label.getId()) : null;

			if (existing != null) {
				// Update existing entity in-place
				existing.setClassification(label.getClassification());
				existing.setDisplayName(label.getDisplayName());
				existing.setResourceName(trim(label.getResourceName()));
				ofNullable(label.getDeprecated()).ifPresent(existing::setDeprecated);

				// Replace attributes in-place so Hibernate's orphan removal on the element collection works
				existing.getAttributes().clear();
				existing.getAttributes().addAll(toLabelAttributeEmbeddables(label.getAttributes()));

				// Recursively update children
				updateMetadataLabelEntities(existing.getMetadataLabels(), label.getLabels(), namespace, municipalityId, existing);
			} else {
				// Add new entity with parent reference
				final var newEntity = toMetadataLabelEntityFromLabel(namespace, municipalityId, label);
				newEntity.setParent(parent);
				existingEntities.add(newEntity);
			}
		}
	}

	// =================================================================
	// Phase operations
	// =================================================================

	public static Phase toPhase(final PhaseEntity entity) {
		return ofNullable(entity)
			.map(e -> Phase.create()
				.withId(e.getId())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDescription(e.getDescription())
				.withPhaseOrder(e.getPhaseOrder())
				.withAllowedStatuses(e.getAllowedStatuses())
				.withTransitions(toPhaseTransitions(e.getTransitions()))
				.withDeprecated(e.isDeprecated())
				.withCreated(e.getCreated())
				.withModified(e.getModified()))
			.orElse(null);
	}

	public static PhaseEntity toPhaseEntity(final String namespace, final String municipalityId, final Phase phase) {
		if (anyNull(namespace, municipalityId, phase)) {
			return null;
		}
		final var entity = PhaseEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withName(phase.getName())
			.withDisplayName(phase.getDisplayName())
			.withDescription(phase.getDescription())
			.withPhaseOrder(phase.getPhaseOrder())
			.withAllowedStatuses(ofNullable(phase.getAllowedStatuses()).orElse(emptyList()));
		ofNullable(phase.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static PhaseEntity updatePhaseEntity(final PhaseEntity entity, final Phase phase) {
		if (isNull(phase)) {
			return entity;
		}

		ofNullable(phase.getName()).ifPresent(entity::setName);
		ofNullable(phase.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(phase.getDescription()).ifPresent(entity::setDescription);
		ofNullable(phase.getPhaseOrder()).ifPresent(entity::setPhaseOrder);
		ofNullable(phase.getAllowedStatuses()).ifPresent(entity::setAllowedStatuses);
		ofNullable(phase.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	private static List<PhaseTransition> toPhaseTransitions(final List<PhaseTransitionEntity> entities) {
		return ofNullable(entities).orElse(emptyList()).stream()
			.map(MetadataMapper::toPhaseTransition)
			.filter(Objects::nonNull)
			.toList();
	}

	public static PhaseTransition toPhaseTransition(final PhaseTransitionEntity entity) {
		return ofNullable(entity)
			.map(e -> PhaseTransition.create()
				.withId(e.getId())
				.withTargetPhaseId(e.getTargetPhaseId())
				.withDescription(e.getDescription())
				.withDeprecated(e.isDeprecated()))
			.orElse(null);
	}

	public static PhaseTransitionEntity toPhaseTransitionEntity(final PhaseEntity phaseEntity, final PhaseTransition transition) {
		if (anyNull(phaseEntity, transition)) {
			return null;
		}
		final var entity = PhaseTransitionEntity.create()
			.withPhaseEntity(phaseEntity)
			.withTargetPhaseId(transition.getTargetPhaseId())
			.withDescription(transition.getDescription());
		ofNullable(transition.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	// =================================================================
	// Contact Reason operations
	// =================================================================

	public static ContactReason toContactReason(final ContactReasonEntity contactReasonEntity) {
		return ofNullable(contactReasonEntity)
			.map(entity -> ContactReason.create()
				.withId(contactReasonEntity.getId())
				.withReason(entity.getReason())
				.withDisplayName(entity.getDisplayName())
				.withSortOrder(entity.getSortOrder())
				.withDeprecated(entity.isDeprecated())
				.withModified(entity.getModified())
				.withCreated(entity.getCreated()))
			.orElse(null);
	}

	public static ContactReasonEntity toContactReasonEntity(final String namespace, final String municipalityId, final ContactReason contactReason) {
		return ofNullable(contactReason)
			.map(request -> {
				final var entity = ContactReasonEntity.create()
					.withReason(request.getReason())
					.withDisplayName(request.getDisplayName())
					.withSortOrder(request.getSortOrder())
					.withNamespace(namespace)
					.withMunicipalityId(municipalityId)
					.withCreated(now(ZoneId.systemDefault()))
					.withModified(now(ZoneId.systemDefault()));
				ofNullable(request.getDeprecated()).ifPresent(entity::setDeprecated);
				return entity;
			})
			.orElse(null);
	}

	public static ContactReasonEntity updateContactReason(final ContactReasonEntity entity, final ContactReason contactReason) {
		if (isNull(contactReason)) {
			return entity;
		}

		ofNullable(contactReason.getReason()).ifPresent(entity::setReason);
		ofNullable(contactReason.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(contactReason.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(contactReason.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// MeasureType operations
	// =================================================================

	/**
	 * The groups a measure type belongs to, as the set the entity holds them in. A group named more than once in a
	 * request, in any case, is kept once, in the spelling given first.
	 */
	private static Set<String> toMeasureGroups(final List<String> measureGroups) {
		// The key on the table is as case insensitive as the collation of the column, so 'MANAGERS' and 'managers' are
		// one group to the database and two to a set of strings. Deduplicating the way the database does is what keeps a
		// request naming both from reaching it as a duplicate key, and the first spelling given is the one kept.
		final var seen = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
		return ofNullable(measureGroups).orElseGet(List::of).stream()
			.filter(seen::add)
			.collect(toCollection(LinkedHashSet::new));
	}

	public static MeasureType toMeasureType(final MeasureTypeEntity entity) {
		return ofNullable(entity)
			.map(e -> MeasureType.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withMeasureGroups(ofNullable(e.getMeasureGroups()).map(List::copyOf).orElse(null))
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static MeasureTypeEntity toMeasureTypeEntity(final String namespace, final String municipalityId, final MeasureType measureType) {
		if (anyNull(namespace, municipalityId, measureType)) {
			return null;
		}

		final var entity = MeasureTypeEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(measureType.getName())
			.withDisplayName(measureType.getDisplayName())
			.withMeasureGroups(toMeasureGroups(measureType.getMeasureGroups()))
			.withSortOrder(measureType.getSortOrder())
			.withNamespace(namespace);
		ofNullable(measureType.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static MeasureTypeEntity updateMeasureTypeEntity(final MeasureTypeEntity entity, final MeasureType measureType) {
		if (isNull(measureType)) {
			return entity;
		}

		ofNullable(measureType.getName()).ifPresent(entity::setName);
		ofNullable(measureType.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(measureType.getMeasureGroups()).map(MetadataMapper::toMeasureGroups)
			.filter(groups -> !groups.equals(entity.getMeasureGroups()))
			.ifPresent(groups -> {
				entity.setMeasureGroups(groups);

				// The groups live in a table of their own, so changing only them leaves the measure type itself
				// untouched and the callback maintaining 'modified' never runs. Touching it here is what marks the row
				// as changed; the callback then sets it again, to the same instant.
				entity.setModified(now(ZoneId.systemDefault()));
			});
		ofNullable(measureType.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(measureType.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// AttachmentPurpose operations
	// =================================================================

	public static AttachmentPurpose toAttachmentPurpose(final AttachmentPurposeEntity entity) {
		return ofNullable(entity)
			.map(e -> AttachmentPurpose.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static AttachmentPurposeEntity toAttachmentPurposeEntity(final String namespace, final String municipalityId, final AttachmentPurpose attachmentPurpose) {
		if (anyNull(namespace, municipalityId, attachmentPurpose)) {
			return null;
		}

		final var entity = AttachmentPurposeEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(attachmentPurpose.getName())
			.withDisplayName(attachmentPurpose.getDisplayName())
			.withSortOrder(attachmentPurpose.getSortOrder())
			.withNamespace(namespace);
		ofNullable(attachmentPurpose.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static AttachmentPurposeEntity updateAttachmentPurposeEntity(final AttachmentPurposeEntity entity, final AttachmentPurpose attachmentPurpose) {
		if (isNull(attachmentPurpose)) {
			return entity;
		}

		ofNullable(attachmentPurpose.getName()).ifPresent(entity::setName);
		ofNullable(attachmentPurpose.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(attachmentPurpose.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(attachmentPurpose.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// DecisionOutcome operations
	// =================================================================

	public static DecisionOutcome toDecisionOutcome(final DecisionOutcomeEntity entity) {
		return ofNullable(entity)
			.map(e -> DecisionOutcome.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static DecisionOutcomeEntity toDecisionOutcomeEntity(final String namespace, final String municipalityId, final DecisionOutcome decisionOutcome) {
		if (anyNull(namespace, municipalityId, decisionOutcome)) {
			return null;
		}

		final var entity = DecisionOutcomeEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(decisionOutcome.getName())
			.withDisplayName(decisionOutcome.getDisplayName())
			.withSortOrder(decisionOutcome.getSortOrder())
			.withNamespace(namespace);
		ofNullable(decisionOutcome.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static DecisionOutcomeEntity updateDecisionOutcomeEntity(final DecisionOutcomeEntity entity, final DecisionOutcome decisionOutcome) {
		if (isNull(decisionOutcome)) {
			return entity;
		}

		ofNullable(decisionOutcome.getName()).ifPresent(entity::setName);
		ofNullable(decisionOutcome.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(decisionOutcome.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(decisionOutcome.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// ResolutionCode operations
	// =================================================================

	public static ResolutionCode toResolutionCode(final ResolutionCodeEntity entity) {
		return ofNullable(entity)
			.map(e -> ResolutionCode.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDescription(e.getDescription())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static ResolutionCodeEntity toResolutionCodeEntity(final String namespace, final String municipalityId, final ResolutionCode resolutionCode) {
		if (anyNull(namespace, municipalityId, resolutionCode)) {
			return null;
		}

		final var entity = ResolutionCodeEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(resolutionCode.getName())
			.withDisplayName(resolutionCode.getDisplayName())
			.withDescription(resolutionCode.getDescription())
			.withSortOrder(resolutionCode.getSortOrder())
			.withNamespace(namespace);
		ofNullable(resolutionCode.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	/**
	 * Applies the fields the update carries. The name is left alone, since it is the key errands hold the code by.
	 */
	public static ResolutionCodeEntity updateResolutionCodeEntity(final ResolutionCodeEntity entity, final ResolutionCode resolutionCode) {
		if (isNull(resolutionCode)) {
			return entity;
		}

		ofNullable(resolutionCode.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(resolutionCode.getDescription()).ifPresent(entity::setDescription);
		ofNullable(resolutionCode.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(resolutionCode.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// StatementOutcome operations
	// =================================================================

	public static StatementOutcome toStatementOutcome(final StatementOutcomeEntity entity) {
		return ofNullable(entity)
			.map(e -> StatementOutcome.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withResponded(e.isResponded())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	/**
	 * An outcome registered without saying whether it means a response is taken to mean one, which holds a statement
	 * completed with it to the time of the response.
	 */
	public static StatementOutcomeEntity toStatementOutcomeEntity(final String namespace, final String municipalityId, final StatementOutcome statementOutcome) {
		if (anyNull(namespace, municipalityId, statementOutcome)) {
			return null;
		}

		final var entity = StatementOutcomeEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(statementOutcome.getName())
			.withDisplayName(statementOutcome.getDisplayName())
			.withSortOrder(statementOutcome.getSortOrder())
			.withResponded(ofNullable(statementOutcome.getResponded()).orElse(true))
			.withNamespace(namespace);
		ofNullable(statementOutcome.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static StatementOutcomeEntity updateStatementOutcomeEntity(final StatementOutcomeEntity entity, final StatementOutcome statementOutcome) {
		if (isNull(statementOutcome)) {
			return entity;
		}

		ofNullable(statementOutcome.getName()).ifPresent(entity::setName);
		ofNullable(statementOutcome.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(statementOutcome.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(statementOutcome.getResponded()).ifPresent(entity::setResponded);
		ofNullable(statementOutcome.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}

	// =================================================================
	// NoteCategory operations
	// =================================================================

	public static NoteCategory toNoteCategory(final NoteCategoryEntity entity) {
		return ofNullable(entity)
			.map(e -> NoteCategory.create()
				.withId(e.getId())
				.withCreated(e.getCreated())
				.withModified(e.getModified())
				.withName(e.getName())
				.withDisplayName(e.getDisplayName())
				.withDeprecated(e.isDeprecated())
				.withSortOrder(e.getSortOrder()))
			.orElse(null);
	}

	public static NoteCategoryEntity toNoteCategoryEntity(final String namespace, final String municipalityId, final NoteCategory noteCategory) {
		if (anyNull(namespace, municipalityId, noteCategory)) {
			return null;
		}

		final var entity = NoteCategoryEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(noteCategory.getName())
			.withDisplayName(noteCategory.getDisplayName())
			.withSortOrder(noteCategory.getSortOrder())
			.withNamespace(namespace);
		ofNullable(noteCategory.getDeprecated()).ifPresent(entity::setDeprecated);
		return entity;
	}

	public static NoteCategoryEntity updateNoteCategoryEntity(final NoteCategoryEntity entity, final NoteCategory noteCategory) {
		if (isNull(noteCategory)) {
			return entity;
		}

		ofNullable(noteCategory.getName()).ifPresent(entity::setName);
		ofNullable(noteCategory.getDisplayName()).ifPresent(entity::setDisplayName);
		ofNullable(noteCategory.getSortOrder()).ifPresent(entity::setSortOrder);
		ofNullable(noteCategory.getDeprecated()).ifPresent(entity::setDeprecated);

		return entity;
	}
}
