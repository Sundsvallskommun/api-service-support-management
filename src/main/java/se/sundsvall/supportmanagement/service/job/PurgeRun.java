package se.sundsvall.supportmanagement.service.job;

/**
 * A purge run on its way to the thread that carries it out.
 * <p>
 * Everything the run needs to know is settled when it is started: which job it reports against, where it walks, what
 * started it and what it was told to do.
 *
 * @param jobId          id of the job the run reports its progress against.
 * @param namespace      namespace to purge within.
 * @param municipalityId id of the municipality to purge within.
 * @param startedBy      what started the run.
 * @param settings       what the run was told to do.
 */
public record PurgeRun(String jobId, String namespace, String municipalityId, String startedBy, PurgeSettings settings) {
}
