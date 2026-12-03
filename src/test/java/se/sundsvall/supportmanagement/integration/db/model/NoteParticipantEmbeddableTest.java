package se.sundsvall.supportmanagement.integration.db.model;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;

class NoteParticipantEmbeddableTest {

	@Test
	void hasValidBean() {
		MatcherAssert.assertThat(NoteParticipantEmbeddable.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void hasValidBuilderMethods() {

		// Arrange
		final var name = "Kim Andersson";
		final var organizationName = "Miljökontoret";
		final var externalIdType = "EMPLOYEE_ID";
		final var externalId = "kim01and";
		final var role = "Inspector";

		// Act
		final var result = NoteParticipantEmbeddable.create()
			.withName(name)
			.withOrganizationName(organizationName)
			.withExternalIdType(externalIdType)
			.withExternalId(externalId)
			.withRole(role);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getOrganizationName()).isEqualTo(organizationName);
		assertThat(result.getExternalIdType()).isEqualTo(externalIdType);
		assertThat(result.getExternalId()).isEqualTo(externalId);
		assertThat(result.getRole()).isEqualTo(role);
	}

	@Test
	void noDirtOnCreatedBean() {
		assertThat(NoteParticipantEmbeddable.create()).hasAllNullFieldsOrProperties();
		assertThat(new NoteParticipantEmbeddable()).hasAllNullFieldsOrProperties();
	}
}
