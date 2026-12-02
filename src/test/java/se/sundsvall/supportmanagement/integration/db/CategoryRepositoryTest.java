package se.sundsvall.supportmanagement.integration.db;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.supportmanagement.integration.db.model.CategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.TypeEntity;

import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.groups.Tuple.tuple;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

/**
 * CategoryRepository tests.
 *
 * @see <a href="file:src/test/resources/db/testdata.sql">src/test/resources/db/testdata.sql</a> for data setup.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@ActiveProfiles("junit")
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-junit.sql"
})
class CategoryRepositoryTest {
	private static final String TEST_ID = "aa000000-0000-0000-0000-000000000101";

	@Autowired
	private CategoryRepository categoryRepository;

	@Test
	void create() {
		// Setup
		final var municipalityId = "2281";
		final var name = "category-4";
		final var namespace = "namespace-1";
		final var displayName = "category-display-name-4";
		final var typeName = "type-1";
		final var typeDisplayName = "type-displayname-1";
		final var filter = CategoryEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(name)
			.withNamespace(namespace);
		final var entityToSave = CategoryEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(name)
			.withNamespace(namespace)
			.withDisplayName(displayName)
			.withTypes(List.of(TypeEntity.create().withName(typeName).withDisplayName(typeDisplayName)));

		// Assertions before execution
		assertThat(categoryRepository.findOne(Example.of(filter))).isEmpty();

		// Execution
		categoryRepository.save(entityToSave);

		// Assertions after execution
		final var persistedEntity = categoryRepository.findOne(Example.of(filter));

		assertThat(persistedEntity).isPresent();
		assertThat(persistedEntity.get().getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(persistedEntity.get().getName()).isEqualTo(name);
		assertThat(persistedEntity.get().getDisplayName()).isEqualTo(displayName);
		assertThat(persistedEntity.get().getNamespace()).isEqualTo(namespace);
		assertThat(persistedEntity.get().getCreated()).isCloseTo(OffsetDateTime.now(), within(2, SECONDS));
		assertThat(persistedEntity.get().getModified()).isNull();
		assertThat(persistedEntity.get().getTypes()).hasSize(1)
			.extracting(
				TypeEntity::getName,
				TypeEntity::getDisplayName)
			.containsExactly(
				tuple(typeName, typeDisplayName));
	}

	@Test
	void update() {
		// Setup
		final var municipalityId = "2281";
		final var name = "category-1";
		final var namespace = "namespace-1";
		final var filter = CategoryEntity.create()
			.withMunicipalityId(municipalityId)
			.withName(name)
			.withNamespace(namespace);

		final var newName = "changed-name";
		final var newTypeName = "changed-type-name";
		final var newTypeDisplayName = "changed-type-display-name";
		final var existingEntity = categoryRepository.findOne(Example.of(filter)).orElseThrow();
		final var changedTypeList = List.of(TypeEntity.create().withName(newTypeName).withDisplayName(newTypeDisplayName).withCategoryEntity(existingEntity));

		// Execution
		existingEntity.withName(newName).withTypes(changedTypeList);
		categoryRepository.save(existingEntity);

		// Assertions
		assertThat(categoryRepository.findOne(Example.of(filter))).isNotPresent();

		final var updatedEntity = categoryRepository.findOne(Example.of(filter.withName(newName)));
		assertThat(updatedEntity).isPresent();
		assertThat(updatedEntity.get().getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(updatedEntity.get().getName()).isEqualTo(newName);
		assertThat(updatedEntity.get().getNamespace()).isEqualTo(namespace);
		assertThat(updatedEntity.get().getTypes()).hasSize(1)
			.extracting(
				TypeEntity::getName,
				TypeEntity::getDisplayName)
			.containsExactly(
				tuple(newTypeName, newTypeDisplayName));
		assertThat(updatedEntity.get().getModified()).isCloseTo(OffsetDateTime.now(), within(2, SECONDS));
	}

	@Test
	void findAllByNamespaceAndMunicipalityId() {
		// Setup
		final var municipalityId = "2281";
		final var namespace = "namespace-1";

		final var matches = categoryRepository.findAllByNamespaceAndMunicipalityId(namespace, municipalityId, Sort.unsorted());

		assertThat(matches).hasSize(3)
			.extracting(
				CategoryEntity::getDisplayName,
				CategoryEntity::getId,
				CategoryEntity::getMunicipalityId,
				CategoryEntity::getName,
				CategoryEntity::getNamespace)
			.containsExactlyInAnyOrder(
				tuple("category-display-name-1", "aa000000-0000-0000-0000-000000000100", municipalityId, "category-1", namespace),
				tuple("category-display-name-2", "aa000000-0000-0000-0000-000000000101", municipalityId, "category-2", namespace),
				tuple("category-display-name-3", "aa000000-0000-0000-0000-000000000102", municipalityId, "category-3", namespace));

		final var verifications = Map.of(
			"category-1", List.of(
				tuple("type-display-name-1", "escalation-email-1", 100L, "type-1"),
				tuple("type-display-name-2", "escalation-email-2", 101L, "type-2"),
				tuple("type-display-name-3", "escalation-email-3", 102L, "type-3")),
			"category-2", List.of(
				tuple("type-display-name-1", "escalation-email-1", 103L, "type-1"),
				tuple("type-display-name-2", "escalation-email-2", 104L, "type-2")),
			"category-3", List.of(
				tuple("type-display-name-1", "escalation-email-1", 105L, "type-1")));

		verifyTypes(matches, verifications);
	}

	@Test
	void getCategoryByIdAndNamespaceAndMunicipalityId() {
		// Setup
		final var id = "aa000000-0000-0000-0000-000000000100";
		final var municipalityId = "2281";
		final var namespace = "namespace-1";

		final var categoryEntity = categoryRepository.getByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId);

		assertThat(categoryEntity).isNotNull();
		assertThat(categoryEntity.getDisplayName()).isEqualTo("category-display-name-1");
		assertThat(categoryEntity.getId()).isEqualTo(id);
		assertThat(categoryEntity.getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(categoryEntity.getName()).isEqualTo("category-1");
		assertThat(categoryEntity.getNamespace()).isEqualTo(namespace);
	}

	@Test
	void findByIdAndNamespaceAndMunicipalityId() {
		// Setup
		final var id = "aa000000-0000-0000-0000-000000000100";
		final var municipalityId = "2281";
		final var namespace = "namespace-1";

		// Execution & assertion
		assertThat(categoryRepository.findByIdAndNamespaceAndMunicipalityId(id, namespace, municipalityId)).hasValueSatisfying(categoryEntity -> {
			assertThat(categoryEntity.getId()).isEqualTo(id);
			assertThat(categoryEntity.getName()).isEqualTo("category-1");
		});
		assertThat(categoryRepository.findByIdAndNamespaceAndMunicipalityId(id, "namespace-2", municipalityId)).isEmpty();
		assertThat(categoryRepository.findByIdAndNamespaceAndMunicipalityId(id, namespace, "2309")).isEmpty();
	}

	@Test
	void existsByIdAndNamespaceAndMunicipalityId() {
		// Setup
		final var municipalityId = "2281";
		final var namespace = "namespace-1";
		final var nonExistingId = "00000000-0000-0000-0000-000000000000";

		// Execution & assertion
		assertThat(categoryRepository.existsByIdAndNamespaceAndMunicipalityId(TEST_ID, namespace, municipalityId)).isTrue();
		assertThat(categoryRepository.existsByIdAndNamespaceAndMunicipalityId(nonExistingId, namespace, municipalityId)).isFalse();
	}

	@Test
	void existsByNamespaceAndMunicipalityIdAndName() {
		// Setup
		final var municipalityId = "2281";
		final var namespace = "namespace-1";
		final var existing_categoryname = "category-3";
		final var nonexisting_categoryname = "category-4";

		// Execution & assertion
		assertThat(categoryRepository.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, existing_categoryname)).isTrue();
		assertThat(categoryRepository.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, nonexisting_categoryname)).isFalse();
	}

	private void verifyTypes(final List<CategoryEntity> matches, final Map<String, List<Tuple>> verifications) {
		verifications.entrySet()
			.forEach(entry -> assertThat(extractTypes(matches, entry))
				.hasSize(entry.getValue().size())
				.extracting(
					TypeEntity::getDisplayName,
					TypeEntity::getEscalationEmail,
					TypeEntity::getId,
					TypeEntity::getName)
				.containsExactlyInAnyOrderElementsOf(entry.getValue()));
	}

	private List<TypeEntity> extractTypes(final List<CategoryEntity> matches, final Entry<String, List<Tuple>> entry) {
		return matches.stream()
			.filter(ct -> entry.getKey().equals(ct.getName())).findAny()
			.map(CategoryEntity::getTypes)
			.orElseThrow();
	}

	@Test
	void delete() {
		// Setup
		final var existingEntity = categoryRepository.findById(TEST_ID).orElseThrow();

		// Execution
		categoryRepository.deleteByIdAndNamespaceAndMunicipalityId(TEST_ID, existingEntity.getNamespace(), existingEntity.getMunicipalityId());

		// Assertions
		assertThat(categoryRepository.findById(TEST_ID)).isNotPresent();
	}
}
