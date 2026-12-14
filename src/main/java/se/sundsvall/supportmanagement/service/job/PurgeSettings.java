package se.sundsvall.supportmanagement.service.job;

import java.time.OffsetDateTime;

/**
 * What a purge run is to do, settled from the retention of its namespace when the run is started.
 *
 * @param olderThan      errands last touched before this point in time are the ones the run removes.
 * @param stopStartingAt point in time from which the run starts no further errands, leaving them to the next run.
 */
public record PurgeSettings(OffsetDateTime olderThan, OffsetDateTime stopStartingAt) {
}
