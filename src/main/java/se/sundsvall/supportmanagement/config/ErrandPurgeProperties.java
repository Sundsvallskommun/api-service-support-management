package se.sundsvall.supportmanagement.config;

import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import static java.time.ZoneId.systemDefault;

/**
 * Settings for the nightly retention purge. How long errands are kept is set per namespace, as errandRetentionInDays
 * in its configuration.
 *
 * @param minimumAge             floor for how short the retention of a namespace may be set, guarding against a
 *                               mistyped value emptying a namespace. Subtracted as a calendar amount, so that the floor
 *                               lands on the same date of the year regardless of leap years.
 * @param batchSize              errands read per batch. Each errand is still removed in a transaction of its own.
 * @param maxErrandsPerNamespace highest number of errands a nightly run handles in each namespace. What remains is left
 *                               to the runs that follow, so that a namespace with a backlog is worked off over several
 *                               nights rather than holding the run for hours.
 * @param progressInterval       how long a run may go without writing to its job before it reports from inside the
 *                               batch it is on. The check is made after every errand, so a slow batch still writes to
 *                               its job often enough not to be taken as abandoned by
 *                               {@link JobProperties#staleAfter()}.
 */
@ConfigurationProperties(prefix = "errand.purge")
public record ErrandPurgeProperties(

	@DefaultValue("P2Y") Period minimumAge,

	@DefaultValue("250") int batchSize,

	@DefaultValue("1000") int maxErrandsPerNamespace,

	@DefaultValue("PT1M") Duration progressInterval) {

	/**
	 * Whether a namespace may keep its errands for the sent in number of days: at least one day, and no shorter than
	 * {@link #minimumAge()}. Asked both when the retention is set and when it is acted on, so that a retention stored
	 * before the floor was raised is not purged on.
	 * <p>
	 * Compared as dates rather than as a number of days, so that the floor lands on the same date of the year regardless of
	 * leap years.
	 *
	 * @param  retentionInDays the number of days errands are kept.
	 * @return                 true if the retention is long enough to be acted on.
	 */
	public boolean permitsRetentionInDays(final int retentionInDays) {
		final var today = LocalDate.now(systemDefault());
		return retentionInDays >= 1 && !today.minusDays(retentionInDays).isAfter(today.minus(minimumAge));
	}
}
