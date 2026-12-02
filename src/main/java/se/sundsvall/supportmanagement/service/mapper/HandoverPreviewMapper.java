package se.sundsvall.supportmanagement.service.mapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import se.sundsvall.supportmanagement.api.model.errand.Priority;
import se.sundsvall.supportmanagement.api.model.handover.ClassificationMapping;
import se.sundsvall.supportmanagement.api.model.handover.ClassificationOption;
import se.sundsvall.supportmanagement.api.model.handover.ContactReasonMapping;
import se.sundsvall.supportmanagement.api.model.handover.DirectlyCopyable;
import se.sundsvall.supportmanagement.api.model.handover.LabelCandidate;
import se.sundsvall.supportmanagement.api.model.handover.LabelMapping;
import se.sundsvall.supportmanagement.api.model.handover.LabelMappingGroup;
import se.sundsvall.supportmanagement.api.model.handover.MatchReason;
import se.sundsvall.supportmanagement.api.model.handover.MetadataOption;
import se.sundsvall.supportmanagement.api.model.handover.NotCopyable;
import se.sundsvall.supportmanagement.api.model.handover.SourceHandling;
import se.sundsvall.supportmanagement.api.model.handover.StatusMapping;
import se.sundsvall.supportmanagement.integration.db.model.CategoryEntity;
import se.sundsvall.supportmanagement.integration.db.model.ContactReasonEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandLabelEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.integration.db.model.StatusEntity;
import se.sundsvall.supportmanagement.integration.db.model.TypeEntity;
import se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.MatchableCandidate;

import static java.util.Collections.emptyList;
import static java.util.Collections.emptyMap;
import static java.util.Comparator.comparing;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.toMap;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.DISPLAY_NAME_EXACT;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.NAME_EXACT;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.RESOURCE_PATH_COMPARATOR;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.isLeafAmong;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toDisplayNameChain;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toLabelsByPath;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toRelativePath;

/**
 * Pure (side-effect free) mappers building the parts of a
 * {@link se.sundsvall.supportmanagement.api.model.handover.HandoverPreview}.
 *
 * <p>
 * This mapper projects the source errand values and the candidate lists read from the target namespace.
 * </p>
 */
public class HandoverPreviewMapper {

	private HandoverPreviewMapper() {}

	// =================================================================
	// Directly copyable fields
	// =================================================================

	public static DirectlyCopyable toDirectlyCopyable(final ErrandEntity errand) {
		return ofNullable(errand)
			.map(e -> DirectlyCopyable.create()
				.withTitle(e.getTitle())
				.withPriority(ofNullable(e.getPriority()).map(Priority::valueOf).orElse(null))
				.withStakeholderCount(size(e.getStakeholders()))
				.withExternalTagCount(size(e.getExternalTags()))
				.withAttachmentCount(size(e.getAttachments())))
			.orElse(null);
	}

	// =================================================================
	// Candidate lists (selectable options in the target namespace)
	// =================================================================
	//
	// Deprecated target metadata is excluded everywhere: a handover creates a new errand in the target namespace, so a
	// deprecated status/category/type/label/contactReason is not a valid destination and must neither be offered as a
	// candidate nor auto-suggested.

	public static List<MetadataOption> toStatusCandidates(final List<StatusEntity> statuses) {
		return ofNullable(statuses).orElse(emptyList()).stream()
			.filter(not(StatusEntity::isDeprecated))
			.map(status -> MetadataOption.create()
				.withName(status.getName())
				.withDisplayName(status.getDisplayName()))
			.toList();
	}

	/**
	 * Builds the source handling section: the non-deprecated statuses configured in the <em>source</em> namespace,
	 * selectable when choosing how the source errand is handled (the {@code sourceHandling} part of the actual handover
	 * request). These are
	 * options of the source namespace, not of the target.
	 */
	public static SourceHandling toSourceHandling(final List<StatusEntity> sourceStatuses) {
		return SourceHandling.create().withStatusCandidates(toStatusCandidates(sourceStatuses));
	}

	/**
	 * Maps each non-deprecated target category name to the names of its non-deprecated types, in the order of the given
	 * categories. Should a category name occur more than once, the first one is kept.
	 */
	public static Map<String, List<String>> toClassificationCandidates(final List<CategoryEntity> categories) {
		return ofNullable(categories).orElse(emptyList()).stream()
			.filter(not(CategoryEntity::isDeprecated))
			.collect(toMap(
				CategoryEntity::getName,
				category -> ofNullable(category.getTypes()).orElse(emptyList()).stream()
					.filter(not(TypeEntity::isDeprecated))
					.map(TypeEntity::getName)
					.toList(),
				(first, _) -> first,
				LinkedHashMap::new));
	}

	/**
	 * Projects the non-deprecated labels of a namespace to label candidates, in the order given. The display name chain of
	 * each candidate is looked up among the given labels.
	 */
	public static List<LabelCandidate> toLabelCandidates(final List<MetadataLabelEntity> labels) {
		final var labelsByPath = toLabelsByPath(labels);
		return ofNullable(labels).orElse(emptyList()).stream()
			.filter(not(MetadataLabelEntity::isDeprecated))
			.map(label -> toLabelCandidate(label, labelsByPath))
			.toList();
	}

	private static LabelCandidate toLabelCandidate(final MetadataLabelEntity label, final Map<String, MetadataLabelEntity> labelsByPath) {
		return LabelCandidate.create()
			.withId(label.getId())
			.withDisplayName(label.getDisplayName())
			.withResourcePath(label.getResourcePath())
			.withDisplayNameChain(toDisplayNameChain(label, labelsByPath));
	}

	// =================================================================
	// Mapping suggestions (source value + candidates + auto-suggested target)
	// =================================================================

	/**
	 * Builds the status mapping with an auto-suggested target following the priority order: exact match on the technical
	 * name, then a case-insensitive exact match on the display name. The suggestion (and its {@link MatchReason}) is left
	 * {@code null} when
	 * the source errand has no status or no candidate matches.
	 */
	public static StatusMapping toStatusMapping(final ErrandEntity errand, final String sourceDisplayName, final List<MetadataOption> candidates) {
		final var source = ofNullable(errand.getStatus())
			.map(name -> MetadataOption.create().withName(name).withDisplayName(sourceDisplayName))
			.orElse(null);
		final var safeCandidates = ofNullable(candidates).orElse(emptyList());
		final var match = matchStatus(source, safeCandidates);

		return StatusMapping.create()
			.withSource(source)
			.withSuggestedTarget(match.map(m -> m.value().getName()).orElse(null))
			.withMatchReason(match.map(Match::reason).orElse(null))
			.withCandidates(safeCandidates);
	}

	/**
	 * Builds the classification mapping with an auto-suggested category/type. The category is matched by exact technical
	 * name, and the type only by exact name <em>within</em> the matched category. There is no display-name matching.
	 * {@code suggestedType}
	 * stays {@code null} when the category did not match.
	 */
	public static ClassificationMapping toClassificationMapping(final ErrandEntity errand, final Map<String, List<String>> candidates) {
		final var source = (errand.getCategory() == null && errand.getType() == null) ? null
			: ClassificationOption.create().withCategory(errand.getCategory()).withType(errand.getType());
		final var safeCandidates = ofNullable(candidates).orElse(emptyMap());

		final var suggestedCategory = ofNullable(source)
			.map(ClassificationOption::getCategory)
			.filter(safeCandidates::containsKey)
			.orElse(null);
		final var suggestedType = ofNullable(suggestedCategory)
			.map(safeCandidates::get)
			.flatMap(types -> ofNullable(source.getType()).filter(types::contains))
			.orElse(null);

		return ClassificationMapping.create()
			.withSource(source)
			.withSuggestedCategory(suggestedCategory)
			.withSuggestedType(suggestedType)
			.withCandidates(safeCandidates);
	}

	/**
	 * Builds the label mapping section: the shared candidate pool (every non-deprecated target label, always present) plus
	 * one mapping per leaf among the labels of the errand below the source root. A leaf is a label with no other label of
	 * the errand below
	 * it: its ancestors need no mapping of their own, since the errand created by the handover is given the ancestors of
	 * every label it is set with. Labels of the errand outside the source root are left out. The pool is present even when
	 * the source errand
	 * has no labels.
	 *
	 * <p>
	 * Each mapping's auto-suggested target is matched by {@link LabelSuggestionMatcher} against the non-deprecated target
	 * labels below the target root, on their resource paths relative to the roots: an exact match is suggested with
	 * {@link MatchReason#RESOURCE_PATH_MATCH}; otherwise nothing is suggested and the nearest candidates by edit distance
	 * are returned with {@link MatchReason#BEST_EFFORT}. A root left out stands for the whole namespace, and the paths of
	 * that side are then compared both whole and without their top element, so that namespaces with a root, without one or
	 * with different roots can still match.
	 * </p>
	 *
	 * <p>
	 * Both the candidate pool and the mappings are ordered by resource path, segment by segment and case-insensitively,
	 * with unset paths last, whatever order the labels are given in.
	 * </p>
	 *
	 * @param  errand          the source errand
	 * @param  targetLabels    the labels of the target namespace
	 * @param  sourceLabelRoot the resource path of the root of the source labels to map, or null for the whole namespace
	 * @param  targetLabelRoot the resource path of the root of the target labels to match, or null for the whole namespace
	 * @return                 the candidate pool and the mappings
	 */
	public static LabelMappingGroup toLabelMappingGroup(final ErrandEntity errand, final List<MetadataLabelEntity> targetLabels, final String sourceLabelRoot, final String targetLabelRoot) {
		final var targetLabelsByPath = toLabelsByPath(targetLabels);

		final var sortedCandidates = toLabelCandidates(targetLabels).stream()
			.sorted(comparing(LabelCandidate::getResourcePath, RESOURCE_PATH_COMPARATOR))
			.toList();

		final var matchableCandidates = ofNullable(targetLabels).orElse(emptyList()).stream()
			.filter(not(MetadataLabelEntity::isDeprecated))
			.map(label -> new MatchableCandidate(toLabelCandidate(label, targetLabelsByPath), toRelativePath(label, targetLabelRoot)))
			.filter(candidate -> candidate.relativePath() != null)
			.toList();

		final var labelsBelowRoot = ofNullable(errand.getLabels()).orElse(emptyList()).stream()
			.filter(label -> toRelativePath(label.getMetadataLabel(), sourceLabelRoot) != null)
			.toList();
		final var metadataLabelsBelowRoot = labelsBelowRoot.stream()
			.map(ErrandLabelEmbeddable::getMetadataLabel)
			.toList();

		final var mappings = labelsBelowRoot.stream()
			.filter(label -> isLeafAmong(label.getMetadataLabel(), metadataLabelsBelowRoot))
			.map(label -> toLabelMapping(label, toRelativePath(label.getMetadataLabel(), sourceLabelRoot), isNotBlank(sourceLabelRoot), matchableCandidates, isNotBlank(targetLabelRoot)))
			.sorted(comparing(LabelMapping::getSourceResourcePath, RESOURCE_PATH_COMPARATOR))
			.toList();

		return LabelMappingGroup.create()
			.withCandidates(sortedCandidates)
			.withMappings(mappings);
	}

	/**
	 * Maps a label of the errand that lies below the source root, and so has a metadata label, to its mapping suggestion.
	 */
	private static LabelMapping toLabelMapping(final ErrandLabelEmbeddable label, final String sourceRelativePath, final boolean sourceRootGiven, final List<MatchableCandidate> matchableCandidates,
		final boolean targetRootGiven) {
		final var source = label.getMetadataLabel();
		final var match = LabelSuggestionMatcher.match(sourceRelativePath, sourceRootGiven, matchableCandidates, targetRootGiven);

		return LabelMapping.create()
			.withSourceId(label.getMetadataLabelId())
			.withSourceDisplayName(source.getDisplayName())
			.withSourceResourcePath(source.getResourcePath())
			.withSuggestedTargetId(match.suggestedTargetId())
			.withMatchReason(match.reason())
			.withMatchCandidates(match.candidates());
	}

	/**
	 * Builds the contact reason mapping with an auto-suggested target. The {@code reason} is matched first (exact, then
	 * case-insensitive); only if it does not match any target is the secondary {@code displayName} tried
	 * (case-insensitive). The suggestion
	 * is always the {@code reason} of the target, in the casing of the target. Deprecated target contact reasons are
	 * excluded.
	 */
	public static ContactReasonMapping toContactReasonMapping(final ErrandEntity errand, final List<ContactReasonEntity> targetContactReasons) {
		final var activeTargets = activeContactReasons(targetContactReasons);
		final var source = errand.getContactReason();

		return ContactReasonMapping.create()
			.withSource(ofNullable(source).map(ContactReasonEntity::getReason).orElse(null))
			.withSuggested(matchContactReason(source, activeTargets))
			.withCandidates(activeTargets.stream().map(ContactReasonEntity::getReason).toList());
	}

	private static List<ContactReasonEntity> activeContactReasons(final List<ContactReasonEntity> contactReasons) {
		return ofNullable(contactReasons).orElse(emptyList()).stream()
			.filter(not(ContactReasonEntity::isDeprecated))
			.toList();
	}

	// =================================================================
	// Matching logic (auto-suggestion rules in descending priority)
	// =================================================================

	private static Optional<Match<MetadataOption>> matchStatus(final MetadataOption source, final List<MetadataOption> candidates) {
		return ofNullable(source).flatMap(s -> firstMatch(candidates,
			candidate -> isNotBlank(s.getName()) && s.getName().equals(candidate.getName()), NAME_EXACT)
			.or(() -> firstMatch(candidates,
				candidate -> isNotBlank(s.getDisplayName()) && s.getDisplayName().equalsIgnoreCase(candidate.getDisplayName()), DISPLAY_NAME_EXACT)));
	}

	private static String matchContactReason(final ContactReasonEntity source, final List<ContactReasonEntity> targets) {
		return ofNullable(source)
			.flatMap(s -> firstReason(targets, t -> isNotBlank(s.getReason()) && s.getReason().equals(t.getReason()))
				.or(() -> firstReason(targets, t -> isNotBlank(s.getReason()) && s.getReason().equalsIgnoreCase(t.getReason())))
				.or(() -> firstReason(targets, t -> isNotBlank(s.getDisplayName()) && s.getDisplayName().equalsIgnoreCase(t.getDisplayName()))))
			.orElse(null);
	}

	private static Optional<String> firstReason(final List<ContactReasonEntity> targets, final Predicate<ContactReasonEntity> predicate) {
		return targets.stream().filter(predicate).findFirst().map(ContactReasonEntity::getReason);
	}

	/**
	 * Returns the first candidate satisfying {@code predicate} paired with the supplied {@link MatchReason}, or
	 * {@link Optional#empty()} if none matches.
	 */
	private static <T> Optional<Match<T>> firstMatch(final List<T> candidates, final Predicate<T> predicate, final MatchReason reason) {
		return candidates.stream().filter(predicate).findFirst().map(candidate -> new Match<>(candidate, reason));
	}

	/**
	 * A matched target candidate together with the reason it was suggested.
	 */
	private record Match<T>(T value, MatchReason reason) {
	}

	// =================================================================
	// Fields that can not be carried over to another namespace
	// =================================================================

	public static List<NotCopyable> toNotCopyable() {
		return List.of(
			NotCopyable.create().withField("phases").withReason("Phase history is source-specific"),
			NotCopyable.create().withField("activePhaseId").withReason("Phase IDs differ per namespace"));
	}

	private static int size(final List<?> list) {
		return ofNullable(list).map(List::size).orElse(0);
	}
}
