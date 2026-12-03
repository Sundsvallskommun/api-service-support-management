package se.sundsvall.supportmanagement.api.model.note;

import java.util.UUID;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;

class FindNotesRequestTest {

	@Test
	void bean() {
		MatcherAssert.assertThat(FindNotesRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void builder() {

		// Arrange
		final var page = 2;
		final var limit = 10;
		final var role = "FIRST_LINE_SUPPORT";
		final var partyId = UUID.randomUUID().toString();
		final var category = "PHONE_CALL";

		// Act
		final var result = FindNotesRequest.create()
			.withPage(page)
			.withLimit(limit)
			.withRole(role)
			.withPartyId(partyId)
			.withCategory(category);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPage()).isEqualTo(page);
		assertThat(result.getLimit()).isEqualTo(limit);
		assertThat(result.getRole()).isEqualTo(role);
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getCategory()).isEqualTo(category);
	}

	@Test
	void defaults() {
		assertThat(FindNotesRequest.create()).hasAllNullFieldsOrPropertiesExcept("page", "limit");
		assertThat(FindNotesRequest.create().getPage()).isOne();
		assertThat(FindNotesRequest.create().getLimit()).isEqualTo(100);
	}
}
