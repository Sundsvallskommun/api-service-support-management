package se.sundsvall.supportmanagement.apptest;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import se.sundsvall.dept44.scheduling.health.Dept44CompositeHealthContributor;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.JobRepository;
import se.sundsvall.supportmanagement.integration.db.ProcessEventOutboxRepository;
import se.sundsvall.supportmanagement.integration.db.RevisionRepository;
import se.sundsvall.supportmanagement.integration.db.model.JobEntity;
import se.sundsvall.supportmanagement.model.enums.JobStatus;
import se.sundsvall.supportmanagement.model.enums.JobType;
import se.sundsvall.supportmanagement.service.scheduler.errandpurge.ErrandPurgeScheduler;
import se.sundsvall.supportmanagement.service.scheduler.job.JobScheduler;

import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.DAYS;
import static java.util.Optional.ofNullable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.COMPLETED;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.FAILED;

/**
 * Errand purge IT tests.
 * <p>
 * The purge is carried out by the nightly scheduled job, which is called here directly. It purges every namespace whose
 * configuration sets how long its errands are kept, each as a job of its own carried out on the thread of the run, so
 * every job has ended by the time the call returns.
 * <p>
 * The errands walked are the ones in PURGE-NAMESPACE, which exist for these tests alone. The retention the tests give
 * the
 * namespace puts its cutoff on 2023-01-01, at the time of day the test runs. Seven of the nine errands are older than
 * that and two are not: one touched in 2025 and one carrying no date at all. A run handles no more than five errands
 * per
 * namespace (errand.purge.max-errands-per-namespace in application-it.yml), so the first run reaches the first five in
 * id order and leaves the last two to the next. The errands of every other namespace in the shared test data - several
 * of
 * them older still - set no retention and are to be left where they are.
 */
@WireMockAppTestSuite(files = "classpath:/ErrandPurgeIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql",
	"/db/scripts/testdata-it-purge.sql"
})
@SqlMergeMode(MERGE)
class ErrandPurgeIT extends AbstractAppTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String NAMESPACE = "PURGE-NAMESPACE";
	private static final String JOB_NAME = "purge_errands";

	/**
	 * The retention the tests give the namespace: the number of days back to 2023-01-01, which puts the cutoff of a run on
	 * that day at the time of day the test runs.
	 */
	private static final long RETENTION_IN_DAYS = DAYS.between(LocalDate.of(2023, 1, 1), LocalDate.now(systemDefault()));

	// Id of the configuration testdata-it-purge.sql gives PURGE-NAMESPACE, which sets no retention
	private static final int PURGE_NAMESPACE_CONFIG_ID = 81;

	// Last touched before the cutoff, in the order a run reaches them. The first of them is the one carrying an
	// attachment, a stakeholder, a notification, revisions, a communication, a conversation, and an investigation and a
	// decision with parameters. The first five are reached by the first run, the last two by the next.
	private static final String FIRST_ERRAND_REACHED = "aaaa1111-0000-0000-0000-000000000001";
	private static final List<String> ERRANDS_REACHED_BY_THE_FIRST_RUN = List.of(
		FIRST_ERRAND_REACHED,
		"aaaa1111-0000-0000-0000-000000000002",
		"aaaa1111-0000-0000-0000-000000000003",
		"aaaa1111-0000-0000-0000-000000000005",
		"aaaa1111-0000-0000-0000-000000000006");
	private static final String ERRAND_DATED_BY_MODIFIED = "aaaa1111-0000-0000-0000-000000000007";
	private static final String ERRAND_DATED_BY_CREATED = "aaaa1111-0000-0000-0000-000000000008";
	private static final List<String> ERRANDS_LEFT_TO_THE_NEXT_RUN = List.of(
		ERRAND_DATED_BY_MODIFIED,
		ERRAND_DATED_BY_CREATED);

	// Not reached however often a run is made: one touched after the cutoff and carrying a note, and one carrying no date
	// at all and therefore nothing to show it is old enough
	private static final String ERRAND_TOUCHED_AFTER_THE_CUTOFF = "aaaa1111-0000-0000-0000-000000000004";
	private static final String ERRAND_WITH_NO_DATE = "aaaa1111-0000-0000-0000-000000000009";
	private static final List<String> ERRANDS_SPARED_BY_THE_CUTOFF = List.of(
		ERRAND_TOUCHED_AFTER_THE_CUTOFF,
		ERRAND_WITH_NO_DATE);

	// Older than the cutoff, but in namespaces that set no retention
	private static final List<String> ERRANDS_OUTSIDE_THE_NAMESPACE = List.of(
		"ec677eb3-604c-4935-bff7-f8f0b500c8f4",
		"cc236cf1-c00f-4479-8341-ecf5dd90b5b9",
		"1be673c0-6ba3-4fb0-af4a-43acf23389f6",
		"f4a7a771-bb75-487b-b7d8-2684a0c3512c",
		"e29906af-3083-4dcf-bb8a-d787ccf2dcc4");

	// The investigation and the decision of the first errand reached, and the one parameter each holds
	private static final String INVESTIGATION_ID = "aaaa9999-0000-0000-0000-000000000001";
	private static final String INVESTIGATION_PARAMETER_ID = "aaaa9999-0000-0000-0000-000000000002";
	private static final String DECISION_ID = "aaaa9999-0000-0000-0000-000000000003";
	private static final String DECISION_PARAMETER_ID = "aaaa9999-0000-0000-0000-000000000004";

	// The note of the first errand reached, and the one of the errand touched after the cutoff
	private static final String NOTE_OF_THE_PURGED_ERRAND = "aaaa7777-0000-0000-0000-000000000001";
	private static final String NOTE_OF_THE_SPARED_ERRAND = "aaaa7777-0000-0000-0000-000000000002";

	private static final String ABANDONED_PURGE_JOB_ID = "aaaaaaaa-0000-0000-0000-000000000003";

	// A run whose instance went away days ago: still reading as running, and still holding the namespace against every
	// run that comes after it. Kept on one line: an inlined statement carrying a line break is taken for two statements
	private static final String ABANDONED_PURGE_JOB = "INSERT INTO job(id, municipality_id, namespace, type, status, progress, total, processed, created, modified) VALUES ('aaaaaaaa-0000-0000-0000-000000000003', '2281', 'PURGE-NAMESPACE', 'ERRAND_PURGE', 'RUNNING', 10, 100, 10, NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 7 DAY)";

	@Autowired
	private ErrandsRepository errandsRepository;

	@Autowired
	private RevisionRepository revisionRepository;

	@Autowired
	private JobRepository jobRepository;

	@Autowired
	private ProcessEventOutboxRepository outboxRepository;

	@Autowired
	private ErrandPurgeScheduler errandPurgeScheduler;

	@Autowired
	private JobScheduler jobScheduler;

	@Autowired
	private Dept44CompositeHealthContributor healthContributor;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	@DisplayName("Verification that a run removes the errands past the retention of their namespace along with everything hanging off them, and leaves every errand it was not pointed at where it is")
	void test01_purgeRemovesErrandsPastTheirRetention() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);
		assertThat(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(NAMESPACE, MUNICIPALITY_ID, FIRST_ERRAND_REACHED)).hasSize(2);
		assertThat(artefactRowsOfThePurgedErrand()).allSatisfy((table, count) -> assertThat(count).as(table).isPositive());

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().satisfies(job -> {
			assertThat(job.getStatus()).isEqualTo(COMPLETED);
			assertThat(job.getTotal()).isEqualTo(5);
			assertThat(job.getProcessed()).isEqualTo(5);
			assertThat(job.getMessage()).isEqualTo("Removed 5 of 5 errands reached, 0 could not be removed");
		});

		assertThat(errandsRepository.findAllById(ERRANDS_REACHED_BY_THE_FIRST_RUN)).isEmpty();
		assertThat(errandsRepository.findAllById(ERRANDS_LEFT_TO_THE_NEXT_RUN)).hasSize(2);
		assertThat(errandsRepository.findAllById(ERRANDS_SPARED_BY_THE_CUTOFF)).hasSize(2);
		assertThat(errandsRepository.findAllById(ERRANDS_OUTSIDE_THE_NAMESPACE)).hasSize(5);

		// The note of an errand the run did not reach is left with it
		assertThat(notesAndParticipants(NOTE_OF_THE_SPARED_ERRAND)).isEqualTo(2);

		// Everything that hung off the errand goes with it, blobs included
		assertThat(rowsIn("attachment", FIRST_ERRAND_REACHED)).isZero();
		assertThat(rowsIn("stakeholder", FIRST_ERRAND_REACHED)).isZero();
		assertThat(rowsIn("notification", FIRST_ERRAND_REACHED)).isZero();
		assertThat(rowsIn("conversation", FIRST_ERRAND_REACHED)).isZero();
		assertThat(notesAndParticipants(NOTE_OF_THE_PURGED_ERRAND)).isZero();
		assertThat(communicationsFor("PU-23020001")).isZero();
		assertThat(blobsOfThePurgedErrand()).isZero();
		assertThat(artefactRowsOfThePurgedErrand()).allSatisfy((table, count) -> assertThat(count).as(table).isZero());

		// The revisions go with the errand as well, since each of them holds a full snapshot of what the run set out to remove
		assertThat(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(NAMESPACE, MUNICIPALITY_ID, FIRST_ERRAND_REACHED)).isEmpty();

		// What the errands reached into out in the neighbouring services is gone too: notes are asked for once per
		// errand, and the one conversation takes its relation and its counterpart in MessageExchange with it
		wiremock.verify(5, getRequestedFor(urlPathMatching("/api-notes/2281/notes")));
		wiremock.verify(1, deleteRequestedFor(urlPathMatching("/api-relation/2281/relations/PURGE-RELATION-[0-9]")));
		wiremock.verify(1, deleteRequestedFor(urlPathMatching("/api-messageexchange/2281/draken/conversations/[0-9a-f-]+")));
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that what a run leaves past the cap of a namespace is removed by the run after, so that a backlog is worked off over several nights")
	void test02_whatIsPastTheCapIsLeftToTheNextRun() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		errandPurgeScheduler.purgeErrands();
		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs())
			.extracting(JobEntity::getStatus, JobEntity::getMessage)
			.containsExactlyInAnyOrder(
				tuple(COMPLETED, "Removed 5 of 5 errands reached, 0 could not be removed"),
				tuple(COMPLETED, "Removed 2 of 2 errands reached, 0 could not be removed"));

		// An errand is dated by touched, then modified, then created
		assertThat(errandsRepository.existsById(ERRAND_DATED_BY_MODIFIED)).isFalse();
		assertThat(errandsRepository.existsById(ERRAND_DATED_BY_CREATED)).isFalse();
		assertThat(errandsRepository.findAllById(ERRANDS_SPARED_BY_THE_CUTOFF)).hasSize(2);
		assertThat(errandsRepository.findAllById(ERRANDS_OUTSIDE_THE_NAMESPACE)).hasSize(5);
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a namespace that sets no retention keeps its errands, however old they are")
	void test03_namespaceWithoutRetentionIsLeftAlone() {
		configurePurgeNamespace(null, false);

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).isEmpty();
		assertThat(errandsRepository.findAllById(ERRANDS_REACHED_BY_THE_FIRST_RUN)).hasSize(5);
		assertThat(errandsRepository.findAllById(ERRANDS_LEFT_TO_THE_NEXT_RUN)).hasSize(2);
		assertThat(errandsRepository.findAllById(ERRANDS_OUTSIDE_THE_NAMESPACE)).hasSize(5);
	}

	@Test
	@DisplayName("Verification that a namespace already being purged is passed and reported, since two runs walking it at once would do each other's work twice over")
	void test04_namespaceBeingPurgedIsPassed() {
		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		// Seeded through the repository, not @Sql's raw NOW(): a raw-SQL NOW() round-trips through
		// @TimeZoneStorage(NORMALIZE) off by whatever the JVM's local UTC offset happens to be, which can make this run
		// look stale and get its lease stolen instead of blocking the run
		jobRepository.saveAndFlush(JobEntity.create()
			.withMunicipalityId(MUNICIPALITY_ID)
			.withNamespace(NAMESPACE)
			.withType(JobType.ERRAND_PURGE)
			.withStatus(JobStatus.RUNNING)
			.withProgress(10)
			.withTotal(100)
			.withProcessed(10));

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().extracting(JobEntity::getStatus).isEqualTo(JobStatus.RUNNING);
		assertThat(errandsRepository.findAllById(ERRANDS_REACHED_BY_THE_FIRST_RUN)).hasSize(5);

		final var health = healthContributor.getOrCreateIndicator(JOB_NAME).health();

		assertThat(health.getStatus().getCode()).isEqualTo("RESTRICTED");
		assertThat(health.getDetails()).hasEntrySatisfying("Reason", reason -> assertThat(reason.toString())
			.isEqualTo("Purging errands did not complete in namespace PURGE-NAMESPACE for municipality 2281 (a purge is already running)"));
	}

	@Test
	@DisplayName("Verification that a namespace under access control is purged as any other, since its retention can only be set by whoever may administer it")
	void test05_namespaceUnderAccessControlIsPurgedAsAnyOther() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, true);

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().satisfies(job -> {
			assertThat(job.getStatus()).isEqualTo(COMPLETED);
			assertThat(job.getMessage()).isEqualTo("Removed 5 of 5 errands reached, 0 could not be removed");
		});
		assertThat(errandsRepository.findAllById(ERRANDS_REACHED_BY_THE_FIRST_RUN)).isEmpty();
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a run whose instance went away is ended by the scheduled sweep rather than left holding the namespace for good, and that the service answers for it where its state is read")
	@Sql(statements = ABANDONED_PURGE_JOB)
	void test06_abandonedRunIsEndedSoTheNamespaceIsNotBlockedForGood() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		// The sweep runs first, against a job nothing has touched since its instance went away. A purge would otherwise
		// reclaim the abandoned lease on the spot, leaving nothing for the sweep to find stale and report on
		jobScheduler.maintainJobs();

		assertThat(jobRepository.findById(ABANDONED_PURGE_JOB_ID))
			.map(JobEntity::getStatus)
			.contains(FAILED);

		// Work left half done is answered for where the state of the service is read, not only in a log nobody watches -
		// and it says which run stopped, since a service marked restricted without a reason tells a reader nothing
		final var health = healthContributor.getOrCreateIndicator("maintain_jobs").health();

		assertThat(health.getStatus().getCode()).isEqualTo("RESTRICTED");
		assertThat(health.getDetails()).hasEntrySatisfying("Reason", reason -> assertThat(reason.toString())
			.contains("1 run(s) stopped being reported on")
			.contains("ERRAND_PURGE " + ABANDONED_PURGE_JOB_ID)
			.contains("in namespace " + NAMESPACE + " for municipality " + MUNICIPALITY_ID)
			.contains("last written to"));

		// And the namespace is purged again
		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs())
			.filteredOn(job -> !ABANDONED_PURGE_JOB_ID.equals(job.getId()))
			.singleElement()
			.extracting(JobEntity::getStatus)
			.isEqualTo(COMPLETED);
		verifyStubs();
	}

	/**
	 * In a namespace running a process, the process is told of every errand a run removes, so that no instance is left
	 * running for an errand that is gone. The errands have no process, so the deletions carry no process key: the process
	 * consumer finds an instance by the errand all the same.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process publishes a deletion for every errand it removes")
	@Sql("/db/scripts/testdata-it-purge-process.sql")
	void test07_aPurgeInAProcessNamespaceTellsTheProcess() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().extracting(JobEntity::getStatus).isEqualTo(COMPLETED);
		assertThat(outboxRepository.findAll())
			.hasSize(5)
			.allSatisfy(row -> {
				assertThat(row.getNamespace()).isEqualTo(NAMESPACE);
				assertThat(row.getProcessService()).isEqualTo("pw-alkt");
				assertThat(row.getProcessKey()).isNull();
				assertThat(row.getEventType()).isEqualTo("DELETE");
				assertThat(row.getEventSubType()).isEqualTo("ERRAND");
				assertThat(row.isStartAllowed()).isFalse();
				assertThat(row.getDeliveredAt()).isNull();
			})
			.extracting(row -> row.getErrandId())
			.containsExactlyInAnyOrderElementsOf(ERRANDS_REACHED_BY_THE_FIRST_RUN);
		verifyStubs();
	}

	/**
	 * The first errand the run reaches wears a label blocking processes, so its deletion is held back from the process.
	 * The errand is removed all the same.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process removes an errand wearing a label that blocks processes without telling the process")
	@Sql({
		"/db/scripts/testdata-it-purge-process.sql", "/db/scripts/testdata-it-purge-process-block.sql"
	})
	void test08_aPurgeOfABlockedErrandTellsNoProcess() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().extracting(JobEntity::getStatus).isEqualTo(COMPLETED);
		assertThat(errandsRepository.existsById(FIRST_ERRAND_REACHED)).isFalse();
		assertThat(outboxRepository.findAll())
			.hasSize(4)
			.noneSatisfy(row -> assertThat(row.getErrandId()).isEqualTo(FIRST_ERRAND_REACHED));
		verifyStubs();
	}

	/**
	 * The first errand the run reaches has a process, and the deletion names it: the process is published before the
	 * removal reaches the database, which then takes the process rows with the errand.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process publishes the deletion of an errand with a process with the key of that process")
	@Sql({
		"/db/scripts/testdata-it-purge-process.sql", "/db/scripts/testdata-it-purge-process-instance.sql"
	})
	void test09_aPurgeOfAnErrandWithAProcessNamesItsProcess() {
		setupCall();

		configurePurgeNamespace(RETENTION_IN_DAYS, false);

		errandPurgeScheduler.purgeErrands();

		assertThat(purgeJobs()).singleElement().extracting(JobEntity::getStatus).isEqualTo(COMPLETED);
		assertThat(outboxRepository.findAll())
			.filteredOn(row -> FIRST_ERRAND_REACHED.equals(row.getErrandId()))
			.singleElement()
			.satisfies(row -> {
				assertThat(row.getProcessKey()).isEqualTo("alkt-ansokan");
				assertThat(row.getEventType()).isEqualTo("DELETE");
				assertThat(row.isStartAllowed()).isFalse();
			});
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM errand_process WHERE errand_id = ?", Integer.class, FIRST_ERRAND_REACHED)).isZero();
		verifyStubs();
	}

	/**
	 * Sets access control on the configuration the test data gives PURGE-NAMESPACE, and has it keep its errands for the
	 * sent in number of days, or for good when that is null.
	 */
	private void configurePurgeNamespace(final Long retentionInDays, final boolean accessControl) {
		jdbcTemplate.update("UPDATE namespace_config_value SET `value` = ? WHERE namespace_config_id = ? AND `key` = 'ACCESS_CONTROL'", String.valueOf(accessControl), PURGE_NAMESPACE_CONFIG_ID);

		ofNullable(retentionInDays).ifPresent(days -> jdbcTemplate.update(
			"INSERT INTO namespace_config_value(namespace_config_id, `key`, `value`, `type`) VALUES (?, 'ERRAND_RETENTION_IN_DAYS', ?, 'INTEGER')", PURGE_NAMESPACE_CONFIG_ID, String.valueOf(days)));
	}

	/**
	 * Counts the note with the sent in id together with its participants.
	 */
	private int notesAndParticipants(final String noteId) {
		return jdbcTemplate.queryForObject("SELECT (SELECT count(*) FROM note WHERE id = ?) + (SELECT count(*) FROM note_participant WHERE note_id = ?)", Integer.class, noteId, noteId);
	}

	private List<JobEntity> purgeJobs() {
		return jobRepository.findAll().stream()
			.filter(job -> job.getType() == JobType.ERRAND_PURGE)
			.toList();
	}

	private int rowsIn(final String table, final String errandId) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM " + table + " WHERE errand_id = ?", Integer.class, errandId);
	}

	private int communicationsFor(final String errandNumber) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM communication WHERE errand_number = ?", Integer.class, errandNumber);
	}

	/**
	 * Counts the blobs the purged errand held: one belonging to an attachment of its own, and one shared between a
	 * communication attachment and the copy of it kept on the errand.
	 */
	private int blobsOfThePurgedErrand() {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM attachment_data WHERE id IN (101, 102)", Integer.class);
	}

	/**
	 * Counts, by table, the rows of the investigation and the decision of the purged errand, of their parameters and of
	 * the values of those.
	 */
	private Map<String, Integer> artefactRowsOfThePurgedErrand() {
		return Map.of(
			"investigation", rowsIn("investigation", FIRST_ERRAND_REACHED),
			"investigation_parameter", jdbcTemplate.queryForObject("SELECT count(*) FROM investigation_parameter WHERE investigation_id = ?", Integer.class, INVESTIGATION_ID),
			"investigation_parameter_values", jdbcTemplate.queryForObject("SELECT count(*) FROM investigation_parameter_values WHERE investigation_parameter_id = ?", Integer.class,
				INVESTIGATION_PARAMETER_ID),
			"decision", rowsIn("decision", FIRST_ERRAND_REACHED),
			"decision_parameter", jdbcTemplate.queryForObject("SELECT count(*) FROM decision_parameter WHERE decision_id = ?", Integer.class, DECISION_ID),
			"decision_parameter_values", jdbcTemplate.queryForObject("SELECT count(*) FROM decision_parameter_values WHERE decision_parameter_id = ?", Integer.class,
				DECISION_PARAMETER_ID));
	}
}
