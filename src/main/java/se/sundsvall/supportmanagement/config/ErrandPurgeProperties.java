package se.sundsvall.supportmanagement.config;

import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.DAYS;

/**
 * Settings for the nightly retention purge. How long errands are kept is set per namespace, as errandRetentionInDays
 * in its configuration.
 *
 * @param minimumAge       floor for how short the retention of a namespace may be set, guarding against a
 *                         mistyped value emptying a namespace. Subtracted as a calendar amount, so that the floor
 *                         lands on the same date of the year regardless of leap years.
 * @param batchSize        errands read per batch. Each errand is still removed in a transaction of its own.
 * @param timeBudget       how long a nightly run goes on starting errands, counted from when it starts and shared
 *                         by every namespace. The errand under way when it runs out is finished, and what remains
 *                         is left to the runs that follow, so that a backlog is worked off over several nights.
 *                         Measured in time rather than in errands, so that errands that keep failing are passed
 *                         rather than taking up the night. Kept well within the maximum execution time of the
 *                         scheduled run.
 * @param progressInterval how long a run may go without writing to its job before it reports from inside the
 *                         batch it is on. The check is made after every errand, so a slow batch still writes to
 *                         its job often enough not to be taken as abandoned by
 *                         {@link JobProperties#staleAfter()}.
 */
@ConfigurationProperties(prefix = "errand.purge")
public record ErrandPurgeProperties(

	@DefaultValue("P2Y") Period minimumAge,

	@DefaultValue("250") int batchSize,

	@DefaultValue("PT3H") Duration timeBudget,

	@DefaultValue("PT1M") Duration progressInterval) {

	/**
	 * Whether a namespace may keep its errands for the sent in number of days: at least one day, and no shorter than
	 * {@link #minimumAge()}. Asked both when the retention is set and when it is acted on, so that a retention stored
	 * before the floor was raised is not purged on.
	 *
	 * @param  retentionInDays the number of days errands are kept.
	 * @return                 true if the retention is long enough to be acted on.
	 */
	public boolean permitsRetentionInDays(final int retentionInDays) {
		return retentionInDays >= minimumRetentionInDays();
	}

	/**
	 * The shortest retention, in days, a namespace may set today: the number of days back to the same date
	 * {@link #minimumAge()} ago, and never less than one.
	 * <p>
	 * Worked out from the current date, so that the floor lands on the same date of the year regardless of leap years.
	 * For two years it is 731 days while a 29 February falls inside them, and 730 days otherwise.
	 *
	 * @return the least number of days a namespace may keep its errands.
	 */
	public int minimumRetentionInDays() {
		final var today = LocalDate.now(systemDefault());
		return (int) Math.max(1, DAYS.between(today.minus(minimumAge), today));
	}
}
