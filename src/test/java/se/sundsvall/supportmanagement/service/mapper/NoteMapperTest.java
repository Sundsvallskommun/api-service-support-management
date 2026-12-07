package se.sundsvall.supportmanagement.service.mapper;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import se.sundsvall.supportmanagement.api.model.MetaData;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.note.NoteParticipant;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentDataEntity;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteParticipantEmbeddable;

import static java.time.OffsetDateTime.now;
import static java.util.Collections.emptyList;
import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toFindNotesResponse;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toNote;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.toNoteEntity;
import static se.sundsvall.supportmanagement.service.mapper.NoteMapper.updateNoteEntity;

class NoteMapperTest {

	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";

	private static NoteParticipant participant(final String name) {
		return NoteParticipant.create()
			.withName(name)
			.withOrganizationName("Miljökontoret")
			.withExternalIdType("EMPLOYEE_ID")
			.withExternalId(name + "-id")
			.withRole("Inspector");
	}

	private static NoteParticipantEmbeddable participantEmbeddable(final String name) {
		return NoteParticipantEmbeddable.create()
			.withName(name)
			.withOrganizationName("Miljökontoret")
			.withExternalIdType("EMPLOYEE_ID")
			.withExternalId(name + "-id")
			.withRole("Inspector");
	}

	private static AttachmentEntity attachmentEntity() {
		return AttachmentEntity.create()
			.withId("attachmentId")
			.withFileName("yttrande.txt")
			.withMimeType("text/plain")
			.withFileSize(3)
			.withSequenceNumber(1)
			.withAttachmentData(new AttachmentDataEntity());
	}

	private static NoteEntity storedNote() {
		return NoteEntity.create()
			.withId("noteId")
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCategory("PHONE_CALL")
			.withParticipants(new ArrayList<>(List.of(participantEmbeddable("Kim"), participantEmbeddable("Lo"))))
			.withAttachments(new ArrayList<>(List.of(attachmentEntity())));
	}

	/**
	 * The note is built from what the caller may set, and the fields that are the service's to set are not read from the
	 * request.
	 */
	@Test
	void testToNoteEntity() {

		// Arrange
		final var errandEntity = ErrandEntity.create().withId("errandId");
		final var note = Note.create()
			.withId("ignoredId")
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCategory("PHONE_CALL")
			.withParticipants(List.of(participant("Kim"), participant("Lo")))
			.withAttachments(List.of(ErrandAttachment.create().withId("ignoredAttachmentId")))
			.withCreatedBy("ignoredCreatedBy")
			.withModifiedBy("ignoredModifiedBy")
			.withCreated(now())
			.withModified(now())
			.withVersion(7L);

		// Act
		final var result = toNoteEntity(note, errandEntity, NAMESPACE, MUNICIPALITY_ID);

		// Assert
		assertThat(result.getErrandEntity()).isSameAs(errandEntity);
		assertThat(result.getNamespace()).isEqualTo(NAMESPACE);
		assertThat(result.getMunicipalityId()).isEqualTo(MUNICIPALITY_ID);
		assertThat(result.getRole()).isEqualTo("FIRST_LINE_SUPPORT");
		assertThat(result.getSubject()).isEqualTo("subject");
		assertThat(result.getBody()).isEqualTo("body");
		assertThat(result.getCategory()).isEqualTo("PHONE_CALL");
		assertThat(result.getParticipants()).containsExactly(participantEmbeddable("Kim"), participantEmbeddable("Lo"));
		assertThat(result.getAttachments()).isEmpty();
		assertThat(result).extracting(NoteEntity::getId, NoteEntity::getCreatedBy, NoteEntity::getModifiedBy, NoteEntity::getCreated, NoteEntity::getModified, NoteEntity::getVersion)
			.containsOnlyNulls();
	}

	/**
	 * A note created without participants holds an empty list that can be added to.
	 */
	@Test
	void testToNoteEntityWithoutParticipants() {

		// Act
		final var result = toNoteEntity(Note.create().withRole("role").withSubject("subject").withBody("body"), ErrandEntity.create(), NAMESPACE, MUNICIPALITY_ID);

		// Assert
		assertThat(result.getParticipants()).isEmpty();
		result.getParticipants().add(participantEmbeddable("Kim"));
		assertThat(result.getParticipants()).hasSize(1);
	}

	@Test
	void testUpdateNoteEntityReplacesTheFieldsThatAreSent() {

		// Arrange
		final var entity = storedNote();
		final var patch = Note.create()
			.withRole("CASEWORKER")
			.withSubject("new subject")
			.withBody("new body")
			.withCategory("GENERAL")
			.withParticipants(List.of(participant("Sam")));

		// Act
		final var result = updateNoteEntity(entity, patch);

		// Assert
		assertThat(result).isSameAs(entity);
		assertThat(result.getRole()).isEqualTo("CASEWORKER");
		assertThat(result.getSubject()).isEqualTo("new subject");
		assertThat(result.getBody()).isEqualTo("new body");
		assertThat(result.getCategory()).isEqualTo("GENERAL");
		assertThat(result.getParticipants()).containsExactly(participantEmbeddable("Sam"));
	}

	@Test
	void testUpdateNoteEntityLeavesTheFieldsThatAreNull() {

		// Arrange
		final var entity = storedNote();
		final var participants = entity.getParticipants();

		// Act
		final var result = updateNoteEntity(entity, Note.create());

		// Assert
		assertThat(result).usingRecursiveComparison().isEqualTo(storedNote());
		assertThat(result.getParticipants()).isSameAs(participants);
	}

	@Test
	void testUpdateNoteEntityWithAnEmptyCategoryRemovesTheCategory() {

		// Arrange
		final var entity = storedNote();

		// Act
		updateNoteEntity(entity, Note.create().withCategory(""));

		// Assert
		assertThat(entity.getCategory()).isNull();
		assertThat(entity).usingRecursiveComparison().ignoringFields("category").isEqualTo(storedNote());
	}

	/**
	 * The same participants in the same order leave the stored list in place.
	 */
	@Test
	void testUpdateNoteEntityWithTheSameParticipants() {

		// Arrange
		final var entity = storedNote();
		final var participants = entity.getParticipants();

		// Act
		updateNoteEntity(entity, Note.create().withParticipants(List.of(participant("Kim"), participant("Lo"))));

		// Assert
		assertThat(entity.getParticipants()).isSameAs(participants);
	}

	/**
	 * The same participants in another order replace the stored ones.
	 */
	@Test
	void testUpdateNoteEntityWithTheParticipantsInAnotherOrder() {

		// Arrange
		final var entity = storedNote();

		// Act
		updateNoteEntity(entity, Note.create().withParticipants(List.of(participant("Lo"), participant("Kim"))));

		// Assert
		assertThat(entity.getParticipants()).containsExactly(participantEmbeddable("Lo"), participantEmbeddable("Kim"));
	}

	@Test
	void testUpdateNoteEntityWithAnEmptyListRemovesTheParticipants() {

		// Arrange
		final var entity = storedNote();

		// Act
		updateNoteEntity(entity, Note.create().withParticipants(emptyList()));

		// Assert
		assertThat(entity.getParticipants()).isEmpty();
	}

	@Test
	void testToNote() {

		// Arrange
		final var created = now().minusDays(1);
		final var modified = now();
		final var entity = storedNote()
			.withErrandEntity(ErrandEntity.create().withId("errandId"))
			.withNamespace(NAMESPACE)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withCreatedBy("joe01doe")
			.withModifiedBy("jane02doe")
			.withCreated(created)
			.withModified(modified)
			.withVersion(3L);

		// Act
		final var result = toNote(entity);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo("noteId");
		assertThat(result.getRole()).isEqualTo("FIRST_LINE_SUPPORT");
		assertThat(result.getSubject()).isEqualTo("subject");
		assertThat(result.getBody()).isEqualTo("body");
		assertThat(result.getCategory()).isEqualTo("PHONE_CALL");
		assertThat(result.getParticipants()).containsExactly(participant("Kim"), participant("Lo"));
		assertThat(result.getAttachments()).containsExactly(ErrandAttachment.create()
			.withId("attachmentId")
			.withFileName("yttrande.txt")
			.withMimeType("text/plain")
			.withFileSize(3)
			.withSequenceNumber(1));
		assertThat(result.getCreatedBy()).isEqualTo("joe01doe");
		assertThat(result.getModifiedBy()).isEqualTo("jane02doe");
		assertThat(result.getCreated()).isEqualTo(created);
		assertThat(result.getModified()).isEqualTo(modified);
		assertThat(result.getVersion()).isEqualTo(3L);
	}

	@Test
	void testToNoteWithoutParticipants() {
		assertThat(toNote(NoteEntity.create().withId("noteId")).getParticipants()).isEmpty();
	}

	@Test
	void testToFindNotesResponse() {

		// Arrange
		final var page = new PageImpl<>(List.of(storedNote()), PageRequest.of(1, 1), 3);

		// Act
		final var result = toFindNotesResponse(page);

		// Assert
		assertThat(result.getMetaData()).isEqualTo(MetaData.create()
			.withPage(2)
			.withLimit(1)
			.withCount(1)
			.withTotalRecords(3)
			.withTotalPages(3));
		assertThat(result.getNotes()).containsExactly(toNote(storedNote()));
	}

	@Test
	void testToFindNotesResponseForAPagePastTheLast() {

		// Arrange
		final var page = new PageImpl<NoteEntity>(emptyList(), PageRequest.of(4, 10), 3);

		// Act
		final var result = toFindNotesResponse(page);

		// Assert
		assertThat(result.getMetaData()).isEqualTo(MetaData.create()
			.withPage(5)
			.withLimit(10)
			.withCount(0)
			.withTotalRecords(3)
			.withTotalPages(1));
		assertThat(result.getNotes()).isEmpty();
	}
}
