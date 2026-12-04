package se.sundsvall.supportmanagement.service.scheduler.errandpurge;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.supportmanagement.api.model.job.JobResponse;
import se.sundsvall.supportmanagement.config.ErrandPurgeProperties;
import se.sundsvall.supportmanagement.config.JobProperties;
import se.sundsvall.supportmanagement.integration.db.NamespaceConfigRepository;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigEntity;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigValueEmbeddable;
import se.sundsvall.supportmanagement.service.job.ErrandPurgeRunner;
import se.sundsvall.supportmanagement.service.job.JobService;
import se.sundsvall.supportmanagement.service.job.JobSpec;
import se.sundsvall.supportmanagement.service.job.PurgeRun;
import se.sundsvall.supportmanagement.service.job.PurgeSettings;

import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ACCESS_CONTROL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ERRAND_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.COMPLETED;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.FAILED;
import static se.sundsvall.supportmanagement.model.enums.JobType.ERRAND_PURGE;
import static se.sundsvall.supportmanagement.model.enums.ValueType.BOOLEAN;
import static se.sundsvall.supportmanagement.model.enums.ValueType.INTEGER;

@ExtendWith(MockitoExtension.class)
class ErrandPurgeWorkerTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String STARTED_BY = "purge_errands";
	private static final int MAX_ERRANDS_PER_NAMESPACE = 1000;
	private static final int RETENTION_IN_DAYS = 1095;
	private static final Duration STALE_AFTER = Duration.ofMinutes(30);

	@Mock
	private NamespaceConfigRepository namespaceConfigRepositoryMock;

	@Mock
	private ErrandPurgeRunner runnerMock;

	@Mock
	private JobService jobServiceMock;

	@Captor
	private ArgumentCaptor<JobSpec> jobSpecCaptor;

	@Captor
	private ArgumentCaptor<Function<String, PurgeRun>> toRunCaptor;

	@Captor
	private ArgumentCaptor<Consumer<PurgeRun>> carryOutCaptor;

	@Captor
	private ArgumentCaptor<OffsetDateTime> cutoffCaptor;

	private ErrandPurgeWorker worker;

	@BeforeEach
	void setUp() {
		worker = new ErrandPurgeWorker(namespaceConfigRepositoryMock, runnerMock, jobServiceMock,
			new ErrandPurgeProperties(Period.ofYears(2), 250, MAX_ERRANDS_PER_NAMESPACE, Duration.ofMinutes(1)),
			new JobProperties(STALE_AFTER, Duration.ofDays(90)));
	}

	@Test
	void purgeErrands() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("KEEPING", null, false), config("NAMESPACE", RETENTION_IN_DAYS, false)));
		when(runnerMock.countErrandsToPurge(eq("NAMESPACE"), eq(MUNICIPALITY_ID), cutoffCaptor.capture())).thenReturn(4711);
		when(jobServiceMock.stealStaleLease("NAMESPACE", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER)).thenReturn(true);
		when(jobServiceMock.launch(jobSpecCaptor.capture(), any(), toRunCaptor.capture(), carryOutCaptor.capture(), eq(ErrandPurgeWorker.COULD_NOT_START)))
			.thenReturn(JobResponse.create().withStatus(COMPLETED));

		assertThat(worker.purgeErrands(STARTED_BY)).isEmpty();

		// Errands untouched for longer than the retention of the namespace are the ones reached
		assertThat(cutoffCaptor.getValue()).isCloseTo(now(systemDefault()).minusDays(RETENTION_IN_DAYS), within(5, SECONDS));
		// The job is reported against the errands the run may reach, which is no more than its cap
		assertThat(jobSpecCaptor.getValue()).isEqualTo(new JobSpec("NAMESPACE", MUNICIPALITY_ID, ERRAND_PURGE, MAX_ERRANDS_PER_NAMESPACE, null));
		assertThat(toRunCaptor.getValue().apply("job-id"))
			.isEqualTo(new PurgeRun("job-id", "NAMESPACE", MUNICIPALITY_ID, STARTED_BY, new PurgeSettings(cutoffCaptor.getValue(), MAX_ERRANDS_PER_NAMESPACE)));

		// The run is carried out by the runner
		final var run = toRunCaptor.getValue().apply("job-id");
		carryOutCaptor.getValue().accept(run);
		verify(runnerMock).run(run);

		// The namespace that sets no retention is not touched
		verify(runnerMock, never()).countErrandsToPurge(eq("KEEPING"), any(), any());
		verify(jobServiceMock, never()).stealStaleLease(eq("KEEPING"), any(), any(), any());
	}

	@Test
	void purgeErrandsInNamespaceUnderAccessControl() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("GUARDED", RETENTION_IN_DAYS, true)));
		when(runnerMock.countErrandsToPurge(eq("GUARDED"), eq(MUNICIPALITY_ID), any())).thenReturn(3);
		when(jobServiceMock.stealStaleLease("GUARDED", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER)).thenReturn(true);
		when(jobServiceMock.launch(jobSpecCaptor.capture(), any(), any(), any(), any())).thenReturn(JobResponse.create().withStatus(COMPLETED));

		assertThat(worker.purgeErrands(STARTED_BY)).isEmpty();

		assertThat(jobSpecCaptor.getValue()).isEqualTo(new JobSpec("GUARDED", MUNICIPALITY_ID, ERRAND_PURGE, 3, null));
	}

	@Test
	void purgeErrandsWhenNothingHasPassedItsRetention() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("NAMESPACE", RETENTION_IN_DAYS, false)));
		when(runnerMock.countErrandsToPurge(eq("NAMESPACE"), eq(MUNICIPALITY_ID), any())).thenReturn(0);

		assertThat(worker.purgeErrands(STARTED_BY)).isEmpty();

		verifyNoInteractions(jobServiceMock);
	}

	@Test
	void purgeErrandsPassesARetentionShorterThanTheMinimumAge() {
		// Stored before the floor was raised, or written past the API: a year where two are the least a namespace may keep
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("TOO-SHORT", 365, false), config("NAMESPACE", RETENTION_IN_DAYS, false)));
		when(runnerMock.countErrandsToPurge(eq("NAMESPACE"), eq(MUNICIPALITY_ID), any())).thenReturn(0);

		assertThat(worker.purgeErrands(STARTED_BY))
			.hasValue("Purging errands did not complete in namespace TOO-SHORT for municipality 2281 (a retention of 365 days is shorter than the minimum age of P2Y)");

		verify(runnerMock, never()).countErrandsToPurge(eq("TOO-SHORT"), any(), any());
		verifyNoInteractions(jobServiceMock);
	}

	@Test
	void purgeErrandsWithoutAnyRetention() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("KEEPING", null, false)));

		assertThat(worker.purgeErrands(STARTED_BY)).isEmpty();

		verifyNoInteractions(runnerMock, jobServiceMock);
	}

	@Test
	void purgeErrandsGoesOnPastNamespacesThatDidNotComplete() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(
			config("BUSY", RETENTION_IN_DAYS, false),
			config("FAILING", RETENTION_IN_DAYS, false),
			config("BROKEN", RETENTION_IN_DAYS, false),
			config("FINE", RETENTION_IN_DAYS, false)));
		when(runnerMock.countErrandsToPurge(any(), eq(MUNICIPALITY_ID), any())).thenReturn(10);
		when(runnerMock.countErrandsToPurge(eq("BROKEN"), eq(MUNICIPALITY_ID), any())).thenThrow(new IllegalStateException("database unavailable"));
		when(jobServiceMock.stealStaleLease("BUSY", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER)).thenReturn(false);
		when(jobServiceMock.stealStaleLease("FAILING", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER)).thenReturn(true);
		when(jobServiceMock.stealStaleLease("FINE", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER)).thenReturn(true);
		when(jobServiceMock.launch(any(), any(), any(), any(), any()))
			.thenReturn(JobResponse.create().withStatus(FAILED).withMessage("Purge aborted: broken"))
			.thenReturn(JobResponse.create().withStatus(COMPLETED));

		assertThat(worker.purgeErrands(STARTED_BY)).hasValue("Purging errands did not complete in namespace "
			+ "BUSY for municipality 2281 (a purge is already running), "
			+ "FAILING for municipality 2281 (ended as FAILED: Purge aborted: broken), "
			+ "BROKEN for municipality 2281 (database unavailable)");

		verify(jobServiceMock).stealStaleLease("BUSY", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER);
		verify(jobServiceMock).stealStaleLease("FAILING", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER);
		verify(jobServiceMock).stealStaleLease("FINE", MUNICIPALITY_ID, ERRAND_PURGE, STALE_AFTER);
		verify(jobServiceMock, times(2)).launch(any(), any(), any(), any(), any());
		verifyNoMoreInteractions(jobServiceMock);
	}

	@Test
	void purgeErrandsWhenAnExceptionCarriesNoMessage() {
		when(namespaceConfigRepositoryMock.findAll()).thenReturn(List.of(config("NAMESPACE", RETENTION_IN_DAYS, false)));
		when(runnerMock.countErrandsToPurge(eq("NAMESPACE"), eq(MUNICIPALITY_ID), any())).thenThrow(new NullPointerException());

		assertThat(worker.purgeErrands(STARTED_BY)).hasValue("Purging errands did not complete in namespace NAMESPACE for municipality 2281 (java.lang.NullPointerException)");
	}

	private static NamespaceConfigEntity config(final String namespace, final Integer retentionInDays, final boolean accessControl) {
		final var config = NamespaceConfigEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withValue(NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ACCESS_CONTROL).withType(BOOLEAN).withValue(String.valueOf(accessControl)));

		if (retentionInDays != null) {
			config.withValue(NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ERRAND_RETENTION_IN_DAYS).withType(INTEGER).withValue(String.valueOf(retentionInDays)));
		}
		return config;
	}
}
