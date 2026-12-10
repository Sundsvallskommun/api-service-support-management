package se.sundsvall.supportmanagement.service.job;

import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import se.sundsvall.supportmanagement.config.ErrandPurgeProperties;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.service.ErrandService;

import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;
import static java.util.Objects.isNull;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
import static se.sundsvall.supportmanagement.model.enums.JobStatus.RUNNING;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withLastTouchedBefore;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withMunicipalityId;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withNamespace;

/**
 * Walks a namespace and removes the errands that have passed their retention period.
 * <p>
 * Errands are read in batches but removed one at a time, each in a transaction of its own. An errand that cannot be
 * removed is counted as failed, its id is logged, and the walk carries on. The failures are counted into the run as
 * well, since the job ends as completed regardless and whoever started the run would otherwise not see them.
 * <p>
 * The batch query is keyed on the id of the last errand reached, so the walk passes an errand that failed instead of
 * meeting it again on the next batch.
 * <p>
 * A run starts no errand once its time budget has run out. It finishes the errand it is on and ends as completed,
 * leaving the rest to the next run.
 * <p>
 * Progress is written to the job at every batch boundary, and from inside a batch that outlasts the interval a run
 * reports on.
 * <p>
 * A run ends when it has walked every errand past the retention, or when its time budget has run out. At every batch
 * boundary it also reads its job back, and ends if the job is no longer running: the sweep of stale jobs fails a run
 * that has gone quiet for too long, and the run then leaves the job as the sweep left it. Changing or removing the
 * retention of the namespace does not affect a run already under way, only the runs that follow.
 */
@Service
public class ErrandPurgeRunner extends JobRunner<PurgeRun> {

	private static final Logger LOG = LoggerFactory.getLogger(ErrandPurgeRunner.class);

	private static final String ABORTED_MESSAGE = "Purge aborted: %s";
	private static final String RUN_SUMMARY = "Removed %d of %d errands reached, %d could not be removed";
	private static final String TIME_BUDGET_SPENT = ", the rest is left to the next run as the time budget ran out";
	private static final String ENDED_WITHOUT_RESULT = "Purge ended without reaching a result of its own";

	private final ErrandsRepository errandsRepository;
	private final ErrandService errandService;
	private final JobService jobService;
	private final int batchSize;
	private final long progressIntervalNanos;

	public ErrandPurgeRunner(
		final ErrandsRepository errandsRepository,
		final ErrandService errandService,
		final JobService jobService,
		final ErrandPurgeProperties properties) {

		super(jobService);
		this.errandsRepository = errandsRepository;
		this.errandService = errandService;
		this.jobService = jobService;
		this.batchSize = properties.batchSize();
		this.progressIntervalNanos = properties.progressInterval().toNanos();
	}

	/**
	 * How many errands a run over this namespace would reach, which is what the job reports its progress against.
	 *
	 * @param  namespace      the namespace to purge within.
	 * @param  municipalityId the id of the municipality to purge within.
	 * @param  cutoff         errands last touched before this point in time are counted.
	 * @return                the number of errands that have passed their retention period.
	 */
	public int countErrandsToPurge(final String namespace, final String municipalityId, final OffsetDateTime cutoff) {
		return (int) Math.min(Integer.MAX_VALUE, errandsRepository.count(reachedBy(namespace, municipalityId, cutoff)));
	}

	@Override
	protected String jobId(final PurgeRun run) {
		return run.jobId();
	}

	@Override
	protected void work(final PurgeRun run) {
		LOG.info("Purge {} started for namespace {} in municipality {} by {}, removing errands untouched since {}",
			run.jobId(), sanitizeForLogging(run.namespace()), sanitizeForLogging(run.municipalityId()), sanitizeForLogging(run.startedBy()),
			run.settings().olderThan());

		final var counters = new Counters();
		walk(run, counters);

		LOG.info("Purge {} ended - processed {}, deleted {}, failed {}", run.jobId(), counters.processed, counters.deleted, counters.failed);
	}

	@Override
	protected String reportAborted(final PurgeRun run, final Exception e) {
		LOG.error("Purge {} aborted for namespace {} in municipality {}", run.jobId(), sanitizeForLogging(run.namespace()), sanitizeForLogging(run.municipalityId()), e);
		return ABORTED_MESSAGE.formatted(e.getMessage());
	}

	@Override
	protected String endedWithoutResultMessage() {
		return ENDED_WITHOUT_RESULT;
	}

	/**
	 * Walks the namespace to the end of the work. A walk that ends because its job is no longer running leaves the job
	 * as it found it, since whatever ended the job wrote the outcome.
	 */
	private void walk(final PurgeRun run, final Counters counters) {
		String cursor = null;
		var lastReport = System.nanoTime();

		while (true) {
			final var ids = errandsRepository.findIdsAfter(reachedBy(run.namespace(), run.municipalityId(), run.settings().olderThan()), cursor, batchSize);

			if (ids.isEmpty()) {
				jobService.complete(run.jobId(), summaryOf(counters));
				return;
			}

			for (final var id : ids) {
				// Asked before every errand rather than between batches, so that the run ends close to its time budget however
				// slow the services a removal reaches into happen to be
				if (hasRunOutOfTime(run)) {
					LOG.info("Purge {} ran out of time after {} errands, leaving the rest to the next run", run.jobId(), counters.processed);
					jobService.updateProgress(run.jobId(), counters.processed);
					jobService.complete(run.jobId(), summaryOf(counters) + TIME_BUDGET_SPENT);
					return;
				}

				// Advanced before the errand is handled, so that one which cannot be removed is passed rather than met
				// again on the next batch.
				cursor = id;
				handle(run, id, counters);

				// Reported from inside the batch as well, and not only when it ends. A batch is quick only while the
				// services a removal reaches into are, and a job that goes quiet for long enough is ended as abandoned.
				// Without this the quiet stretch is a whole batch rather than a single errand, which is what would let a
				// slow run be taken for one whose instance is gone.
				if (System.nanoTime() - lastReport >= progressIntervalNanos) {
					jobService.updateProgress(run.jobId(), counters.processed);
					lastReport = System.nanoTime();
				}
			}

			jobService.updateProgress(run.jobId(), counters.processed);
			lastReport = System.nanoTime();

			// Asked between batches, so that a run the sweep of stale jobs has failed while it was quiet is not carried on
			// behind the back of the job it reports against
			if (isStopped(run)) {
				LOG.info("Purge {} ended after {} errands, as its job is no longer running", run.jobId(), counters.processed);
				return;
			}
		}
	}

	private void handle(final PurgeRun run, final String id, final Counters counters) {
		counters.processed++;

		try {
			// An errand that was already gone counts as reached but not as removed by this run, so that a run does not
			// take credit for a removal it did not make.
			if (errandService.purgeErrand(run.namespace(), run.municipalityId(), id)) {
				counters.deleted++;
			}
		} catch (final Exception e) {
			counters.failed++;
			run.failures().incrementAndGet();
			LOG.warn("Purge {} could not remove errand {} in namespace {} for municipality {}: {}", run.jobId(),
				sanitizeForLogging(id), sanitizeForLogging(run.namespace()), sanitizeForLogging(run.municipalityId()),
				isNull(e.getMessage()) ? e.getClass().getName() : sanitizeForLogging(e.getMessage()));
		}
	}

	/**
	 * The errands a run over this namespace reaches: the ones that have not been touched since the cutoff it was started
	 * with.
	 */
	private static Specification<ErrandEntity> reachedBy(final String namespace, final String municipalityId, final OffsetDateTime cutoff) {
		return withNamespace(namespace)
			.and(withMunicipalityId(municipalityId))
			.and(withLastTouchedBefore(cutoff));
	}

	/**
	 * Whether the run has reached the point in time from which it starts no further errands.
	 */
	private static boolean hasRunOutOfTime(final PurgeRun run) {
		return !now(systemDefault()).isBefore(run.settings().stopStartingAt());
	}

	/**
	 * Whether the job has left the state a run works in. A job that is gone counts as stopped too.
	 */
	private boolean isStopped(final PurgeRun run) {
		return !jobService.statusOf(run.jobId())
			.filter(RUNNING::equals)
			.isPresent();
	}

	private static String summaryOf(final Counters counters) {
		return RUN_SUMMARY.formatted(counters.deleted, counters.processed, counters.failed);
	}

	/**
	 * The tally of a single run. Written and read only by the thread carrying the run out, and not safe across threads.
	 */
	private static final class Counters {
		private int processed;
		private int deleted;
		private int failed;
	}
}
