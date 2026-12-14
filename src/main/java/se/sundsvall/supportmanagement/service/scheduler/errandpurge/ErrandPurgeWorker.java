package se.sundsvall.supportmanagement.service.scheduler.errandpurge;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.stereotype.Component;
import se.sundsvall.supportmanagement.config.ErrandPurgeProperties;
import se.sundsvall.supportmanagement.config.JobProperties;
import se.sundsvall.supportmanagement.integration.db.NamespaceConfigRepository;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigEntity;
import se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor;
import se.sundsvall.supportmanagement.service.job.ErrandPurgeRunner;
import se.sundsvall.supportmanagement.service.job.JobService;
import se.sundsvall.supportmanagement.service.job.JobSpec;
import se.sundsvall.supportmanagement.service.job.PurgeRun;
import se.sundsvall.supportmanagement.service.job.PurgeSettings;

import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ERRAND_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.COMPLETED;
import static se.sundsvall.supportmanagement.model.enums.JobType.ERRAND_PURGE;

/**
 * Purges for good the errands that have not been touched for longer than the namespace they belong to keeps them.
 * <p>
 * Each namespace sets how many days its errands are kept. A namespace that sets none keeps its errands, and is passed
 * over. Access control does not change that: the retention can only be set by whoever may administer the configuration
 * of the namespace, so setting it is the decision to purge. A retention shorter than
 * {@link ErrandPurgeProperties#minimumAge()} is not acted on, even where it was stored before the floor was raised.
 * <p>
 * Each namespace is purged as a job of its own, carried out on the thread of the scheduled run, one namespace after the
 * other. A run starts errands for no longer than {@link ErrandPurgeProperties#timeBudget()}, shared by every namespace,
 * and leaves the rest to the runs that follow: the errands of the namespace it is on, and the namespaces it did not
 * reach.
 * <p>
 * A namespace whose purge does not complete, or completes with errands it could not remove, is logged and passed, and
 * is named in what the run returns.
 */
@Component
public class ErrandPurgeWorker {

	private static final Logger LOG = LoggerFactory.getLogger(ErrandPurgeWorker.class);

	/** What the purge carries out its jobs on, one after the other on the thread of the scheduled run. */
	private static final AsyncTaskExecutor ON_THIS_THREAD = new TaskExecutorAdapter(Runnable::run);

	static final String COULD_NOT_START = "Purge could not be started: %s";
	static final String ALREADY_RUNNING = "a purge is already running";
	static final String NOT_COMPLETED = "ended as %s: %s";
	static final String COULD_NOT_REMOVE = "errands that could not be removed: %d";
	static final String BELOW_MINIMUM_AGE = "a retention of %d days is shorter than the minimum of %d days (%s)";

	private static final String FAILED_ACCOUNT = "Purging errands did not complete in namespace %s";
	private static final String NAMESPACE_IN_ACCOUNT = "%s for municipality %s (%s)";

	private final NamespaceConfigRepository namespaceConfigRepository;
	private final ErrandPurgeRunner runner;
	private final JobService jobService;
	private final ErrandPurgeProperties properties;
	private final Duration jobStaleAfter;

	public ErrandPurgeWorker(
		final NamespaceConfigRepository namespaceConfigRepository,
		final ErrandPurgeRunner runner,
		final JobService jobService,
		final ErrandPurgeProperties properties,
		final JobProperties jobProperties) {

		this.namespaceConfigRepository = namespaceConfigRepository;
		this.runner = runner;
		this.jobService = jobService;
		this.properties = properties;
		this.jobStaleAfter = jobProperties.staleAfter();
	}

	/**
	 * Purges, in every namespace that sets how long it keeps its errands, the errands untouched for longer than that.
	 *
	 * @param  startedBy what the jobs of the run are recorded as started by
	 * @return           an account of the namespaces whose purge did not complete, or empty if every one did
	 */
	public Optional<String> purgeErrands(final String startedBy) {
		final var failed = new ArrayList<String>();
		final var stopStartingAt = now(systemDefault()).plus(properties.timeBudget());

		// Read from the repository rather than through NamespaceConfigService, whose cache of every configuration is not
		// cleared when one of them changes, so that a run sees what is configured when it starts
		for (final var config : namespaceConfigRepository.findAll()) {
			retentionInDaysOf(config)
				.flatMap(retentionInDays -> purge(config.getNamespace(), config.getMunicipalityId(), retentionInDays, startedBy, stopStartingAt))
				.ifPresent(reason -> failed.add(NAMESPACE_IN_ACCOUNT.formatted(config.getNamespace(), config.getMunicipalityId(), reason)));
		}

		return Optional.of(failed)
			.filter(not(List::isEmpty))
			.map(namespaces -> FAILED_ACCOUNT.formatted(String.join(", ", namespaces)));
	}

	private static Optional<Integer> retentionInDaysOf(final NamespaceConfigEntity config) {
		return ofNullable(ConfigPropertyExtractor.getNullableValue(config, PROPERTY_ERRAND_RETENTION_IN_DAYS));
	}

	/**
	 * Purges a single namespace as a job carried out on this thread, and says how it went.
	 *
	 * @return why the purge did not complete, or empty when it did or there was nothing to purge
	 */
	private Optional<String> purge(final String namespace, final String municipalityId, final int retentionInDays, final String startedBy, final OffsetDateTime stopStartingAt) {
		// The floor is checked when the retention is set, and again here, so that a retention stored before the floor was
		// raised, or written past the API, cannot empty a namespace
		if (!properties.permitsRetentionInDays(retentionInDays)) {
			final var reason = BELOW_MINIMUM_AGE.formatted(retentionInDays, properties.minimumRetentionInDays(), properties.minimumAge());
			LOG.warn("Purge of namespace {} for municipality {} was passed: {}", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId), reason);
			return Optional.of(reason);
		}

		// Not a failure: the namespace is purged on a night with time to spare
		if (!now(systemDefault()).isBefore(stopStartingAt)) {
			LOG.info("Purge of namespace {} for municipality {} was left to the next run, as the time budget ran out", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId));
			return Optional.empty();
		}

		try {
			final var settings = new PurgeSettings(now(systemDefault()).minusDays(retentionInDays), stopStartingAt);
			final var total = runner.countErrandsToPurge(namespace, municipalityId, settings.olderThan());

			// A namespace with nothing past its retention is left without a job, so that the job table is not filled with a
			// job a night for every namespace that has nothing to do
			if (total == 0) {
				LOG.info("No errands in namespace {} for municipality {} have passed their retention of {} days", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId), retentionInDays);
				return Optional.empty();
			}

			// A purge whose instance went away mid run would otherwise keep the namespace from being purged until the job is
			// swept as abandoned. One that is still alive cannot be found here, since the scheduled run holds its lock
			if (!jobService.stealStaleLease(namespace, municipalityId, ERRAND_PURGE, jobStaleAfter)) {
				LOG.warn("Purge of namespace {} for municipality {} was passed: {}", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId), ALREADY_RUNNING);
				return Optional.of(ALREADY_RUNNING);
			}

			final var failures = new AtomicInteger();
			final var job = jobService.launch(new JobSpec(namespace, municipalityId, ERRAND_PURGE, total, null), ON_THIS_THREAD,
				jobId -> new PurgeRun(jobId, namespace, municipalityId, startedBy, settings, failures),
				runner::run,
				COULD_NOT_START);

			if (job.getStatus() != COMPLETED) {
				LOG.error("Purge of namespace {} for municipality {} did not complete, going on with the rest: {}", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId), job.getMessage());
				return Optional.of(NOT_COMPLETED.formatted(job.getStatus(), job.getMessage()));
			}

			// The job completes even where errands could not be removed, and those are left in the namespace however many
			// nights the run comes back to them, so they are reported as a namespace that did not complete is
			return Optional.of(failures.get())
				.filter(count -> count > 0)
				.map(COULD_NOT_REMOVE::formatted);
		} catch (final RuntimeException e) {
			LOG.error("Purge of namespace {} for municipality {} could not be carried out, going on with the rest", sanitizeForLogging(namespace), sanitizeForLogging(municipalityId), e);
			return Optional.of(ofNullable(e.getMessage()).orElseGet(() -> e.getClass().getName()));
		}
	}
}
