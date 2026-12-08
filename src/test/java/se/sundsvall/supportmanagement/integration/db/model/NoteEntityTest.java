package se.sundsvall.supportmanagement.integration.db.model;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEqualsExcluding;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCodeExcluding;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToStringExcluding;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static com.google.code.beanmatchers.BeanMatchers.registerValueGenerator;
import static java.time.OffsetDateTime.now;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.allOf;

class NoteEntityTest {

	private static final String ERRAND_ENTITY = "errandEntity";
	private static final String ATTACHMENTS = "attachments";

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> now().plusDays(new Random().nextInt()), OffsetDateTime.class);
	}

	@Test
	void hasValidBean() {
		MatcherAssert.assertThat(NoteEntity.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCodeExcluding(ERRAND_ENTITY, ATTACHMENTS),
			hasValidBeanEqualsExcluding(ERRAND_ENTITY, ATTACHMENTS),
			hasValidBeanToStringExcluding(ERRAND_ENTITY, ATTACHMENTS)));
	}

	@Test
	void hasValidBuilderMethods() {

		// Arrange
		final var id = "id";
		final var errandEntity = ErrandEntity.create().withId("errandId");
		final var municipalityId = "2281";
		final var namespace = "namespace";
		final var role = "FIRST_LINE_SUPPORT";
		final var subject = "subject";
		final var body = "body";
		final var category = "PHONE_CALL";
		final var participants = List.of(NoteParticipantEmbeddable.create().withName("name"));
		final var attachments = List.of(AttachmentEntity.create().withId("attachmentId"));
		final var createdBy = "createdBy";
		final var modifiedBy = "modifiedBy";
		final var created = now();
		final var modified = now().plusDays(1);
		final var version = 2L;

		// Act
		final var result = NoteEntity.create()
			.withId(id)
			.withErrandEntity(errandEntity)
			.withMunicipalityId(municipalityId)
			.withNamespace(namespace)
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
		assertThat(result.getErrandEntity()).isSameAs(errandEntity);
		assertThat(result.getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(result.getNamespace()).isEqualTo(namespace);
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
	void onCreateSetsCreatedToTheMillisecond() {
		final var entity = NoteEntity.create();
		entity.onCreate();

		assertThat(entity.getCreated()).isCloseTo(now(), within(1, SECONDS));
		assertThat(entity.getCreated().getNano() % 1_000_000).isZero();
		assertThat(entity).hasAllNullFieldsOrPropertiesExcept("created");
	}

	@Test
	void onUpdateSetsModifiedToTheMillisecond() {
		final var entity = NoteEntity.create();
		entity.onUpdate();

		assertThat(entity.getModified()).isCloseTo(now(), within(1, SECONDS));
		assertThat(entity.getModified().getNano() % 1_000_000).isZero();
		assertThat(entity).hasAllNullFieldsOrPropertiesExcept("modified");
	}

	@Test
	void toStringNamesTheErrandByItsId() {
		assertThat(NoteEntity.create().withErrandEntity(ErrandEntity.create().withId("errandId")))
			.hasToString(NoteEntity.create().toString().replace("errandEntity=null", "errandEntity=errandId"));
	}

	@Test
	void equalityLeavesTheAttachmentsOut() {
		final var withAttachments = NoteEntity.create().withId("id").withAttachments(List.of(AttachmentEntity.create().withId("attachmentId")));
		final var withoutAttachments = NoteEntity.create().withId("id");

		assertThat(withAttachments).isEqualTo(withoutAttachments).hasSameHashCodeAs(withoutAttachments);
	}

	@Test
	void noDirtOnCreatedBean() {
		assertThat(NoteEntity.create()).hasAllNullFieldsOrProperties();
		assertThat(new NoteEntity()).hasAllNullFieldsOrProperties();
	}
}
