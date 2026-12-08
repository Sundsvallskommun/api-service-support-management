package se.sundsvall.supportmanagement.integration.db;

import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.IdProjection;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteParticipantEmbeddable;

import static java.time.OffsetDateTime.now;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;
import static se.sundsvall.supportmanagement.integration.db.NoteRepository.NEWEST_FIRST;
import static se.sundsvall.supportmanagement.integration.db.specification.NoteSpecification.ofErrand;

/**
 * Tests the lookup of a note through its errand, the search among the notes of an errand, and the storage of the
 * participants of a note.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@ActiveProfiles("junit")
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-junit.sql",
	"/db/scripts/testdata-junit-note.sql"
})
class NoteRepositoryTest {

	private static final String NAMESPACE = "NAMESPACE.1";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = "ERRAND_ID-1";

	@Autowired
	private NoteRepository noteRepository;

	@Autowired
	private EntityManager entityManager;

	private List<String> find(final String role, final String category) {
		return noteRepository.findAll(ofErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, role, category), PageRequest.of(0, 100, NEWEST_FIRST)).stream()
			.map(NoteEntity::getId)
			.toList();
	}

	private long countParticipants(final String noteId) {
		return ((Number) entityManager.createNativeQuery("select count(*) from note_participant where note_id = :noteId")
			.setParameter("noteId", noteId)
			.getSingleResult()).longValue();
	}

	@Test
	@DisplayName("Verification that a note is found through its own errand, namespace and municipality, and through no other")
	void findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId() {
		assertThat(noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "note-1")).isPresent();

		assertThat(noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, "ERRAND_ID-2", "note-1")).isEmpty();
		assertThat(noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId("NAMESPACE.3", MUNICIPALITY_ID, ERRAND_ID, "note-1")).isEmpty();
		assertThat(noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, "2305", ERRAND_ID, "note-1")).isEmpty();
		assertThat(noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "note-other-errand")).isEmpty();
	}

	@Test
	@DisplayName("Verification that a note is said to exist through its own errand, namespace and municipality, and through no other")
	void existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId() {
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "note-1")).isTrue();

		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, "ERRAND_ID-2", "note-1")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId("NAMESPACE.3", MUNICIPALITY_ID, ERRAND_ID, "note-1")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, "2305", ERRAND_ID, "note-1")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "note-other-errand")).isFalse();
	}

	@Test
	@DisplayName("Verification that an attachment is said to be linked through a note of its own errand, namespace and municipality, and through no other")
	void existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId() {
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "ATTACHMENT_ID-1")).isTrue();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, "ERRAND_ID-2", "ATTACHMENT_ID-2")).isTrue();

		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, "ERRAND_ID-2", "ATTACHMENT_ID-3")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "ATTACHMENT_ID-2")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId("NAMESPACE.3", MUNICIPALITY_ID, ERRAND_ID, "ATTACHMENT_ID-1")).isFalse();
		assertThat(noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(NAMESPACE, "2305", ERRAND_ID, "ATTACHMENT_ID-1")).isFalse();
	}

	@Test
	@DisplayName("Verification that the ids of the notes of an errand are those of its own notes alone")
	void findIdsByNamespaceAndMunicipalityIdAndErrandEntityId() {
		assertThat(noteRepository.findIdsByNamespaceAndMunicipalityIdAndErrandEntityId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID))
			.extracting(IdProjection::getId)
			.containsExactlyInAnyOrder("note-1", "note-2", "note-3a", "note-3b");

		assertThat(noteRepository.findIdsByNamespaceAndMunicipalityIdAndErrandEntityId("NAMESPACE.3", MUNICIPALITY_ID, ERRAND_ID)).isEmpty();
		assertThat(noteRepository.findIdsByNamespaceAndMunicipalityIdAndErrandEntityId(NAMESPACE, "2305", ERRAND_ID)).isEmpty();
	}

	@Test
	@DisplayName("Verification that the notes of the errand come newest first, with notes created at the same moment in the order of their ids")
	void findAllNewestFirst() {
		assertThat(find(null, null)).containsExactly("note-3a", "note-3b", "note-2", "note-1");
	}

	@Test
	@DisplayName("Verification that the notes of the errand are found in the namespace and municipality of the errand only")
	void findAllInOtherNamespaceOrMunicipality() {
		assertThat(noteRepository.findAll(ofErrand("NAMESPACE.3", MUNICIPALITY_ID, ERRAND_ID, null, null))).isEmpty();
		assertThat(noteRepository.findAll(ofErrand(NAMESPACE, "2305", ERRAND_ID, null, null))).isEmpty();
	}

	@Test
	@DisplayName("Verification that each value sent narrows the notes to those carrying it")
	void findAllWithFilters() {
		assertThat(find("FIRST_LINE_SUPPORT", null)).containsExactly("note-3a", "note-3b", "note-1");
		assertThat(find(null, "PHONE_CALL")).containsExactly("note-3a", "note-2", "note-1");
		assertThat(find("FIRST_LINE_SUPPORT", "PHONE_CALL")).containsExactly("note-3a", "note-1");
	}

	@Test
	@DisplayName("Verification that the participants of a note are read in their order")
	void participantsAreReadInOrder() {
		final var note = noteRepository.findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, "note-1").orElseThrow();

		assertThat(note.getParticipants()).containsExactly(
			NoteParticipantEmbeddable.create().withName("First").withOrganizationName("Miljökontoret").withExternalIdType("EMPLOYEE_ID").withExternalId("fir01st").withRole("Inspector"),
			NoteParticipantEmbeddable.create().withName("Second"),
			NoteParticipantEmbeddable.create().withName("Third"));
	}

	@Test
	@DisplayName("Verification that a new note is stored with its participants in the order given, version 0 and the time it was created")
	void saveNote() {
		final var saved = noteRepository.saveAndFlush(NoteEntity.create()
			.withErrandEntity(entityManager.getReference(ErrandEntity.class, ERRAND_ID))
			.withNamespace(NAMESPACE)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCreatedBy("joe01doe")
			.withParticipants(new ArrayList<>(List.of(NoteParticipantEmbeddable.create().withName("B"), NoteParticipantEmbeddable.create().withName("A")))));
		entityManager.clear();

		final var read = noteRepository.findById(saved.getId()).orElseThrow();
		assertThat(read.getVersion()).isZero();
		assertThat(read.getCreated()).isCloseTo(now(), within(5, SECONDS));
		assertThat(read.getModified()).isNull();
		assertThat(read.getParticipants()).extracting(NoteParticipantEmbeddable::getName).containsExactly("B", "A");
	}

	@Test
	@DisplayName("Verification that the participants of a note are removed with it, and the participants of other notes are left")
	void deleteNoteRemovesItsParticipants() {
		noteRepository.delete(noteRepository.findById("note-1").orElseThrow());
		noteRepository.flush();

		assertThat(countParticipants("note-1")).isZero();
		assertThat(countParticipants("note-other-errand")).isOne();
	}
}
