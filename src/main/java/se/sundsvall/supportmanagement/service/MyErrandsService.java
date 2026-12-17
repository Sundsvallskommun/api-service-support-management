package se.sundsvall.supportmanagement.service;

import com.turkraft.springfilter.converter.FilterSpecificationConverter;
import com.turkraft.springfilter.parser.node.FilterNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.supportmanagement.api.model.config.NamespaceConfig;
import se.sundsvall.supportmanagement.api.model.errand.Errand;
import se.sundsvall.supportmanagement.api.model.errand.NamespacedErrand;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.model.enums.MyErrandsRelation;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.service.config.NamespaceConfigService;
import se.sundsvall.supportmanagement.service.model.ErrandEnrichment;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.LR;
import static java.util.Objects.isNull;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.groupingBy;
import static se.sundsvall.supportmanagement.service.access.ErrandAccessSpecifications.isAssignedTo;
import static se.sundsvall.supportmanagement.service.access.ErrandAccessSpecifications.isReportedBy;
import static se.sundsvall.supportmanagement.service.mapper.ErrandMapper.toErrandWithAccessControl;
import static se.sundsvall.supportmanagement.service.mapper.LabelClassificationMapper.applyClassificationDisplayNames;
import static se.sundsvall.supportmanagement.service.util.ErrandFilters.propertiesNamedBy;
import static se.sundsvall.supportmanagement.service.util.ErrandFilters.verifyFilterable;
import static se.sundsvall.supportmanagement.service.util.ErrandFilters.verifySortable;
import static se.sundsvall.supportmanagement.service.util.ServiceUtil.requireAdUser;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withDefaultDeleted;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withDefaultLifecycle;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withMunicipalityId;
import static se.sundsvall.supportmanagement.service.util.SpecificationBuilder.withNamespace;

/**
 * The errands of the caller, across every namespace of a municipality.
 * <p>
 * Every other listing is asked of one namespace, which a caller has to know and be let into. This one starts from the
 * person instead: the errands assigned to them, or reported by them, wherever they are. An errand is never shown for
 * the relation alone though. In a namespace that has turned access control on, the caller must also reach the errand
 * by the rules of that namespace, exactly as in its own listing, and is shown the fields those rules give them.
 */
@Service
public class MyErrandsService {

	static final String AD_ACCOUNT_REQUIRED = "The errands of a caller can only be read by an ad account";

	private static final String NAMESPACE_ATTRIBUTE = "namespace";

	// Stable from page to page, which a listing over several namespaces is not on its own
	private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("touched"), Sort.Order.asc("id"));

	private final ErrandsRepository repository;
	private final NamespaceConfigService namespaceConfigService;
	private final AccessControlService accessControlService;
	private final ErrandProcessService errandProcessService;
	private final LabelClassificationService labelClassificationService;
	private final FilterSpecificationConverter filterSpecificationConverter;

	public MyErrandsService(final ErrandsRepository repository, final NamespaceConfigService namespaceConfigService, final AccessControlService accessControlService,
		final ErrandProcessService errandProcessService, final LabelClassificationService labelClassificationService, final FilterSpecificationConverter filterSpecificationConverter) {
		this.repository = repository;
		this.namespaceConfigService = namespaceConfigService;
		this.accessControlService = accessControlService;
		this.errandProcessService = errandProcessService;
		this.labelClassificationService = labelClassificationService;
		this.filterSpecificationConverter = filterSpecificationConverter;
	}

	/**
	 * Reads the errands the caller has sent in relation to, in every namespace of the municipality that has a
	 * configuration.
	 * <p>
	 * Drafts and soft deleted errands are left out unless the filter names them, as in the listing of a namespace.
	 * <p>
	 * The group relation answers with nothing for now: which groups a person belongs to is not known here, so no errand
	 * can be said to wait in a queue of theirs.
	 *
	 * @param  municipalityId municipality id
	 * @param  relation       what ties the errands to the caller
	 * @param  filterNode     filter narrowing the errands further, or null
	 * @param  pageable       page to read, sorted by when the errands were last touched unless it says otherwise
	 * @return                the page of errands, each with the namespace it belongs to
	 */
	@Transactional(readOnly = true)
	public Page<NamespacedErrand> findMyErrands(final String municipalityId, final MyErrandsRelation relation, final FilterNode filterNode, final Pageable pageable) {
		verifyFilterable(filterNode);
		verifySortable(pageable);
		final var user = Identifier.get();
		final var adAccount = requireAdUser(AD_ACCOUNT_REQUIRED);
		final var sorted = pageable.getSort().isSorted() || pageable.isUnpaged() ? pageable : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), DEFAULT_SORT);

		final var configs = namespaceConfigService.findAll(municipalityId);
		if (MyErrandsRelation.GROUP == relation || configs.isEmpty()) {
			return Page.empty(sorted);
		}

		final Specification<ErrandEntity> filter = isNull(filterNode) ? null : filterSpecificationConverter.convert(filterNode);
		final var related = MyErrandsRelation.ASSIGNED == relation ? isAssignedTo(adAccount) : isReportedBy(adAccount);
		final var baseFilter = withMunicipalityId(municipalityId)
			.and(related)
			.and(withDefaultLifecycle(filter))
			.and(withDefaultDeleted(filter))
			.and(withinReach(configs, municipalityId, user, propertiesNamedBy(filterNode, pageable)));
		final var matches = repository.findAll(ofNullable(filter).map(baseFilter::and).orElse(baseFilter), sorted);

		// The database compares a namespace without regard to case, so an errand may spell its own in another
		final var displayNames = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
		configs.forEach(config -> displayNames.put(config.getNamespace(), config.getDisplayName()));
		final var mappers = mappersByNamespace(matches.getContent(), municipalityId, user);
		final var errands = matches.getContent().stream()
			.map(entity -> NamespacedErrand.create()
				.withNamespace(entity.getNamespace())
				.withNamespaceDisplayName(displayNames.get(entity.getNamespace()))
				.withErrand(mappers.get(entity.getNamespace()).apply(entity)))
			.toList();

		return new PageImpl<>(errands, sorted, matches.getTotalElements());
	}

	/**
	 * The errands the caller reaches, namespace by namespace: every errand of a namespace without access control, and
	 * those the rules of the namespace let them read where it is on. A namespace without a configuration is left out,
	 * since an errand of it could not be mapped.
	 * <p>
	 * An errand whose fields the caller is not shown in full is left out when the request filters or sorts on one of those
	 * withheld, since whether it is found, and where it is placed, would say what the field holds. The order of a request
	 * without a sort is the service's own and not counted among them: the caller has no say in it.
	 */
	private Specification<ErrandEntity> withinReach(final List<NamespaceConfig> configs, final String municipalityId, final Identifier user, final Set<String> named) {
		final var open = configs.stream()
			.filter(config -> !config.isAccessControl())
			.map(NamespaceConfig::getNamespace)
			.toList();

		final Specification<ErrandEntity> inOpenNamespace = (root, _, criteriaBuilder) -> open.isEmpty()
			? criteriaBuilder.disjunction()
			: root.get(NAMESPACE_ATTRIBUTE).in(open);

		return configs.stream()
			.filter(NamespaceConfig::isAccessControl)
			.map(NamespaceConfig::getNamespace)
			.map(namespace -> withNamespace(namespace).and(withinRules(namespace, municipalityId, user, named)))
			.reduce(inOpenNamespace, Specification::or);
	}

	private Specification<ErrandEntity> withinRules(final String namespace, final String municipalityId, final Identifier user, final Set<String> named) {
		final var reached = accessControlService.withAccessControl(namespace, municipalityId, user, ProtectedResource.ERRAND, LR);
		return named.isEmpty() ? reached : reached.and(accessControlService.withReadable(namespace, municipalityId, user, named));
	}

	/**
	 * How the errands of each namespace on the page are mapped: with the fields the caller may see there, the display
	 * names of the namespace and the processes of its errands, each read once per namespace.
	 */
	private Map<String, Function<ErrandEntity, Errand>> mappersByNamespace(final List<ErrandEntity> entities, final String municipalityId, final Identifier user) {
		final var mappers = new HashMap<String, Function<ErrandEntity, Errand>>();
		entities.stream()
			.collect(groupingBy(ErrandEntity::getNamespace))
			.forEach((namespace, errandsOfNamespace) -> {
				final var fieldResolver = accessControlService.roleBasedFieldResolver(namespace, municipalityId, user);
				final var classificationDisplayNames = labelClassificationService.getClassificationDisplayNames(namespace, municipalityId);
				final var enrichment = new ErrandEnrichment(errandProcessService.findLatestProcesses(namespace, municipalityId, errandsOfNamespace.stream()
					.map(ErrandEntity::getId)
					.toList()));
				mappers.put(namespace, entity -> applyClassificationDisplayNames(toErrandWithAccessControl(entity, fieldResolver, enrichment), classificationDisplayNames));
			});
		return mappers;
	}
}
