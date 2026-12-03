package se.sundsvall.supportmanagement.apptest;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;
import se.sundsvall.supportmanagement.api.model.job.JobResponse;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.JobRepository;
import se.sundsvall.supportmanagement.integration.db.ProcessEventOutboxRepository;
import se.sundsvall.supportmanagement.integration.db.RevisionRepository;
import se.sundsvall.supportmanagement.integration.db.model.JobEntity;
import se.sundsvall.supportmanagement.model.enums.JobStatus;
import se.sundsvall.supportmanagement.model.enums.JobType;
import se.sundsvall.supportmanagement.service.scheduler.job.JobScheduler;

import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static java.time.Duration.ofMillis;
import static java.time.ZoneId.systemDefault;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.ACCEPTED;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.COMPLETED;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.FAILED;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.STOPPED;

/**
 * Errand purge IT tests.
 * <p>
 * A purge is answered before it is carried out, so every test waits for the job to reach a state it cannot leave before
 * checking what the run left behind.
 * <p>
 * The errands walked are the ones in PURGE-NAMESPACE, which exist for these tests alone. Six of the nine are reached by
 * the cutoff the tests use and three are not, among them the one lying exactly on it. The errands of every other
 * namespace in the shared test data - several of them older still - are to be left where they are.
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
	private static final String ERRANDS_PATH = "/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/errands/";
	private static final String PATH = ERRANDS_PATH + "purge";
	private static final String JOBS_PATH = "/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/jobs";
	private static final String MAINTAIN_JOBS_HEALTH_PATH = "/actuator/health/dept44CompositeScheduler/maintain_jobs";
	private static final String REQUEST_FILE = "request.json";
	private static final String RESPONSE_FILE = "response.json";
	private static final String JOB_FILE = "job.json";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	/**
	 * The cutoff the tests are run with, in the JVM's zone. The timestamps in the test data carry no zone, and
	 * {@code @TimeZoneStorage(NORMALIZE)} reads them as JVM-local time, so the cutoff is placed on the same local wall
	 * clock to sit on the boundary whatever zone the tests run in. The two errands either side of it are one millisecond
	 * apart.
	 */
	private static final OffsetDateTime CUTOFF = LocalDateTime.of(2023, 1, 1, 0, 0).atZone(systemDefault()).toOffsetDateTime();
	private static final String CUTOFF_PLACEHOLDER = "<CUTOFF>";

	// Last touched before the cutoff, and reached by a run in the order their ids sort in. The first of them is the one
	// carrying an attachment, a stakeholder, a notification, revisions, a communication, a conversation, an
	// investigation and a decision with parameters, and a note.
	private static final String FIRST_ERRAND_REACHED = "aaaa1111-0000-0000-0000-000000000001";
	private static final String ERRAND_A_MILLISECOND_BEFORE_THE_CUTOFF = "aaaa1111-0000-0000-0000-000000000005";
	private static final String ERRAND_DATED_BY_MODIFIED = "aaaa1111-0000-0000-0000-000000000007";
	private static final String ERRAND_DATED_BY_CREATED = "aaaa1111-0000-0000-0000-000000000008";
	private static final List<String> ERRANDS_REACHED = List.of(
		FIRST_ERRAND_REACHED,
		"aaaa1111-0000-0000-0000-000000000002",
		"aaaa1111-0000-0000-0000-000000000003",
		ERRAND_A_MILLISECOND_BEFORE_THE_CUTOFF,
		ERRAND_DATED_BY_MODIFIED,
		ERRAND_DATED_BY_CREATED);

	// Not reached however often a run is asked for: one touched after the cutoff and carrying a note, one touched exactly
	// on it since the cutoff is exclusive, and one carrying no date at all and therefore nothing to show it is old enough
	private static final String ERRAND_TOUCHED_AFTER_THE_CUTOFF = "aaaa1111-0000-0000-0000-000000000004";
	private static final String ERRAND_EXACTLY_AT_THE_CUTOFF = "aaaa1111-0000-0000-0000-000000000006";
	private static final String ERRAND_WITH_NO_DATE = "aaaa1111-0000-0000-0000-000000000009";
	private static final List<String> ERRANDS_SPARED_BY_THE_CUTOFF = List.of(
		ERRAND_TOUCHED_AFTER_THE_CUTOFF,
		ERRAND_EXACTLY_AT_THE_CUTOFF,
		ERRAND_WITH_NO_DATE);

	// Older than the cutoff, but in namespaces and municipalities the run was not pointed at
	private static final List<String> ERRANDS_OUTSIDE_THE_NAMESPACE = List.of(
		"ec677eb3-604c-4935-bff7-f8f0b500c8f4",
		"cc236cf1-c00f-4479-8341-ecf5dd90b5b9",
		"1be673c0-6ba3-4fb0-af4a-43acf23389f6",
		"f4a7a771-bb75-487b-b7d8-2684a0c3512c",
		"e29906af-3083-4dcf-bb8a-d787ccf2dcc4");

	// The investigation and the decision of the first errand reached
	private static final String INVESTIGATION_ID = "aaaa9999-0000-0000-0000-000000000001";
	private static final String DECISION_ID = "aaaa9999-0000-0000-0000-000000000003";

	private static final String ACCESS_CONTROLLED_ERRAND = "58c41b44-0b9f-413d-bd46-406d24bf5ca8";

	private static final String RUNNING_PURGE_JOB_ID = "aaaaaaaa-0000-0000-0000-000000000001";
	private static final String MOVE_LABEL_JOB_ID = "aaaaaaaa-0000-0000-0000-000000000002";
	private static final String ABANDONED_PURGE_JOB_ID = "aaaaaaaa-0000-0000-0000-000000000003";

	// Kept on one line each: an inlined statement carrying a line break is taken for two statements
	private static final String RUNNING_PURGE_JOB = "INSERT INTO job(id, municipality_id, namespace, type, status, progress, total, processed, created, modified) VALUES ('aaaaaaaa-0000-0000-0000-000000000001', '2281', 'PURGE-NAMESPACE', 'ERRAND_PURGE', 'RUNNING', 10, 100, 10, NOW(), NOW())";

	private static final String RUNNING_MOVE_LABEL_JOB = "INSERT INTO job(id, municipality_id, namespace, type, status, progress, total, processed, created, modified) VALUES ('aaaaaaaa-0000-0000-0000-000000000002', '2281', 'PURGE-NAMESPACE', 'MOVE_LABEL', 'RUNNING', 10, 100, 10, NOW(), NOW())";

	// A run whose instance went away days ago: still reading as running, and still holding the namespace against every
	// run that comes after it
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
	private JobScheduler jobScheduler;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	@DisplayName("Verification that a dry run counts what a purge would reach and removes none of it, which is what makes it safe to ask before asking for the real thing")
	void test01_dryRunReportsWhatWouldBeRemoved() throws Exception {
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		readErrands(ERRANDS_REACHED, OK);
		read(ERRANDS_PATH + FIRST_ERRAND_REACHED + "/attachments", "attachments.json");
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a run removes the errands past the cutoff along with everything hanging off them, and leaves every errand it was not pointed at where it is")
	void test02_purgeRemovesErrandsPastTheCutoff() throws Exception {
		read(ERRANDS_PATH + FIRST_ERRAND_REACHED + "/revisions", "revisions.json");
		read(ERRANDS_PATH + FIRST_ERRAND_REACHED + "/investigations/" + INVESTIGATION_ID, "investigation.json");
		read(ERRANDS_PATH + FIRST_ERRAND_REACHED + "/decisions/" + DECISION_ID, "decision.json");

		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		readErrands(ERRANDS_REACHED, NOT_FOUND);
		readErrands(ERRANDS_SPARED_BY_THE_CUTOFF, OK);
		read(ERRANDS_PATH + ERRAND_TOUCHED_AFTER_THE_CUTOFF + "/errand-notes", "notes.json");

		// Counted in the database: two of them lie in namespaces without a config, which the API does not read
		assertThat(errandsRepository.findAllById(ERRANDS_OUTSIDE_THE_NAMESPACE)).hasSize(5);

		// What hangs off the errand by a foreign key cannot outlive it. What is not held by one goes too, blobs included
		assertThat(conversationsOf(FIRST_ERRAND_REACHED)).isZero();
		assertThat(communicationsFor("PU-23020001")).isZero();
		assertThat(blobsOfThePurgedErrand()).isZero();

		// The revisions go with the errand as well, since each of them holds a full snapshot of what the run set out to remove
		assertThat(revisionRepository.findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(NAMESPACE, MUNICIPALITY_ID, FIRST_ERRAND_REACHED)).isEmpty();

		// What the errands reached into out in the neighbouring services is gone too: notes are asked for once per
		// errand, and the one conversation takes its relation and its counterpart in MessageExchange with it
		wiremock.verify(6, getRequestedFor(urlPathMatching("/api-notes/2281/notes")));
		wiremock.verify(1, deleteRequestedFor(urlPathMatching("/api-relation/2281/relations/PURGE-RELATION-[0-9]")));
		wiremock.verify(1, deleteRequestedFor(urlPathMatching("/api-messageexchange/2281/draken/conversations/[0-9a-f-]+")));
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a run given a limit stops at it, so that a first purge of a namespace can be asked for in an amount someone is prepared to lose")
	void test03_purgeStopsAtTheErrandLimit() throws Exception {
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);

		// A walk goes in id order, so the limit falls on the first of the errands reached rather than on any of them
		readErrands(List.of(FIRST_ERRAND_REACHED), NOT_FOUND);
		readErrands(ERRANDS_REACHED.subList(1, ERRANDS_REACHED.size()), OK);
		readErrands(List.of(ERRAND_TOUCHED_AFTER_THE_CUTOFF), OK);
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a namespace already being purged is refused, since two runs walking it at once would do each other's work twice over")
	void test04_purgeIsRefusedWhileAnotherIsRunning() {
		// Seeded through the repository, not @Sql's raw NOW(): startPurge now asks JobService.stealStaleLease rather
		// than hasActiveJob, which judges this row by its actual (Hibernate-normalized) modified/created instant - a
		// raw-SQL NOW() round-trips through @TimeZoneStorage(NORMALIZE) off by whatever the JVM's local UTC offset
		// happens to be, which is wrong by more than enough to make this run look stale and get its lease stolen
		// instead of blocking the request. A row inserted through the same repository the app itself writes through
		// carries no such offset.
		jobRepository.saveAndFlush(JobEntity.create()
			.withMunicipalityId(MUNICIPALITY_ID)
			.withNamespace(NAMESPACE)
			.withType(JobType.ERRAND_PURGE)
			.withStatus(JobStatus.RUNNING)
			.withProgress(10)
			.withTotal(100)
			.withProcessed(10));

		setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withRequestReplacement(CUTOFF_PLACEHOLDER, CUTOFF.toString())
			.withExpectedResponseStatus(CONFLICT)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		readErrands(ERRANDS_REACHED, OK);
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a namespace under access control is refused outright, so that a purge does not become the way around the guard on who may reach its errands")
	void test05_purgeIsRefusedForNamespaceUnderAccessControl() {
		setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath("/2506/NAMESPACE-2506/errands/purge")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withRequestReplacement(CUTOFF_PLACEHOLDER, CUTOFF.toString())
			.withExpectedResponseStatus(CONFLICT)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withHeader(SENT_BY_HEADER, "adm01adm; type=adAccount")
			.withServicePath("/2506/NAMESPACE-2506/errands/" + ACCESS_CONTROLLED_ERRAND)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.sendRequestAndVerifyResponse();
	}

	@Test
	@DisplayName("Verification that a cutoff too close to now is refused, which is what stands between a mistyped timestamp and an emptied namespace")
	void test06_purgeIsRefusedForACutoffTooCloseToNow() {
		setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withRequestReplacement(CUTOFF_PLACEHOLDER, CUTOFF.toString())
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		// Refused before a job was created, so nothing is left behind for a run that was never accepted
		setupCall()
			.withServicePath(JOBS_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse("jobs.json")
			.sendRequestAndVerifyResponse();
	}

	@Test
	@DisplayName("Verification that a run is marked as stopped where the request lands, which is what lets it be stopped from an instance other than the one carrying it out")
	@Sql(statements = RUNNING_PURGE_JOB)
	void test07_stopPurge() {
		setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath(PATH + "/" + RUNNING_PURGE_JOB_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(ACCEPTED)
			.sendRequest();

		read(JOBS_PATH + "/" + RUNNING_PURGE_JOB_ID, JOB_FILE);
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a job of another kind is not stopped through the purge resource, since the job table is shared by every long running piece of work")
	@Sql(statements = RUNNING_MOVE_LABEL_JOB)
	void test08_stopIsRefusedForAJobOfAnotherKind() {
		setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath(PATH + "/" + MOVE_LABEL_JOB_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		// The job it does not belong to is left exactly as it was
		read(JOBS_PATH + "/" + MOVE_LABEL_JOB_ID, JOB_FILE);
		verifyStubs();
	}

	@Test
	@DisplayName("Verification that a run whose instance went away is ended by the scheduled sweep rather than left holding the namespace for good, and that the service answers for it where its state is read")
	@Sql(statements = ABANDONED_PURGE_JOB)
	void test09_abandonedRunIsEndedSoTheNamespaceIsNotBlockedForGood() throws Exception {
		// Not asked for a purge first: startPurge's own JobService.stealStaleLease would reclaim this same abandoned
		// lease on the spot (that reclaim is exactly what test04's sibling now demonstrates for a genuinely active
		// run), leaving nothing left for the scheduled sweep below to find stale and report on. The sweep is what
		// this test is about, so it runs first instead, against a job nothing has touched since its instance went
		// away.
		jobScheduler.maintainJobs();

		read(JOBS_PATH + "/" + ABANDONED_PURGE_JOB_ID, "job-abandoned.json");

		// Work left half done is answered for where the state of the service is read, not only in a log nobody watches -
		// and it says which run stopped, since a service marked restricted without a reason tells a reader nothing
		read(MAINTAIN_JOBS_HEALTH_PATH, "health.json");

		// And the namespace takes runs again
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		verifyStubs();
	}

	/**
	 * In a namespace running a process, the process is told of every errand a run removes, so that no instance is left
	 * running for an errand that is gone. The errand has no process, so the deletion carries no process key: the process
	 * consumer finds an instance by the errand all the same.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process publishes a deletion for every errand it removes")
	@Sql("/db/scripts/testdata-it-purge-process.sql")
	void test10_aPurgeInAProcessNamespaceTellsTheProcess() throws Exception {
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		assertThat(outboxRepository.findAll())
			.singleElement()
			.satisfies(row -> {
				assertThat(row.getErrandId()).isEqualTo(FIRST_ERRAND_REACHED);
				assertThat(row.getNamespace()).isEqualTo(NAMESPACE);
				assertThat(row.getProcessService()).isEqualTo("pw-alkt");
				assertThat(row.getProcessKey()).isNull();
				assertThat(row.getEventType()).isEqualTo("DELETE");
				assertThat(row.getEventSubType()).isEqualTo("ERRAND");
				assertThat(row.isStartAllowed()).isFalse();
				assertThat(row.getDeliveredAt()).isNull();
			});
		verifyStubs();
	}

	/**
	 * The errand the run reaches wears a label blocking processes, so its deletion is held back from the process. The
	 * errand is removed all the same.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process removes an errand wearing a label that blocks processes without telling the process")
	@Sql({
		"/db/scripts/testdata-it-purge-process.sql", "/db/scripts/testdata-it-purge-process-block.sql"
	})
	void test11_aPurgeOfABlockedErrandTellsNoProcess() throws Exception {
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		readErrands(List.of(FIRST_ERRAND_REACHED), NOT_FOUND);
		assertThat(outboxRepository.findAll()).isEmpty();
		verifyStubs();
	}

	/**
	 * The errand the run reaches has a process, and the deletion names it: the process is published before the removal
	 * reaches the database, which then takes the process rows with the errand.
	 */
	@Test
	@DisplayName("Verification that a run in a namespace running a process publishes the deletion of an errand with a process with the key of that process")
	@Sql({
		"/db/scripts/testdata-it-purge-process.sql", "/db/scripts/testdata-it-purge-process-instance.sql"
	})
	void test12_aPurgeOfAnErrandWithAProcessNamesItsProcess() throws Exception {
		final var job = startPurge(PATH);
		awaitEndOf(job.getJobId());

		read(JOBS_PATH + "/" + job.getJobId(), JOB_FILE);
		assertThat(outboxRepository.findAll())
			.singleElement()
			.satisfies(row -> {
				assertThat(row.getErrandId()).isEqualTo(FIRST_ERRAND_REACHED);
				assertThat(row.getProcessKey()).isEqualTo("alkt-ansokan");
				assertThat(row.getEventType()).isEqualTo("DELETE");
				assertThat(row.isStartAllowed()).isFalse();
			});
		assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM errand_process WHERE errand_id = ?", Integer.class, FIRST_ERRAND_REACHED)).isZero();
		verifyStubs();
	}

	/**
	 * Asks for a purge and hands back the job it was answered with. The run is carried out on a thread of its own.
	 */
	private JobResponse startPurge(final String servicePath) throws Exception {
		return setupCall()
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withServicePath(servicePath)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withRequestReplacement(CUTOFF_PLACEHOLDER, CUTOFF.toString())
			.withExpectedResponseStatus(ACCEPTED)
			.sendRequest()
			.andReturnBody(JobResponse.class);
	}

	/**
	 * Waits for the run to reach a state it cannot leave, reading the job through the API.
	 */
	private void awaitEndOf(final String jobId) {
		await()
			.atMost(120, SECONDS)
			.pollInSameThread()
			.pollDelay(ofMillis(0))
			.pollInterval(ofMillis(250))
			.until(() -> List.of(COMPLETED, STOPPED, FAILED).contains(setupCall()
				.withServicePath(JOBS_PATH + "/" + jobId)
				.withHttpMethod(GET)
				.withExpectedResponseStatus(OK)
				.sendRequest()
				.andReturnBody(JobResponse.class)
				.getStatus()));
	}

	/**
	 * Reads a path of the service and compares the answer with the file given.
	 */
	private void read(final String path, final String responseFile) {
		setupCall()
			.withServicePath(path)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(responseFile)
			.sendRequest();
	}

	/**
	 * Reads each of the errands of the namespace given by id, expecting the status given.
	 */
	private void readErrands(final List<String> errandIds, final HttpStatus expectedStatus) {
		errandIds.forEach(errandId -> setupCall()
			.withServicePath(ERRANDS_PATH + errandId)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(expectedStatus)
			.sendRequest());
	}

	private int conversationsOf(final String errandId) {
		return jdbcTemplate.queryForObject("SELECT count(*) FROM conversation WHERE errand_id = ?", Integer.class, errandId);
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
}
