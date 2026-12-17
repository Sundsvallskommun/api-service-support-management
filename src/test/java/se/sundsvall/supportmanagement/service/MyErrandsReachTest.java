package se.sundsvall.supportmanagement.service;

import com.turkraft.springfilter.converter.FilterSpecificationConverter;
import com.turkraft.springfilter.parser.FilterParser;
import generated.se.sundsvall.accessmapper.Access;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.ApplicationTest;
import se.sundsvall.supportmanagement.api.model.config.AccessLevel;
import se.sundsvall.supportmanagement.api.model.config.FieldAccess;
import se.sundsvall.supportmanagement.api.model.config.LimitedReadAccess;
import se.sundsvall.supportmanagement.api.model.config.NamespaceConfig;
import se.sundsvall.supportmanagement.api.model.config.ReporterAccess;
import se.sundsvall.supportmanagement.api.model.config.ResourceAccess;
import se.sundsvall.supportmanagement.api.model.errand.NamespacedErrand;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.model.AccessLabelEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.MyErrandsRelation;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.access.AccessSnapshot;
import se.sundsvall.supportmanagement.service.config.NamespaceConfigService;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.R;
import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.RW;
import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.BEFORE_TEST_CLASS;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withId;

/**
 * What a caller reaches of their own errands, and what they can find out about them, asked of the database that
 * enforces it.
 */
@ApplicationTest
@Sql(scripts = {
	"/db/scripts/truncate.sql"
}, executionPhase = BEFORE_TEST_CLASS)
@Transactional
class MyErrandsReachTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String GUARDED = "GUARDED";
	private static final String OPEN = "OPEN";
	private static final String AD_ACCOUNT = "joe01doe";
	private static final MetadataLabelEntity LABEL = MetadataLabelEntity.create().withId("label-id-1");
	private static final MetadataLabelEntity OTHER_LABEL = MetadataLabelEntity.create().withId("label-id-2");

	@Autowired
	private ErrandsRepository errandsRepository;

	@Autowired
	private FilterSpecificationConverter filterSpecificationConverter;

	@Autowired
	private FilterParser filterParser;

	private AccessMapperService accessMapperServiceMock;
	private NamespaceConfigService namespaceConfigServiceMock;
	private AccessControlService accessControlService;
	private MyErrandsService service;

	@BeforeEach
	void setUp() {
		accessMapperServiceMock = mock(AccessMapperService.class);
		namespaceConfigServiceMock = mock(NamespaceConfigService.class);
		accessControlService = new AccessControlService(accessMapperServiceMock, namespaceConfigServiceMock, errandsRepository);
		service = new MyErrandsService(errandsRepository, namespaceConfigServiceMock, accessControlService, mock(ErrandProcessService.class), mock(LabelClassificationService.class), filterSpecificationConverter);
		Identifier.set(caller(false));
		when(accessMapperServiceMock.getAccessSnapshot(any(), any(), any())).thenReturn(snapshot(Set.of(), LR));
	}

	@AfterEach
	void tearDown() {
		Identifier.remove();
	}

	/**
	 * A reporter shown the title alone must not learn the priority by asking for the errands that have it: the answer is
	 * the same whether the priority asked for is the right one or not.
	 */
	@ParameterizedTest
	@ValueSource(strings = {
		"priority:'HIGH'", "priority:'LOW'", "not(priority:'LOW')", "title:'title' and priority:'HIGH'", "stakeholders.errandEntity.priority:'HIGH'", "previousStatus is null"
	})
	void aFilterOnAFieldThatIsWithheldFindsNothing(final String filter) {
		configure(guarded());
		persist(GUARDED, "HIGH");

		assertThat(find("title:'title'", Sort.unsorted()).getTotalElements()).isEqualTo(1);
		assertThat(find(filter, Sort.unsorted()).getTotalElements()).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"priority", "stakeholders.errandEntity.priority"
	})
	void aSortOnAFieldThatIsWithheldFindsNothing(final String property) {
		configure(guarded());
		persist(GUARDED, "HIGH");
		persist(GUARDED, "LOW");

		assertThat(find(null, Sort.by("title")).getTotalElements()).isEqualTo(2);
		assertThat(find(null, Sort.unsorted()).getTotalElements()).isEqualTo(2);
		assertThat(find(null, Sort.by(property)).getTotalElements()).isZero();
	}

	/** The errands of a namespace that withholds nothing are still found by the same request. */
	@Test
	void aFieldWithheldInOneNamespaceIsFilteredOnInAnother() {
		configure(guarded(), open(OPEN));
		persist(GUARDED, "HIGH");
		persist(OPEN, "HIGH");

		assertThat(find("priority:'HIGH'", Sort.by("priority"))).extracting(NamespacedErrand::getNamespace).containsExactly(OPEN);
	}

	static Stream<Arguments> combinations() {
		return Stream.of(Set.<MetadataLabelEntity>of(), Set.of(LABEL), Set.of(OTHER_LABEL), Set.of(LABEL, OTHER_LABEL))
			.flatMap(labels -> Stream.of(LR, R, RW).flatMap(grantedAt -> Stream.of(true, false).flatMap(reporter -> Stream.of("priority", "description", "title", "category", "contactReasonEntity.reason", "touched")
				.map(property -> Arguments.of(labels, grantedAt, reporter, property)))));
	}

	/**
	 * Whatever the caller holds, an errand may only be asked of a property when the answer shows the field.
	 */
	@ParameterizedTest(name = "labels={0} grantedAt={1} reporter={2} property={3}")
	@MethodSource("combinations")
	void noErrandIsAskedOfAFieldTheAnswerWouldLeaveOut(final Set<MetadataLabelEntity> labels, final Access.AccessLevelEnum grantedAt, final boolean reporter, final String property) {
		configure(guarded().withLimitedReadAccess(LimitedReadAccess.create().withFields(List.of(FieldAccess.create().withField(ErrandField.DESCRIPTION)))));
		when(accessMapperServiceMock.getAccessSnapshot(any(), any(), any())).thenReturn(snapshot(labels, grantedAt));
		final var errand = errandsRepository.saveAndFlush(errand(GUARDED, "HIGH").withReporterUserId(reporter ? AD_ACCOUNT : "someone01else"));

		final var asked = errandsRepository.exists(withId(errand.getId())
			.and(accessControlService.withAccessControl(GUARDED, MUNICIPALITY_ID, Identifier.get(), ProtectedResource.ERRAND, LR))
			.and(accessControlService.withReadable(GUARDED, MUNICIPALITY_ID, Identifier.get(), Set.of(property))));

		if (asked) {
			final var shown = accessControlService.roleBasedFieldResolver(GUARDED, MUNICIPALITY_ID, Identifier.get()).apply(errand);
			assertThat(shown == null || shown.containsKey(fieldOf(property))).isTrue();
		}
		// And what the labels cover at read is asked of anything
		if (labels.contains(LABEL) && grantedAt != LR) {
			assertThat(asked).isTrue();
		}
	}

	/** The database compares a namespace without regard to case, and so must what is looked up for it. */
	@Test
	void theDisplayNameIsFoundHoweverTheNamespaceIsSpelled() {
		configure(open("TEST"));
		persist("test", "HIGH");

		assertThat(find(null, Sort.unsorted())).extracting(NamespacedErrand::getNamespace, NamespacedErrand::getNamespaceDisplayName)
			.containsExactly(tuple("test", "Name of TEST"));
	}

	/**
	 * The rule is part of the query fetching the errand, so nothing decided before it can outlive a reassignment.
	 */
	@Test
	void aTokenCallerDoesNotReadAnErrandReassignedToSomeoneElse() {
		configure(open(OPEN));
		Identifier.set(caller(true));
		final var errand = errandsRepository.saveAndFlush(errand(OPEN, "HIGH").withReporterUserId("someone01else").withAssignedUserId(AD_ACCOUNT));

		assertThat(read(errand).getId()).isEqualTo(errand.getId());

		errandsRepository.saveAndFlush(errand.withAssignedUserId("other01user"));

		final var problem = assertThrows(ThrowableProblem.class, () -> read(errand));
		assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(problem.getDetail()).isEqualTo("An errand with id '%s' could not be found in namespace 'OPEN' for municipality with id '2281'".formatted(errand.getId()));
		assertThat(assertThrows(ThrowableProblem.class, () -> accessControlService.verifyExistingErrandAndAuthorization(OPEN, MUNICIPALITY_ID, errand.getId(), ProtectedResource.ERRAND, LR)).getStatus()).isEqualTo(NOT_FOUND);
	}

	@Test
	void aTokenCallerReadsAnErrandTheyReported() {
		configure(open(OPEN));
		Identifier.set(caller(true));
		final var errand = persist(OPEN, "HIGH");

		assertThat(read(errand).getId()).isEqualTo(errand.getId());
	}

	@Test
	void aTokenCallerThatIsNoAdAccountReadsNothing() {
		configure(open(OPEN));
		Identifier.set(Identifier.create().withType(Identifier.Type.PARTY_ID).withValue(AD_ACCOUNT).withVerified(true));
		final var errand = persist(OPEN, "HIGH");

		assertThat(assertThrows(ThrowableProblem.class, () -> read(errand)).getStatus()).isEqualTo(NOT_FOUND);
	}

	@Test
	void aCallerNamedInTheHeaderReadsAnyErrandOfAnOpenNamespaceAsBefore() {
		configure(open(OPEN));
		final var errand = errandsRepository.saveAndFlush(errand(OPEN, "HIGH").withReporterUserId("someone01else"));

		assertThat(read(errand).getId()).isEqualTo(errand.getId());
	}

	@Test
	void theRulesOfANamespaceWithAccessControlDecideForATokenCallerToo() {
		configure(guarded());
		Identifier.set(caller(true));
		final var errand = errandsRepository.saveAndFlush(errand(GUARDED, "HIGH").withReporterUserId("someone01else").withAssignedUserId(AD_ACCOUNT));

		// Assigned to the caller, which the rules of the namespace say nothing of
		assertThat(assertThrows(ThrowableProblem.class, () -> read(errand)).getStatus()).isEqualTo(FORBIDDEN);
	}

	private ErrandEntity read(final ErrandEntity errand) {
		return accessControlService.getErrand(errand.getNamespace(), MUNICIPALITY_ID, errand.getId(), false, ProtectedResource.ERRAND, LR);
	}

	private Page<NamespacedErrand> find(final String filter, final Sort sort) {
		return service.findMyErrands(MUNICIPALITY_ID, MyErrandsRelation.REPORTED, filter == null ? null : filterParser.parse(filter), PageRequest.of(0, 100, sort));
	}

	private void configure(final NamespaceConfig... configs) {
		when(namespaceConfigServiceMock.findAll(MUNICIPALITY_ID)).thenReturn(List.of(configs));
		for (final var config : configs) {
			when(namespaceConfigServiceMock.get(argThat(config.getNamespace()::equalsIgnoreCase), any())).thenReturn(config);
		}
	}

	private static NamespaceConfig open(final String namespace) {
		return NamespaceConfig.create().withNamespace(namespace).withDisplayName("Name of " + namespace).withAccessControl(false);
	}

	/** Reporters reach their errands, and are shown the title of them. */
	private static NamespaceConfig guarded() {
		return NamespaceConfig.create()
			.withNamespace(GUARDED)
			.withDisplayName("Name of " + GUARDED)
			.withAccessControl(true)
			.withReporterAccess(ReporterAccess.create()
				.withResources(List.of(ResourceAccess.create().withResource(ProtectedResource.ERRAND).withLevel(AccessLevel.R)))
				.withFields(List.of(FieldAccess.create().withField(ErrandField.TITLE))));
	}

	private ErrandEntity persist(final String namespace, final String priority) {
		return errandsRepository.saveAndFlush(errand(namespace, priority));
	}

	private static ErrandEntity errand(final String namespace, final String priority) {
		return ErrandEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(MUNICIPALITY_ID)
			.withErrandNumber("REACH-" + randomUUID())
			.withTitle("title")
			.withStatus("ONGOING")
			.withPriority(priority)
			.withReporterUserId(AD_ACCOUNT)
			.withAccessLabels(List.of(AccessLabelEmbeddable.create().withMetadataLabelId(LABEL.getId())));
	}

	private static ErrandField fieldOf(final String property) {
		return switch (property) {
			case "priority" -> ErrandField.PRIORITY;
			case "description" -> ErrandField.DESCRIPTION;
			case "title" -> ErrandField.TITLE;
			case "category" -> ErrandField.CLASSIFICATION;
			case "contactReasonEntity.reason" -> ErrandField.CONTACT_REASON;
			default -> ErrandField.TOUCHED;
		};
	}

	private static AccessSnapshot snapshot(final Set<MetadataLabelEntity> labels, final Access.AccessLevelEnum grantedAt) {
		return new AccessSnapshot(
			Map.of(
				LR, LR == grantedAt ? labels : Set.of(),
				R, R == grantedAt ? labels : Set.of(),
				RW, RW == grantedAt ? labels : Set.of()),
			Set.of(),
			Map.of());
	}

	private static Identifier caller(final boolean verified) {
		return Identifier.create().withType(Identifier.Type.AD_ACCOUNT).withValue(AD_ACCOUNT).withVerified(verified);
	}
}
