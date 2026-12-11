package se.sundsvall.supportmanagement.service.scheduler.errandpurge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.scheduling.Dept44Scheduled;
import se.sundsvall.dept44.scheduling.health.Dept44HealthUtility;

/**
 * Purges for good the errands that have not been touched for longer than their namespace keeps them. How long that is
 * is set per namespace, and a namespace that sets nothing keeps its errands.
 */
@Service
public class ErrandPurgeScheduler {

	private final ErrandPurgeWorker errandPurgeWorker;
	private final Dept44HealthUtility healthUtility;
	private final String jobName;

	public ErrandPurgeScheduler(final ErrandPurgeWorker errandPurgeWorker, final Dept44HealthUtility healthUtility,
		@Value("${scheduler.errand-purge.name}") final String jobName) {
		this.errandPurgeWorker = errandPurgeWorker;
		this.healthUtility = healthUtility;
		this.jobName = jobName;
	}

	@Dept44Scheduled(
		cron = "${scheduler.errand-purge.cron}",
		name = "${scheduler.errand-purge.name}",
		lockAtMostFor = "${scheduler.errand-purge.shedlock-lock-at-most-for}",
		lockAtLeastFor = "${scheduler.errand-purge.shedlock-lock-at-least-for}",
		maximumExecutionTime = "${scheduler.errand-purge.maximum-execution-time}")
	public void purgeErrands() {
		// A namespace whose purge did not complete keeps its errands until a later run gets through, so it is reported
		// where the state of the service is read rather than only logged. The scheduling aspect clears it before the next
		// run.
		errandPurgeWorker.purgeErrands(jobName)
			.ifPresent(account -> healthUtility.setHealthIndicatorUnhealthy(jobName, account));
	}
}
