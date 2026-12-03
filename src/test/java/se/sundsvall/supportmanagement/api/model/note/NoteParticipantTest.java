package se.sundsvall.supportmanagement.api.model.note;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;

class NoteParticipantTest {

	@Test
	void bean() {
		MatcherAssert.assertThat(NoteParticipant.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void builder() {

		// Arrange
		final var name = "Kim Andersson";
		final var organizationName = "Miljökontoret";
		final var externalIdType = "EMPLOYEE_ID";
		final var externalId = "kim01and";
		final var role = "Inspector";

		// Act
		final var result = NoteParticipant.create()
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
		assertThat(NoteParticipant.create()).hasAllNullFieldsOrProperties();
		assertThat(new NoteParticipant()).hasAllNullFieldsOrProperties();
	}
}
