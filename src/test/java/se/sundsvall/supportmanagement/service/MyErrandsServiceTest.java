package se.sundsvall.supportmanagement.service;

import com.turkraft.springfilter.converter.FilterSpecificationConverter;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.api.model.config.NamespaceConfig;
import se.sundsvall.supportmanagement.api.model.errand.NamespacedErrand;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.model.enums.MyErrandsRelation;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.config.NamespaceConfigService;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.FORBIDDEN;

@ExtendWith(MockitoExtension.class)
class MyErrandsServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String OPEN_NAMESPACE = "OPEN";
	private static final String GUARDED_NAMESPACE = "GUARDED";
	private static final Identifier USER = Identifier.parse("joe01doe; type=adAccount");

	@Mock
	private ErrandsRepository repositoryMock;

	@Mock
	private NamespaceConfigService namespaceConfigServiceMock;

	@Mock
	private AccessControlService accessControlServiceMock;

	@Mock
	private ErrandProcessService errandProcessServiceMock;

	@Mock
	private LabelClassificationService labelClassificationServiceMock;

	@Mock
	private FilterSpecificationConverter filterSpecificationConverterMock;

	@Captor
	private ArgumentCaptor<Pageable> pageableCaptor;

	@InjectMocks
	private MyErrandsService service;

	@AfterEach
	void tearDown() {
		Identifier.remove();
	}

	@Test
	void theErrandsOfTheCallerAreReadAcrossNamespacesEachWithItsNamespace() {
		Identifier.set(USER);
		final var pageable = PageRequest.of(0, 100);
		final var open = errand("1", OPEN_NAMESPACE, "OPEN-26120001");
		final var guarded = errand("2", GUARDED_NAMESPACE, "GUARDED-26120001");
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(configs());
		when(accessControlServiceMock.withAccessControl(GUARDED_NAMESPACE, MUNICIPALITY_ID, USER, ProtectedResource.ERRAND, LR)).thenReturn(Specification.unrestricted());
		when(repositoryMock.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(guarded, open), pageable, 2));
		when(accessControlServiceMock.roleBasedFieldResolver(any(), eq(MUNICIPALITY_ID), eq(USER))).thenReturn(_ -> null);
		when(labelClassificationServiceMock.getClassificationDisplayNames(any(), eq(MUNICIPALITY_ID))).thenReturn(Map.of());
		when(errandProcessServiceMock.findLatestProcesses(any(), eq(MUNICIPALITY_ID), any())).thenReturn(Map.of());

		final var result = service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.ASSIGNED, null, pageable);

		assertThat(result.getTotalElements()).isEqualTo(2);
		assertThat(result.getContent()).extracting(NamespacedErrand::getNamespace, NamespacedErrand::getNamespaceDisplayName, errand -> errand.getErrand().getErrandNumber())
			.containsExactly(
				tuple(GUARDED_NAMESPACE, "Guarded", "GUARDED-26120001"),
				tuple(OPEN_NAMESPACE, "Open", "OPEN-26120001"));

		// The rules of a namespace are asked only where the namespace has any
		verify(accessControlServiceMock).withAccessControl(GUARDED_NAMESPACE, MUNICIPALITY_ID, USER, ProtectedResource.ERRAND, LR);
		verify(accessControlServiceMock, never()).withAccessControl(eq(OPEN_NAMESPACE), any(), any(), any(), any());
		// Each namespace on the page is mapped by its own rules
		verify(accessControlServiceMock).roleBasedFieldResolver(OPEN_NAMESPACE, MUNICIPALITY_ID, USER);
		verify(accessControlServiceMock).roleBasedFieldResolver(GUARDED_NAMESPACE, MUNICIPALITY_ID, USER);
		verify(errandProcessServiceMock).findLatestProcesses(OPEN_NAMESPACE, MUNICIPALITY_ID, List.of("1"));
		verify(errandProcessServiceMock).findLatestProcesses(GUARDED_NAMESPACE, MUNICIPALITY_ID, List.of("2"));
	}

	@Test
	void aPageWithoutASortIsSortedByWhenTheErrandsWereLastTouched() {
		Identifier.set(USER);
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(List.of(configs().getFirst()));
		when(repositoryMock.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

		service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.REPORTED, null, PageRequest.of(2, 10));

		verify(repositoryMock).findAll(any(Specification.class), pageableCaptor.capture());
		assertThat(pageableCaptor.getValue()).isEqualTo(PageRequest.of(2, 10, Sort.by(Sort.Order.desc("touched"), Sort.Order.asc("id"))));
	}

	@Test
	void aSortThatIsGivenIsKept() {
		Identifier.set(USER);
		final var pageable = PageRequest.of(0, 10, Sort.by("created"));
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(List.of(configs().getFirst()));
		when(repositoryMock.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

		service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.ASSIGNED, null, pageable);

		verify(repositoryMock).findAll(any(Specification.class), eq(pageable));
	}

	@Test
	void theGroupRelationAnswersWithNothing() {
		Identifier.set(USER);
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(configs());

		final var result = service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.GROUP, null, PageRequest.of(0, 100));

		assertThat(result).isEmpty();
		verifyNoInteractions(repositoryMock, accessControlServiceMock);
	}

	@Test
	void aMunicipalityWithoutNamespacesAnswersWithNothing() {
		Identifier.set(USER);
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(List.of());

		final var result = service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.ASSIGNED, null, PageRequest.of(0, 100));

		assertThat(result).isEmpty();
		verifyNoInteractions(repositoryMock, accessControlServiceMock);
	}

	@Test
	void aCallerThatIsNoAdAccountIsRefused() {
		Identifier.set(Identifier.parse("81471222-5798-11e9-ae24-57fa13b361e1; type=partyId"));
		final var pageable = PageRequest.of(0, 100);

		final var problem = assertThrows(ThrowableProblem.class, () -> service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.ASSIGNED, null, pageable));

		assertThat(problem.getStatus()).isEqualTo(FORBIDDEN);
		assertThat(problem.getDetail()).isEqualTo("The errands of a caller can only be read by an ad account");
		verifyNoInteractions(repositoryMock, namespaceConfigServiceMock, accessControlServiceMock);
	}

	private static List<NamespaceConfig> configs() {
		return List.of(
			NamespaceConfig.create().withNamespace(OPEN_NAMESPACE).withDisplayName("Open").withAccessControl(false),
			NamespaceConfig.create().withNamespace(GUARDED_NAMESPACE).withDisplayName("Guarded").withAccessControl(true));
	}

	private static ErrandEntity errand(final String id, final String namespace, final String errandNumber) {
		return ErrandEntity.create()
			.withId(id)
			.withNamespace(namespace)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withErrandNumber(errandNumber)
			.withStatus("ONGOING")
			.withPriority("MEDIUM")
			.withAssignedUserId("joe01doe")
			.withTouched(OffsetDateTime.parse("2026-12-01T10:00:00+01:00"));
	}
}
