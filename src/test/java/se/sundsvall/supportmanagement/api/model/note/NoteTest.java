package se.sundsvall.supportmanagement.api.model.note;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static com.google.code.beanmatchers.BeanMatchers.registerValueGenerator;
import static java.time.OffsetDateTime.now;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;

class NoteTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> now().plusDays(new Random().nextInt()), OffsetDateTime.class);
	}

	@Test
	void bean() {
		MatcherAssert.assertThat(Note.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void builder() {

		// Arrange
		final var id = "id";
		final var role = "FIRST_LINE_SUPPORT";
		final var subject = "subject";
		final var body = "body";
		final var category = "PHONE_CALL";
		final var participants = List.of(NoteParticipant.create().withName("name"));
		final var attachments = List.of(ErrandAttachment.create().withId("attachmentId").withFileName("yttrande.txt"));
		final var createdBy = "createdBy";
		final var modifiedBy = "modifiedBy";
		final var created = now();
		final var modified = now().plusDays(1);
		final var version = 1L;

		// Act
		final var result = Note.create()
			.withId(id)
			.withRole(role)
			.withSubject(subject)
			.withBody(body)
			.withCategory(category)
			.withParticipants(participants)
			.withAttachments(attachments)
			.withCreatedBy(createdBy)
			.withModifiedBy(modifiedBy)
			.withCreated(created)
			.withModified(modified)
			.withVersion(version);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getRole()).isEqualTo(role);
		assertThat(result.getSubject()).isEqualTo(subject);
		assertThat(result.getBody()).isEqualTo(body);
		assertThat(result.getCategory()).isEqualTo(category);
		assertThat(result.getParticipants()).isEqualTo(participants);
		assertThat(result.getAttachments()).isEqualTo(attachments);
		assertThat(result.getCreatedBy()).isEqualTo(createdBy);
		assertThat(result.getModifiedBy()).isEqualTo(modifiedBy);
		assertThat(result.getCreated()).isEqualTo(created);
		assertThat(result.getModified()).isEqualTo(modified);
		assertThat(result.getVersion()).isEqualTo(version);
	}

	@Test
	void noDirtOnCreatedBean() {
		assertThat(Note.create()).hasAllNullFieldsOrProperties();
		assertThat(new Note()).hasAllNullFieldsOrProperties();
	}
}
