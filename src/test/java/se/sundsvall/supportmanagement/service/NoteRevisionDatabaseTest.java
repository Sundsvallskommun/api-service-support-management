package se.sundsvall.supportmanagement.service;

import java.sql.Timestamp;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.Application;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.integration.db.RevisionRepository;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;

import static java.time.OffsetDateTime.now;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;
import static se.sundsvall.dept44.support.Identifier.Type.AD_ACCOUNT;

/**
 * Verifies the revisions of the notes stored in SupportManagement on the schema Flyway migrates, where two
 * transactions can be made to meet: the version a revision gets while another change of the note is under way, and the
 * revisions removed with a note or with its errand.
 */
@SpringBootTest(classes = Application.class)
@ActiveProfiles({
	"junit", "dbtest"
})
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
@SqlMergeMode(MERGE)
class NoteRevisionDatabaseTest {

	private static final String NAMESPACE = "NAMESPACE-ARTEFACT";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = "a0000000-0000-0000-0000-000000000001";
	private static final String OTHER_ERRAND_ID = "a0000000-0000-0000-0000-000000000002";
	private static final String NOTE_1 = "a7000000-0000-0000-0000-000000000001";
	private static final String NOTE_2 = "a7000000-0000-0000-0000-000000000002";
	private static final String NOTE_OF_OTHER_ERRAND = "a7000000-0000-0000-0000-000000000006";

	private static final String OTHER_ERRAND = """
		INSERT INTO errand(municipality_id, id, namespace, priority, status, title, type, created, errand_number, business_related, touched)
		VALUES ('2281', 'a0000000-0000-0000-0000-000000000002', 'NAMESPACE-ARTEFACT', 'LOW', 'STATUS-1', 'Ett annat ärende', 'TYPE-1',
		        '2024-01-10 12:00:00.000', 'AR-24010002', false, '2024-01-10 12:00:00.000');
		""";
	private static final String NOTE_ON_OTHER_ERRAND = """
		INSERT INTO note(id, errand_id, municipality_id, namespace, role, subject, body, created, created_by, version)
		VALUES ('a7000000-0000-0000-0000-000000000006', 'a0000000-0000-0000-0000-000000000002', '2281', 'NAMESPACE-ARTEFACT', 'FIRST_LINE_SUPPORT',
		        'Samtal', 'Ett samtal om det andra ärendet.', '2026-01-01 10:00:00.000', 'joe01doe', 0);
		""";
	private static final String REVISION_OF_OTHER_ERRAND = """
		INSERT INTO revision(id, created, entity_id, entity_type, serialized_snapshot, version, namespace, municipality_id)
		VALUES ('b0000000-0000-0000-0000-000000000001', '2024-01-10 12:00:00.000', 'a0000000-0000-0000-0000-000000000002', 'ErrandEntity', '{}', 0,
		        'NAMESPACE-ARTEFACT', '2281');
		""";

	/** Counts the statements of other connections that lock a row, as one waiting for the lock on the errand does. */
	private static final String WAITING_FOR_THE_LOCK = "select count(*) from information_schema.processlist where id <> connection_id() and info like '%for update%'";

	@Autowired
	private NoteService noteService;

	@Autowired
	private ErrandService errandService;

	@Autowired
	private RevisionRepository revisionRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@AfterEach
	void clearIdentifier() {
		Identifier.remove();
	}

	@Test
	@DisplayName("Verification that two changes of the same note made at the same time get a revision version each, since the second waits for the lock the first holds on the errand")
	void twoConcurrentChangesOfANoteGetAVersionEach() throws Exception {
		final var firstHasChangedTheNote = new CountDownLatch(1);
		final var firstMayCommit = new CountDownLatch(1);

		try (final var executor = Executors.newFixedThreadPool(2)) {
			final var first = executor.submit(() -> asCaller(() -> new TransactionTemplate(transactionManager).executeWithoutResult(_ -> {
				noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("first"));
				firstHasChangedTheNote.countDown();
				awaitQuietly(firstMayCommit);
			})));
			assertThat(firstHasChangedTheNote.await(60, SECONDS)).as("the first change is made, and its transaction left open").isTrue();

			final var second = executor.submit(() -> asCaller(() -> noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("second"))));
			try {
				await().atMost(60, SECONDS).until(() -> jdbcTemplate.queryForObject(WAITING_FOR_THE_LOCK, Integer.class) > 0);
			} finally {
				firstMayCommit.countDown();
			}

			first.get(60, SECONDS);
			second.get(60, SECONDS);
		}

		assertThat(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(NAMESPACE, MUNICIPALITY_ID, NOTE_1))
			.satisfiesExactly(
				revision -> assertThat(revision).extracting(RevisionEntity::getVersion, r -> r.getSerializedSnapshot().contains("\"body\":\"first\"")).containsExactly(0, true),
				revision -> assertThat(revision).extracting(RevisionEntity::getVersion, r -> r.getSerializedSnapshot().contains("\"body\":\"second\"")).containsExactly(1, true));
	}

	@Test
	@DisplayName("Verification that a purge of an errand waits for a change of one of its notes under way, and removes the revision the change writes")
	void aPurgeWaitsForAChangeOfANoteUnderWay() throws Exception {
		final var changeIsMade = new CountDownLatch(1);
		final var changeMayCommit = new CountDownLatch(1);

		try (final var executor = Executors.newFixedThreadPool(2)) {
			final var change = executor.submit(() -> asCaller(() -> new TransactionTemplate(transactionManager).executeWithoutResult(_ -> {
				noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("changed"));
				changeIsMade.countDown();
				awaitQuietly(changeMayCommit);
			})));
			assertThat(changeIsMade.await(60, SECONDS)).as("the change is made, and its transaction left open").isTrue();

			final var purge = executor.submit(() -> errandService.purgeErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID));
			try {
				await().atMost(60, SECONDS).until(() -> jdbcTemplate.queryForObject(WAITING_FOR_THE_LOCK, Integer.class) > 0);
			} finally {
				changeMayCommit.countDown();
			}

			change.get(60, SECONDS);
			assertThat(purge.get(60, SECONDS)).isTrue();
		}

		assertThat(countRevisionsOf(NOTE_1)).isZero();
	}

	@Test
	@DisplayName("Verification that deleting a note removes its revisions, and leaves those of the other notes of the errand")
	void deletingANoteRemovesItsRevisions() {
		asCaller(() -> {
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("changed"));
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("changed again"));
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_2, null, Note.create().withBody("changed"));
		});
		assertThat(countRevisionsOf(NOTE_1)).isEqualTo(2);

		asCaller(() -> noteService.deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null));

		assertThat(countRevisionsOf(NOTE_1)).isZero();
		assertThat(countRevisionsOf(NOTE_2)).isOne();
	}

	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND, REVISION_OF_OTHER_ERRAND
	})
	@DisplayName("Verification that deleting an errand removes the revisions of its notes, and leaves the revisions of the notes and the errands of others")
	void deletingAnErrandRemovesTheRevisionsOfItsNotes() {
		assertThatRemovingTheErrandRemovesTheRevisionsOfItsNotesOnly(() -> asCaller(() -> errandService.deleteErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null)));
	}

	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND, REVISION_OF_OTHER_ERRAND
	})
	@DisplayName("Verification that removing a soft deleted errand removes the revisions of its notes, and leaves the revisions of the notes and the errands of others")
	void removingASoftDeletedErrandRemovesTheRevisionsOfItsNotes() {
		assertThatRemovingTheErrandRemovesTheRevisionsOfItsNotesOnly(() -> {
			jdbcTemplate.update("update errand set deleted = ?, deleted_by = 'joe01doe' where id = ?", Timestamp.from(now().minusDays(2).toInstant()), ERRAND_ID);
			assertThat(errandService.deleteSoftDeletedErrand(ERRAND_ID, now().minusDays(1))).isTrue();
		});
	}

	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND, REVISION_OF_OTHER_ERRAND
	})
	@DisplayName("Verification that purging an errand removes the revisions of its notes, and leaves the revisions of the notes and the errands of others")
	void purgingAnErrandRemovesTheRevisionsOfItsNotes() {
		assertThatRemovingTheErrandRemovesTheRevisionsOfItsNotesOnly(() -> assertThat(errandService.purgeErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID)).isTrue());
	}

	private void assertThatRemovingTheErrandRemovesTheRevisionsOfItsNotesOnly(final Runnable removal) {
		asCaller(() -> {
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("changed"));
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_1, null, Note.create().withBody("changed again"));
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_2, null, Note.create().withBody("changed"));
			noteService.updateNote(NAMESPACE, MUNICIPALITY_ID, OTHER_ERRAND_ID, NOTE_OF_OTHER_ERRAND, null, Note.create().withBody("changed"));
		});
		final var before = countRevisions();
		assertThat(countRevisionsOf(NOTE_1) + countRevisionsOf(NOTE_2)).isEqualTo(3);

		removal.run();

		assertThat(countRevisionsOf(NOTE_1) + countRevisionsOf(NOTE_2)).isZero();
		assertThat(countRevisionsOf(NOTE_OF_OTHER_ERRAND)).isOne();
		assertThat(countRevisionsOf(OTHER_ERRAND_ID)).isOne();
		assertThat(countRevisions()).isEqualTo(before - 3);
	}

	private int countRevisionsOf(final String entityId) {
		return jdbcTemplate.queryForObject("select count(*) from revision where entity_id = ?", Integer.class, entityId);
	}

	private int countRevisions() {
		return jdbcTemplate.queryForObject("select count(*) from revision", Integer.class);
	}

	private static void asCaller(final Runnable work) {
		Identifier.set(Identifier.create().withType(AD_ACCOUNT).withValue("joe01doe"));
		try {
			work.run();
		} finally {
			Identifier.remove();
		}
	}

	private static void awaitQuietly(final CountDownLatch latch) {
		try {
			latch.await(60, SECONDS);
		} catch (final InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
