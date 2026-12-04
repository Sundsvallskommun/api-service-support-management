package se.sundsvall.supportmanagement.api.model.note;

import java.util.List;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;
import se.sundsvall.supportmanagement.api.model.MetaData;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;

class FindNotesResponseTest {

	@Test
	void bean() {
		MatcherAssert.assertThat(FindNotesResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void builder() {

		// Arrange
		final var metaData = MetaData.create().withPage(1);
		final var notes = List.of(Note.create().withId("id"));

		// Act
		final var result = FindNotesResponse.create()
			.withMetaData(metaData)
			.withNotes(notes);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getMetaData()).isEqualTo(metaData);
		assertThat(result.getNotes()).isEqualTo(notes);
	}

	@Test
	void noDirtOnCreatedBean() {
		assertThat(FindNotesResponse.create()).hasAllNullFieldsOrProperties();
		assertThat(new FindNotesResponse()).hasAllNullFieldsOrProperties();
	}
}
