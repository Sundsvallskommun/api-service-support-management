package se.sundsvall.supportmanagement.service.mapper;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import se.sundsvall.supportmanagement.api.model.metadata.Category;
import se.sundsvall.supportmanagement.api.model.metadata.DecisionOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.ExternalIdType;
import se.sundsvall.supportmanagement.api.model.metadata.Label;
import se.sundsvall.supportmanagement.api.model.metadata.LabelAttribute;
import se.sundsvall.supportmanagement.api.model.metadata.MeasureType;
import se.sundsvall.supportmanagement.api.model.metadata.NoteCategory;
import se.sundsvall.supportmanagement.api.model.metadata.Phase;
import se.sundsvall.supportmanagement.api.model.metadata.PhaseTransition;
import se.sundsvall.supportmanagement.api.model.metadata.ResolutionCode;
import se.sundsvall.supportmanagement.api.model.metadata.Role;
import se.sundsvall.supportmanagement.api.model.metadata.StatementOutcome;
import se.sundsvall.supportmanagement.api.model.metadata.Status;
import se.sundsvall.supportmanagement.api.model.metadata.Type;
import se.sundsvall.supportmanagement.integration.db.model.CategoryEntity;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

class MetadataMapperTest {

	// =================================================================
	// Category and Type tests
	// =================================================================

	@Test
	void toCategory() {
		final var categoryCreated = now().minusDays(1);
		final var categoryDisplayName = "categoryDisplayName";
		final var categoryModified = now();
		final var categoryName = "categoryName";
		final var typeCreated = now().minusDays(3);
		final var typeDisplayName = "typeDisplayName";
		final var typeEscalationEmail = "typeEscalationEmail";
		final var typeModified = now().minusDays(2);
		final var typeName = "typeName";
		final var entity = createCategoryEntity(categoryCreated, categoryDisplayName, categoryModified, categoryName, typeCreated, typeDisplayName, typeEscalationEmail, typeModified, typeName);

		final var bean = MetadataMapper.toCategory(entity);

		assertThat(bean.getCreated()).isEqualTo(categoryCreated);
		assertThat(bean.getDisplayName()).isEqualTo(categoryDisplayName);
		assertThat(bean.getModified()).isEqualTo(categoryModified);
		assertThat(bean.getName()).isEqualTo(categoryName);
		assertThat(bean.getTypes()).hasSize(1)
			.extracting(
				Type::getCreated,
				Type::getDisplayName,
				Type::getEscalationEmail,
				Type::getModified,
				Type::getName)
			.containsExactly(
				tuple(typeCreated, typeDisplayName, typeEscalationEmail, typeModified, typeName));
	}

	@Test
	void toCategoryForEmptyEntity() {
		assertThat(MetadataMapper.toCategory(CategoryEntity.create()))
			.hasAllNullFieldsOrPropertiesExcept("types", "deprecated")
			.hasFieldOrPropertyWithValue("types", emptyList());
	}

	@Test
	void toCategoryForNull() {
		assertThat(MetadataMapper.toCategory(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toCategoryEntityArguments")
	void toCategoryEntity(final String namespace, final String municipalityId, final Category category, final CategoryEntity expectedResult) {
		assertThat(MetadataMapper.toCategoryEntity(namespace, municipalityId, category)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toCategoryEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, Category.create().withName("name"), null),
			Arguments.of(null, "municipalityId", Category.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", Category.create()
				.withName("categoryName")
				.withDisplayName("categoryDisplayName")
				.withTypes(List.of(
					Type.create()
						.withName("typeName")
						.withDisplayName("typeDisplayName")
						.withEscalationEmail("typeEscalationEmail"))),
				CategoryEntity.create()
					.withNamespace("namespace")
					.withMunicipalityId("municipalityId")
					.withDisplayName("categoryDisplayName")
					.withName("categoryName")
					.withTypes(List.of(
						TypeEntity.create()
							.withDisplayName("typeDisplayName")
							.withEscalationEmail("typeEscalationEmail")
							.withName("typeName")))));
	}

	// =================================================================
	// ExternalIdType tests
	// =================================================================

	@Test
	void toExternalIdType() {
		final var created = now().minusDays(1);
		final var modified = now();
		final var name = "categoryName";

		final var entity = ExternalIdTypeEntity.create()
			.withCreated(created)
			.withModified(modified)
			.withName(name);

		final var bean = MetadataMapper.toExternalIdType(entity);

		assertThat(bean.getCreated()).isEqualTo(created);
		assertThat(bean.getModified()).isEqualTo(modified);
		assertThat(bean.getName()).isEqualTo(name);
	}

	@Test
	void toExternalIdTypeForEmptyEntity() {
		assertThat(MetadataMapper.toExternalIdType(ExternalIdTypeEntity.create())).hasAllNullFieldsOrPropertiesExcept("deprecated");
	}

	@Test
	void toExternalIdTypeForNull() {
		assertThat(MetadataMapper.toExternalIdType(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toExternalIdTypeEntityArguments")
	void toExternalIdTypeEntity(final String namespace, final String municipalityId, final ExternalIdType externalIdType, final ExternalIdTypeEntity expectedResult) {
		assertThat(MetadataMapper.toExternalIdTypeEntity(namespace, municipalityId, externalIdType)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toExternalIdTypeEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, ExternalIdType.create().withName("name"), null),
			Arguments.of(null, "municipalityId", ExternalIdType.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", ExternalIdType.create().withName("name"), ExternalIdTypeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name")));
	}

	// =================================================================
	// Status tests
	// =================================================================

	@Test
	void toStatus() {
		final var created = now().minusDays(1);
		final var modified = now();
		final var name = "statusName";

		final var entity = StatusEntity.create()
			.withCreated(created)
			.withModified(modified)
			.withName(name);

		final var bean = MetadataMapper.toStatus(entity);

		assertThat(bean.getCreated()).isEqualTo(created);
		assertThat(bean.getModified()).isEqualTo(modified);
		assertThat(bean.getName()).isEqualTo(name);
	}

	@Test
	void toStatusForEmptyEntity() {
		assertThat(MetadataMapper.toStatus(StatusEntity.create())).hasAllNullFieldsOrPropertiesExcept("deprecated");
	}

	@Test
	void toStatusForNull() {
		assertThat(MetadataMapper.toStatus(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toStatusEntityArguments")
	void toStatusEntity(final String namespace, final String municipalityId, final Status status, final StatusEntity expectedResult) {
		assertThat(MetadataMapper.toStatusEntity(namespace, municipalityId, status)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toStatusEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, Status.create().withName("name"), null),
			Arguments.of(null, "municipalityId", Status.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", Status.create().withName("name"), StatusEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name")));
	}

	// =================================================================
	// Role tests
	// =================================================================

	@Test
	void toRole() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();
		final var name = "roleName";
		final var displayName = "displayName";

		final var entity = RoleEntity.create()
			.withCreated(created)
			.withModified(modified)
			.withName(name)
			.withDisplayName(displayName);

		final var bean = MetadataMapper.toRole(entity);

		assertThat(bean.getCreated()).isEqualTo(created);
		assertThat(bean.getModified()).isEqualTo(modified);
		assertThat(bean.getName()).isEqualTo(name);
		assertThat(bean.getDisplayName()).isEqualTo(displayName);
	}

	@Test
	void toRoleForEmptyEntity() {
		assertThat(MetadataMapper.toRole(RoleEntity.create())).hasAllNullFieldsOrPropertiesExcept("deprecated");
	}

	@Test
	void toRoleForNull() {
		assertThat(MetadataMapper.toRole(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toRoleEntityArguments")
	void toRoleEntity(final String namespace, final String municipalityId, final Role role, final RoleEntity expectedResult) {
		assertThat(MetadataMapper.toRoleEntity(namespace, municipalityId, role)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toRoleEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, Role.create().withName("name"), null),
			Arguments.of(null, "municipalityId", Role.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", Role.create().withName("name"), RoleEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name")),
			Arguments.of("namespace", "municipalityId", Role.create().withName("name").withDisplayName("displayName"), RoleEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName")));
	}

	private static CategoryEntity createCategoryEntity(final OffsetDateTime categoryCreated, final String categoryDisplayName, final OffsetDateTime categoryModified, final String categoryName,
		final OffsetDateTime typeCreated, final String typeDisplayName, final String typeEscalationEmail, final OffsetDateTime typeModified, final String typeName) {
		return CategoryEntity.create()
			.withCreated(categoryCreated)
			.withDisplayName(categoryDisplayName)
			.withModified(categoryModified)
			.withName(categoryName)
			.withTypes(List.of(createTypeEntity(typeCreated, typeDisplayName, typeEscalationEmail, typeModified, typeName)));
	}

	private static TypeEntity createTypeEntity(final OffsetDateTime typeCreated, final String typeDisplayName, final String typeEscalationEmail, final OffsetDateTime typeModified, final String typeName) {
		return TypeEntity.create()
			.withCreated(typeCreated)
			.withDisplayName(typeDisplayName)
			.withEscalationEmail(typeEscalationEmail)
			.withModified(typeModified)
			.withName(typeName);
	}

	// =================================================================
	// Label tests
	// =================================================================

	@Test
	void toLabels() {

		// Arrange
		final var municipalityId = "2289";
		final var namespace = "namespace-hierarchy-1";

		final var parent = MetadataLabelEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withResourceName("parent")
			.withAttributes(List.of(
				LabelAttributeEmbeddable.create().withKey("escalationEmail").withValue("escalation@example.com"),
				LabelAttributeEmbeddable.create().withKey("owner").withValue("team-a")));

		final var level1 = MetadataLabelEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withResourceName("level1")
			.withParent(parent);

		final var level2a = MetadataLabelEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withResourceName("level2a")
			.withParent(level1);

		final var level2b = MetadataLabelEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withResourceName("level2b")
			.withParent(level1);

		final var level3 = MetadataLabelEntity.create()
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
			.withResourceName("level3")
			.withParent(level2a);

		// Link hierarchy
		parent.addChild(level1);
		level1.addChild(level2a);
		level1.addChild(level2b);
		level2a.addChild(level3);

		final var labels = MetadataMapper.toLabels(List.of(parent));

		// Assert
		assertThat(labels.getLabelStructure()).hasSize(1);
		final var root = labels.getLabelStructure().getFirst();

		assertThat(root.getResourceName()).isEqualTo("parent");
		assertThat(root.getAttributes())
			.extracting(LabelAttribute::getKey, LabelAttribute::getValue)
			.containsExactly(tuple("escalationEmail", "escalation@example.com"), tuple("owner", "team-a"));
		assertThat(root.getLabels()).hasSize(1);

		final var l1 = root.getLabels().getFirst();
		assertThat(l1.getResourceName()).isEqualTo("level1");
		// Labels without attributes carry an empty list; @JsonInclude(NON_EMPTY) omits the field on the wire
		assertThat(l1.getAttributes()).isEmpty();
		assertThat(l1.getLabels()).hasSize(2);

		// Sort the children so test is stable regardless of order
		final var children = l1.getLabels().stream()
			.sorted(Comparator.comparing(Label::getResourceName))
			.toList();

		final var l2a = children.get(0);
		final var l2b = children.get(1);

		assertThat(l2a.getResourceName()).isEqualTo("level2a");
		assertThat(l2b.getResourceName()).isEqualTo("level2b");

		assertThat(l2a.getLabels()).hasSize(1);
		assertThat(l2b.getLabels()).isEmpty();

		final var l3 = l2a.getLabels().getFirst();
		assertThat(l3.getResourceName()).isEqualTo("level3");
		assertThat(l3.getLabels()).isEmpty();
	}

	@Test
	void toLabelsForEmptyEntityList() {

		final var result = MetadataMapper.toLabels(emptyList());

		assertThat(result).isNull();
	}

	@Test
	void toLabelsForNull() {

		final var result = MetadataMapper.toLabels(null);

		assertThat(result).isNull();
	}

	@Test
	void toMetadataLabelEntityList() {

		// Arrange
		final var municipalityId = "2289";
		final var namespace = "namespace-hierarchy-1";

		final var level3 = new Label()
			.withId("level3-id")
			.withResourceName("level3");

		final var level2a = new Label()
			.withId("level2a-id")
			.withResourceName("level2a")
			.withLabels(List.of(level3));

		final var level2b = new Label()
			.withId("level2b-id")
			.withResourceName("level2b");

		final var level1 = new Label()
			.withId("level1-id")
			.withResourceName("level1")
			.withLabels(List.of(level2a, level2b));

		final var parent = new Label()
			.withId("parent-id")
			.withResourceName("parent")
			.withLabels(List.of(level1))
			.withAttributes(List.of(
				LabelAttribute.create().withKey("escalationEmail").withValue("escalation@example.com")));

		// Act
		final var result = MetadataMapper.toMetadataLabelEntityList(namespace, municipalityId, List.of(parent));

		// Assert
		assertThat(result)
			.hasSize(1)
			.first()
			.satisfies(parentEntity -> {
				assertThat(parentEntity.getResourceName()).isEqualTo("parent");
				assertThat(parentEntity.getMunicipalityId()).isEqualTo(municipalityId);
				assertThat(parentEntity.getNamespace()).isEqualTo(namespace);
				assertThat(parentEntity.getAttributes())
					.extracting(LabelAttributeEmbeddable::getKey, LabelAttributeEmbeddable::getValue)
					.containsExactly(tuple("escalationEmail", "escalation@example.com"));
				assertThat(parentEntity.getMetadataLabels()).hasSize(1);

				final var level1Entity = parentEntity.getMetadataLabels().getFirst();
				assertThat(level1Entity.getResourceName()).isEqualTo("level1");
				assertThat(level1Entity.getParent()).isEqualTo(parentEntity);
				assertThat(level1Entity.getAttributes()).isEmpty();
				assertThat(level1Entity.getMetadataLabels()).hasSize(2);

				final var level2aEntity = level1Entity.getMetadataLabels().get(0);
				final var level2bEntity = level1Entity.getMetadataLabels().get(1);

				assertThat(level2aEntity.getResourceName()).isEqualTo("level2a");
				assertThat(level2aEntity.getParent()).isEqualTo(level1Entity);
				assertThat(level2aEntity.getMetadataLabels()).hasSize(1);

				final var level3Entity = level2aEntity.getMetadataLabels().getFirst();
				assertThat(level3Entity.getResourceName()).isEqualTo("level3");
				assertThat(level3Entity.getParent()).isEqualTo(level2aEntity);

				assertThat(level2bEntity.getResourceName()).isEqualTo("level2b");
				assertThat(level2bEntity.getParent()).isEqualTo(level1Entity);
				assertThat(level2bEntity.getMetadataLabels()).isEmpty();
			});
	}

	@Test
	void toMetadataLabelEntityListForEmptyLabelsList() {

		final var result = MetadataMapper.toMetadataLabelEntityList("any", "any", emptyList());

		assertThat(result).isEmpty();
	}

	@Test
	void toMetadataLabelEntityListForEmptyNullLabelsList() {

		final var result = MetadataMapper.toMetadataLabelEntityList("any", "any", null);

		assertThat(result).isEmpty();
	}

	@Test
	void updateMetadataLabelEntitiesReplacesAttributesInPlace() {

		// Arrange — existing entity carries the original attribute list reference; we want it preserved
		final var existing = MetadataLabelEntity.create()
			.withId("label-id")
			.withMunicipalityId("2289")
			.withNamespace("ns")
			.withResourceName("LABEL")
			.withAttributes(new ArrayList<>(List.of(
				LabelAttributeEmbeddable.create().withKey("escalationEmail").withValue("old@example.com"),
				LabelAttributeEmbeddable.create().withKey("toBeRemoved").withValue("x"))));
		final var attributesRef = existing.getAttributes();

		final var incoming = new Label()
			.withId("label-id")
			.withResourceName("LABEL")
			.withAttributes(List.of(
				LabelAttribute.create().withKey("escalationEmail").withValue("new@example.com"),
				LabelAttribute.create().withKey("owner").withValue("team-a")));

		final var existingList = new ArrayList<>(List.of(existing));

		// Act
		MetadataMapper.updateMetadataLabelEntities(existingList, List.of(incoming), "ns", "2289");

		// Assert — same list instance is reused (orphan-removal contract), with new contents
		assertThat(existing.getAttributes()).isSameAs(attributesRef);
		assertThat(existing.getAttributes())
			.extracting(LabelAttributeEmbeddable::getKey, LabelAttributeEmbeddable::getValue)
			.containsExactly(
				tuple("escalationEmail", "new@example.com"),
				tuple("owner", "team-a"));
	}

	@Test
	void updateMetadataLabelEntitiesClearsAttributesWhenIncomingIsNull() {

		final var existing = MetadataLabelEntity.create()
			.withId("label-id")
			.withMunicipalityId("2289")
			.withNamespace("ns")
			.withResourceName("LABEL")
			.withAttributes(new ArrayList<>(List.of(
				LabelAttributeEmbeddable.create().withKey("escalationEmail").withValue("old@example.com"))));

		final var incoming = new Label()
			.withId("label-id")
			.withResourceName("LABEL");

		final var existingList = new ArrayList<>(List.of(existing));

		MetadataMapper.updateMetadataLabelEntities(existingList, List.of(incoming), "ns", "2289");

		assertThat(existing.getAttributes()).isEmpty();
	}

	// =================================================================
	// Phase tests
	// =================================================================

	@Test
	void toPhase() {
		final var created = now().minusDays(1);
		final var modified = now();
		final var id = "phase-id";
		final var name = "INVESTIGATION";
		final var displayName = "Utredning";
		final var description = "Fas för utredning";
		final var phaseOrder = 2;
		final var allowedStatuses = List.of("IN_PROGRESS", "WAITING");
		final var transitionEntity = PhaseTransitionEntity.create()
			.withId("transition-id")
			.withTargetPhaseId("target-phase-id")
			.withDescription("To decision");

		final var entity = PhaseEntity.create()
			.withId(id)
			.withName(name)
			.withDisplayName(displayName)
			.withDescription(description)
			.withPhaseOrder(phaseOrder)
			.withAllowedStatuses(allowedStatuses)
			.withTransitions(List.of(transitionEntity))
			.withCreated(created)
			.withModified(modified);

		final var bean = MetadataMapper.toPhase(entity);

		assertThat(bean.getId()).isEqualTo(id);
		assertThat(bean.getName()).isEqualTo(name);
		assertThat(bean.getDisplayName()).isEqualTo(displayName);
		assertThat(bean.getDescription()).isEqualTo(description);
		assertThat(bean.getPhaseOrder()).isEqualTo(phaseOrder);
		assertThat(bean.getAllowedStatuses()).isEqualTo(allowedStatuses);
		assertThat(bean.getTransitions()).hasSize(1);
		assertThat(bean.getTransitions().getFirst().getId()).isEqualTo("transition-id");
		assertThat(bean.getTransitions().getFirst().getTargetPhaseId()).isEqualTo("target-phase-id");
		assertThat(bean.getCreated()).isEqualTo(created);
		assertThat(bean.getModified()).isEqualTo(modified);
	}

	@Test
	void toPhaseForEmptyEntity() {
		assertThat(MetadataMapper.toPhase(PhaseEntity.create()))
			.hasAllNullFieldsOrPropertiesExcept("transitions", "allowedStatuses", "deprecated")
			.satisfies(phase -> {
				assertThat(phase.getTransitions()).isEmpty();
			});
	}

	@Test
	void toPhaseForNull() {
		assertThat(MetadataMapper.toPhase(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toPhaseEntityArguments")
	void toPhaseEntity(final String namespace, final String municipalityId, final Phase phase, final PhaseEntity expectedResult) {
		assertThat(MetadataMapper.toPhaseEntity(namespace, municipalityId, phase)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toPhaseEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, Phase.create().withName("name"), null),
			Arguments.of(null, "municipalityId", Phase.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", Phase.create().withName("name").withDisplayName("Display").withDescription("Desc").withPhaseOrder(1).withAllowedStatuses(List.of("NEW")),
				PhaseEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("Display").withDescription("Desc").withPhaseOrder(1).withAllowedStatuses(List.of("NEW"))),
			Arguments.of("namespace", "municipalityId", Phase.create().withName("name"),
				PhaseEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withAllowedStatuses(emptyList())));
	}

	@Test
	void updatePhaseEntity() {
		final var entity = PhaseEntity.create()
			.withName("OLD")
			.withDisplayName("Old Display")
			.withDescription("Old Desc")
			.withPhaseOrder(1)
			.withAllowedStatuses(List.of("OLD_STATUS"));

		final var phase = Phase.create()
			.withName("NEW")
			.withDisplayName("New Display")
			.withDescription("New Desc")
			.withPhaseOrder(5)
			.withAllowedStatuses(List.of("NEW_STATUS"));

		final var result = MetadataMapper.updatePhaseEntity(entity, phase);

		assertThat(result).isSameAs(entity);
		assertThat(result.getName()).isEqualTo("NEW");
		assertThat(result.getDisplayName()).isEqualTo("New Display");
		assertThat(result.getDescription()).isEqualTo("New Desc");
		assertThat(result.getPhaseOrder()).isEqualTo(5);
		assertThat(result.getAllowedStatuses()).containsExactly("NEW_STATUS");
	}

	@Test
	void updatePhaseEntityWithPartialUpdate() {
		final var entity = PhaseEntity.create()
			.withName("OLD")
			.withDisplayName("Old Display")
			.withDescription("Old Desc")
			.withPhaseOrder(1)
			.withAllowedStatuses(List.of("OLD_STATUS"));

		final var phase = Phase.create().withDisplayName("New Display");

		final var result = MetadataMapper.updatePhaseEntity(entity, phase);

		assertThat(result.getName()).isEqualTo("OLD");
		assertThat(result.getDisplayName()).isEqualTo("New Display");
		assertThat(result.getDescription()).isEqualTo("Old Desc");
		assertThat(result.getPhaseOrder()).isEqualTo(1);
		assertThat(result.getAllowedStatuses()).containsExactly("OLD_STATUS");
	}

	@Test
	void updatePhaseEntityWithNullPhase() {
		final var entity = PhaseEntity.create().withName("OLD");

		final var result = MetadataMapper.updatePhaseEntity(entity, null);

		assertThat(result).isSameAs(entity);
		assertThat(result.getName()).isEqualTo("OLD");
	}

	// =================================================================
	// Phase Transition tests
	// =================================================================

	@Test
	void toPhaseTransition() {
		final var id = "transition-id";
		final var targetPhaseId = "target-id";
		final var description = "Go to decision";

		final var entity = PhaseTransitionEntity.create()
			.withId(id)
			.withTargetPhaseId(targetPhaseId)
			.withDescription(description);

		final var bean = MetadataMapper.toPhaseTransition(entity);

		assertThat(bean.getId()).isEqualTo(id);
		assertThat(bean.getTargetPhaseId()).isEqualTo(targetPhaseId);
		assertThat(bean.getDescription()).isEqualTo(description);
	}

	@Test
	void toPhaseTransitionForEmptyEntity() {
		assertThat(MetadataMapper.toPhaseTransition(PhaseTransitionEntity.create())).hasAllNullFieldsOrPropertiesExcept("deprecated");
	}

	@Test
	void toPhaseTransitionForNull() {
		assertThat(MetadataMapper.toPhaseTransition(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toPhaseTransitionEntityArguments")
	void toPhaseTransitionEntity(final PhaseEntity phaseEntity, final PhaseTransition transition, final boolean expectNull) {
		final var result = MetadataMapper.toPhaseTransitionEntity(phaseEntity, transition);
		if (expectNull) {
			assertThat(result).isNull();
		} else {
			assertThat(result).isNotNull();
			assertThat(result.getPhaseEntity()).isEqualTo(phaseEntity);
			assertThat(result.getTargetPhaseId()).isEqualTo(transition.getTargetPhaseId());
			assertThat(result.getDescription()).isEqualTo(transition.getDescription());
		}
	}

	private static Stream<Arguments> toPhaseTransitionEntityArguments() {
		final var phaseEntity = PhaseEntity.create().withId("phase-id");
		final var transition = PhaseTransition.create().withTargetPhaseId("target-id").withDescription("desc");
		return Stream.of(
			Arguments.of(null, transition, true),
			Arguments.of(phaseEntity, null, true),
			Arguments.of(null, null, true),
			Arguments.of(phaseEntity, transition, false));
	}

	// =================================================================
	// MeasureType tests
	// =================================================================

	/**
	 * The key on measure_type_groups is as case insensitive as the column collation, so a group differing from an
	 * earlier one only in case is dropped when the request is turned into what the entity holds.
	 */
	@Test
	void toMeasureTypeEntityDropsGroupsDifferingOnlyInCase() {
		final var entity = MetadataMapper.toMeasureTypeEntity("namespace", "2281",
			MeasureType.create().withName("TYPE").withMeasureGroups(List.of("MANAGERS", "managers", "LEADERS")));

		assertThat(entity.getMeasureGroups()).containsExactly("MANAGERS", "LEADERS");
	}

	@Test
	void toMeasureType() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();
		final var name = "measureTypeName";
		final var displayName = "displayName";
		final var measureGroups = Set.of("MANAGERS", "LEADERS");

		final var entity = MeasureTypeEntity.create()
			.withCreated(created)
			.withModified(modified)
			.withName(name)
			.withDisplayName(displayName)
			.withMeasureGroups(measureGroups);

		final var bean = MetadataMapper.toMeasureType(entity);

		assertThat(bean.getCreated()).isEqualTo(created);
		assertThat(bean.getModified()).isEqualTo(modified);
		assertThat(bean.getName()).isEqualTo(name);
		assertThat(bean.getDisplayName()).isEqualTo(displayName);
		assertThat(bean.getMeasureGroups()).containsExactlyInAnyOrderElementsOf(measureGroups);
	}

	@Test
	void toMeasureTypeForEmptyEntity() {
		assertThat(MetadataMapper.toMeasureType(MeasureTypeEntity.create())).hasAllNullFieldsOrPropertiesExcept("deprecated");
	}

	@Test
	void toMeasureTypeForNull() {
		assertThat(MetadataMapper.toMeasureType(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toMeasureTypeEntityArguments")
	void toMeasureTypeEntity(final String namespace, final String municipalityId, final MeasureType measureType, final MeasureTypeEntity expectedResult) {
		assertThat(MetadataMapper.toMeasureTypeEntity(namespace, municipalityId, measureType)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toMeasureTypeEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, MeasureType.create().withName("name").withMeasureGroups(List.of("group")), null),
			Arguments.of(null, "municipalityId", MeasureType.create().withName("name").withMeasureGroups(List.of("group")), null),
			Arguments.of("namespace", "municipalityId", MeasureType.create().withName("name").withMeasureGroups(List.of("group")),
				MeasureTypeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withMeasureGroups(Set.of("group"))),
			Arguments.of("namespace", "municipalityId", MeasureType.create().withName("name").withDisplayName("displayName").withMeasureGroups(List.of("group")),
				MeasureTypeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName").withMeasureGroups(Set.of("group"))));
	}

	@Test
	void testUpdateMeasureTypeEntity() {
		final var entity = MeasureTypeEntity.create()
			.withName("oldName")
			.withDisplayName("oldDisplayName")
			.withMeasureGroups(Set.of("oldGroup"))
			.withSortOrder(1);

		final var measureType = MeasureType.create()
			.withName("newName")
			.withDisplayName("newDisplayName")
			.withMeasureGroups(List.of("newGroup"))
			.withSortOrder(2)
			.withDeprecated(true);

		final var result = MetadataMapper.updateMeasureTypeEntity(entity, measureType);

		assertThat(result.getName()).isEqualTo("newName");
		assertThat(result.getDisplayName()).isEqualTo("newDisplayName");
		assertThat(result.getMeasureGroups()).containsExactly("newGroup");
		assertThat(result.getSortOrder()).isEqualTo(2);
		assertThat(result.isDeprecated()).isTrue();
	}

	@Test
	void testUpdateMeasureTypeEntityWithNull() {
		final var entity = MeasureTypeEntity.create().withName("name");
		assertThat(MetadataMapper.updateMeasureTypeEntity(entity, null)).isEqualTo(entity);
	}

	// =================================================================
	// DecisionOutcome tests
	// =================================================================

	@Test
	void toDecisionOutcome() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();

		final var entity = DecisionOutcomeEntity.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("APPROVAL")
			.withDisplayName("Bifall")
			.withSortOrder(1)
			.withDeprecated(true);

		assertThat(MetadataMapper.toDecisionOutcome(entity)).isEqualTo(DecisionOutcome.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("APPROVAL")
			.withDisplayName("Bifall")
			.withSortOrder(1)
			.withDeprecated(true));
	}

	@Test
	void toDecisionOutcomeForNull() {
		assertThat(MetadataMapper.toDecisionOutcome(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toDecisionOutcomeEntityArguments")
	void toDecisionOutcomeEntity(final String namespace, final String municipalityId, final DecisionOutcome decisionOutcome, final DecisionOutcomeEntity expectedResult) {
		assertThat(MetadataMapper.toDecisionOutcomeEntity(namespace, municipalityId, decisionOutcome)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toDecisionOutcomeEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, DecisionOutcome.create().withName("name"), null),
			Arguments.of(null, "municipalityId", DecisionOutcome.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", DecisionOutcome.create().withName("name"),
				DecisionOutcomeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name")),
			Arguments.of("namespace", "municipalityId", DecisionOutcome.create().withName("name").withDisplayName("displayName").withSortOrder(2).withDeprecated(true),
				DecisionOutcomeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName").withSortOrder(2).withDeprecated(true)));
	}

	@Test
	void updateDecisionOutcomeEntity() {
		final var entity = DecisionOutcomeEntity.create().withName("oldName").withDisplayName("oldDisplayName").withSortOrder(1);

		final var result = MetadataMapper.updateDecisionOutcomeEntity(entity, DecisionOutcome.create()
			.withName("newName")
			.withDisplayName("newDisplayName")
			.withSortOrder(2)
			.withDeprecated(true));

		assertThat(result.getName()).isEqualTo("newName");
		assertThat(result.getDisplayName()).isEqualTo("newDisplayName");
		assertThat(result.getSortOrder()).isEqualTo(2);
		assertThat(result.isDeprecated()).isTrue();
	}

	@Test
	void updateDecisionOutcomeEntityLeavesOmittedFieldsAlone() {
		final var entity = DecisionOutcomeEntity.create().withName("name").withDisplayName("displayName").withSortOrder(1).withDeprecated(true);

		final var result = MetadataMapper.updateDecisionOutcomeEntity(entity, DecisionOutcome.create());

		assertThat(result).isEqualTo(DecisionOutcomeEntity.create().withName("name").withDisplayName("displayName").withSortOrder(1).withDeprecated(true));
	}

	@Test
	void updateDecisionOutcomeEntityWithNull() {
		final var entity = DecisionOutcomeEntity.create().withName("name");
		assertThat(MetadataMapper.updateDecisionOutcomeEntity(entity, null)).isEqualTo(entity);
	}

	// =================================================================
	// ResolutionCode tests
	// =================================================================

	@Test
	void toResolutionCode() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();

		final var entity = ResolutionCodeEntity.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("SOLVED")
			.withDisplayName("Löst")
			.withDescription("Ärendet är löst")
			.withSortOrder(1)
			.withDeprecated(true);

		assertThat(MetadataMapper.toResolutionCode(entity)).isEqualTo(ResolutionCode.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("SOLVED")
			.withDisplayName("Löst")
			.withDescription("Ärendet är löst")
			.withSortOrder(1)
			.withDeprecated(true));
	}

	@Test
	void toResolutionCodeForNull() {
		assertThat(MetadataMapper.toResolutionCode(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toResolutionCodeEntityArguments")
	void toResolutionCodeEntity(final String namespace, final String municipalityId, final ResolutionCode resolutionCode, final ResolutionCodeEntity expectedResult) {
		assertThat(MetadataMapper.toResolutionCodeEntity(namespace, municipalityId, resolutionCode)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toResolutionCodeEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, ResolutionCode.create().withName("name"), null),
			Arguments.of(null, "municipalityId", ResolutionCode.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", ResolutionCode.create().withName("name"),
				ResolutionCodeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name")),
			Arguments.of("namespace", "municipalityId", ResolutionCode.create().withName("name").withDisplayName("displayName").withDescription("description").withSortOrder(2).withDeprecated(true),
				ResolutionCodeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName").withDescription("description").withSortOrder(2).withDeprecated(true)));
	}

	@Test
	void updateResolutionCodeEntity() {
		final var entity = ResolutionCodeEntity.create().withName("name").withDisplayName("oldDisplayName").withDescription("oldDescription").withSortOrder(1);

		final var result = MetadataMapper.updateResolutionCodeEntity(entity, ResolutionCode.create()
			.withName("newName")
			.withDisplayName("newDisplayName")
			.withDescription("newDescription")
			.withSortOrder(2)
			.withDeprecated(true));

		// The name is the key errands hold the code by, and is never changed
		assertThat(result.getName()).isEqualTo("name");
		assertThat(result.getDisplayName()).isEqualTo("newDisplayName");
		assertThat(result.getDescription()).isEqualTo("newDescription");
		assertThat(result.getSortOrder()).isEqualTo(2);
		assertThat(result.isDeprecated()).isTrue();
	}

	@Test
	void updateResolutionCodeEntityLeavesOmittedFieldsAlone() {
		final var entity = ResolutionCodeEntity.create().withName("name").withDisplayName("displayName").withDescription("description").withSortOrder(1).withDeprecated(true);

		final var result = MetadataMapper.updateResolutionCodeEntity(entity, ResolutionCode.create());

		assertThat(result).isEqualTo(ResolutionCodeEntity.create().withName("name").withDisplayName("displayName").withDescription("description").withSortOrder(1).withDeprecated(true));
	}

	@Test
	void updateResolutionCodeEntityWithNull() {
		final var entity = ResolutionCodeEntity.create().withName("name");
		assertThat(MetadataMapper.updateResolutionCodeEntity(entity, null)).isEqualTo(entity);
	}

	// =================================================================
	// StatementOutcome tests
	// =================================================================

	@Test
	void toStatementOutcome() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();

		final var entity = StatementOutcomeEntity.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("NO_RESPONSE")
			.withDisplayName("Inget svar")
			.withSortOrder(1)
			.withResponded(false)
			.withDeprecated(true);

		assertThat(MetadataMapper.toStatementOutcome(entity)).isEqualTo(StatementOutcome.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("NO_RESPONSE")
			.withDisplayName("Inget svar")
			.withSortOrder(1)
			.withResponded(false)
			.withDeprecated(true));
	}

	@Test
	void toStatementOutcomeForNull() {
		assertThat(MetadataMapper.toStatementOutcome(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toStatementOutcomeEntityArguments")
	void toStatementOutcomeEntity(final String namespace, final String municipalityId, final StatementOutcome statementOutcome, final StatementOutcomeEntity expectedResult) {
		assertThat(MetadataMapper.toStatementOutcomeEntity(namespace, municipalityId, statementOutcome)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toStatementOutcomeEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, StatementOutcome.create().withName("name"), null),
			Arguments.of(null, "municipalityId", StatementOutcome.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", StatementOutcome.create().withName("name").withDisplayName("displayName").withSortOrder(2).withResponded(false).withDeprecated(true),
				StatementOutcomeEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName").withSortOrder(2).withResponded(false).withDeprecated(true)));
	}

	/**
	 * An outcome registered without saying whether it means a response is taken to mean one, which holds a statement
	 * completed with it to the time of the response.
	 */
	@Test
	void toStatementOutcomeEntityMeansAResponseUnlessToldOtherwise() {
		assertThat(MetadataMapper.toStatementOutcomeEntity("namespace", "municipalityId", StatementOutcome.create().withName("SUPPORTS")).isResponded()).isTrue();
	}

	@Test
	void updateStatementOutcomeEntity() {
		final var entity = StatementOutcomeEntity.create().withName("oldName").withDisplayName("oldDisplayName").withSortOrder(1).withResponded(true);

		final var result = MetadataMapper.updateStatementOutcomeEntity(entity, StatementOutcome.create()
			.withName("newName")
			.withDisplayName("newDisplayName")
			.withSortOrder(2)
			.withResponded(false)
			.withDeprecated(true));

		assertThat(result.getName()).isEqualTo("newName");
		assertThat(result.getDisplayName()).isEqualTo("newDisplayName");
		assertThat(result.getSortOrder()).isEqualTo(2);
		assertThat(result.isResponded()).isFalse();
		assertThat(result.isDeprecated()).isTrue();
	}

	/**
	 * A patch leaving out whether the outcome means a response does not turn one that does not into one that does.
	 */
	@Test
	void updateStatementOutcomeEntityLeavesOmittedFieldsAlone() {
		final var entity = StatementOutcomeEntity.create().withName("NO_RESPONSE").withDisplayName("displayName").withSortOrder(1).withResponded(false).withDeprecated(true);

		final var result = MetadataMapper.updateStatementOutcomeEntity(entity, StatementOutcome.create());

		assertThat(result).isEqualTo(StatementOutcomeEntity.create().withName("NO_RESPONSE").withDisplayName("displayName").withSortOrder(1).withResponded(false).withDeprecated(true));
	}

	@Test
	void updateStatementOutcomeEntityWithNull() {
		final var entity = StatementOutcomeEntity.create().withName("name");
		assertThat(MetadataMapper.updateStatementOutcomeEntity(entity, null)).isEqualTo(entity);
	}

	// =================================================================
	// NoteCategory tests
	// =================================================================

	@Test
	void toNoteCategory() {
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();

		final var entity = NoteCategoryEntity.create()
			.withId("id")
			.withNamespace("namespace")
			.withMunicipalityId("municipalityId")
			.withCreated(created)
			.withModified(modified)
			.withName("PHONE_CALL")
			.withDisplayName("Telefonsamtal")
			.withSortOrder(1)
			.withDeprecated(true);

		assertThat(MetadataMapper.toNoteCategory(entity)).isEqualTo(NoteCategory.create()
			.withId("id")
			.withCreated(created)
			.withModified(modified)
			.withName("PHONE_CALL")
			.withDisplayName("Telefonsamtal")
			.withSortOrder(1)
			.withDeprecated(true));
	}

	@Test
	void toNoteCategoryForNull() {
		assertThat(MetadataMapper.toNoteCategory(null)).isNull();
	}

	@ParameterizedTest
	@MethodSource(value = "toNoteCategoryEntityArguments")
	void toNoteCategoryEntity(final String namespace, final String municipalityId, final NoteCategory noteCategory, final NoteCategoryEntity expectedResult) {
		assertThat(MetadataMapper.toNoteCategoryEntity(namespace, municipalityId, noteCategory)).isEqualTo(expectedResult);
	}

	private static Stream<Arguments> toNoteCategoryEntityArguments() {
		return Stream.of(
			Arguments.of("namespace", "municipalityId", null, null),
			Arguments.of("namespace", null, NoteCategory.create().withName("name"), null),
			Arguments.of(null, "municipalityId", NoteCategory.create().withName("name"), null),
			Arguments.of("namespace", "municipalityId", NoteCategory.create().withName("name").withDisplayName("displayName").withSortOrder(2).withDeprecated(true),
				NoteCategoryEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDisplayName("displayName").withSortOrder(2).withDeprecated(true)),
			Arguments.of("namespace", "municipalityId", NoteCategory.create().withName("name"),
				NoteCategoryEntity.create().withNamespace("namespace").withMunicipalityId("municipalityId").withName("name").withDeprecated(false)));
	}

	@Test
	void updateNoteCategoryEntity() {
		final var entity = NoteCategoryEntity.create().withName("oldName").withDisplayName("oldDisplayName").withSortOrder(1);

		final var result = MetadataMapper.updateNoteCategoryEntity(entity, NoteCategory.create()
			.withName("newName")
			.withDisplayName("newDisplayName")
			.withSortOrder(2)
			.withDeprecated(true));

		assertThat(result).isEqualTo(NoteCategoryEntity.create().withName("newName").withDisplayName("newDisplayName").withSortOrder(2).withDeprecated(true));
	}

	@Test
	void updateNoteCategoryEntityLeavesOmittedFieldsAlone() {
		final var entity = NoteCategoryEntity.create().withName("PHONE_CALL").withDisplayName("displayName").withSortOrder(1).withDeprecated(true);

		final var result = MetadataMapper.updateNoteCategoryEntity(entity, NoteCategory.create());

		assertThat(result).isEqualTo(NoteCategoryEntity.create().withName("PHONE_CALL").withDisplayName("displayName").withSortOrder(1).withDeprecated(true));
	}

	@Test
	void updateNoteCategoryEntityWithNull() {
		final var entity = NoteCategoryEntity.create().withName("name");
		assertThat(MetadataMapper.updateNoteCategoryEntity(entity, null)).isEqualTo(entity);
	}
}
