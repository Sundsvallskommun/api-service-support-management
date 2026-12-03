package se.sundsvall.supportmanagement.integration.db;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.supportmanagement.Application;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the note tables on the schema Flyway migrates under the dbtest profile.
 */
@SpringBootTest(classes = Application.class)
@ActiveProfiles({
	"junit", "dbtest"
})
@Transactional
class NoteDataModelTest {

	@Autowired
	private ErrandsRepository errandsRepository;

	@Autowired
	private NoteRepository noteRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	@DisplayName("Verification that the text of a note is stored whole when it is longer than a text column holds")
	void aBodyLongerThanATextColumnHoldsIsStoredWhole() {
		final var body = "x".repeat(100_000);
		final var errand = errandsRepository.saveAndFlush(ErrandEntity.create()
			.withMunicipalityId("2281")
			.withNamespace("NOTE-DATA-MODEL")
			.withErrandNumber("NDM-" + UUID.randomUUID())
			.withTitle("TITLE")
			.withStatus("STATUS")
			.withPriority("MEDIUM")
			.withReporterUserId("joe01doe"));

		final var noteId = noteRepository.saveAndFlush(NoteEntity.create()
			.withErrandEntity(errand)
			.withNamespace("NOTE-DATA-MODEL")
			.withMunicipalityId("2281")
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody(body)
			.withCreatedBy("joe01doe")).getId();
		entityManager.clear();

		assertThat(noteRepository.findById(noteId).orElseThrow().getBody()).isEqualTo(body);
	}
}
