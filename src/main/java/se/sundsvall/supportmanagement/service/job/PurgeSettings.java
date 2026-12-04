package se.sundsvall.supportmanagement.service.job;

import java.time.OffsetDateTime;

/**
 * What a purge run is to do, settled from the retention of its namespace when the run is started.
 *
 * @param olderThan  errands last touched before this point in time are the ones the run removes.
 * @param maxErrands highest number of errands the run may handle, or null for a run without a limit.
 */
public record PurgeSettings(OffsetDateTime olderThan, Integer maxErrands) {
}
