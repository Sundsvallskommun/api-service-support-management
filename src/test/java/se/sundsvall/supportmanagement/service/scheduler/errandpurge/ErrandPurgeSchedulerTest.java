package se.sundsvall.supportmanagement.service.scheduler.errandpurge;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.dept44.scheduling.health.Dept44HealthUtility;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ErrandPurgeSchedulerTest {

	private static final String JOB_NAME = "purge_errands";

	@Mock
	private ErrandPurgeWorker errandPurgeWorkerMock;

	@Mock
	private Dept44HealthUtility healthUtilityMock;

	private ErrandPurgeScheduler scheduler;

	@BeforeEach
	void setUp() {
		scheduler = new ErrandPurgeScheduler(errandPurgeWorkerMock, healthUtilityMock, JOB_NAME);
	}

	@Test
	void purgeErrands() {
		when(errandPurgeWorkerMock.purgeErrands(JOB_NAME)).thenReturn(Optional.empty());

		scheduler.purgeErrands();

		verify(errandPurgeWorkerMock).purgeErrands(JOB_NAME);
		verifyNoMoreInteractions(errandPurgeWorkerMock);
		verifyNoInteractions(healthUtilityMock);
	}

	@Test
	void purgeErrandsWhenANamespaceDidNotComplete() {
		final var account = "Purging errands did not complete in namespace NAMESPACE for municipality 2281 (a purge is already running)";
		when(errandPurgeWorkerMock.purgeErrands(JOB_NAME)).thenReturn(Optional.of(account));

		scheduler.purgeErrands();

		verify(errandPurgeWorkerMock).purgeErrands(JOB_NAME);
		verify(healthUtilityMock).setHealthIndicatorUnhealthy(JOB_NAME, account);
		verifyNoMoreInteractions(errandPurgeWorkerMock, healthUtilityMock);
	}
}
