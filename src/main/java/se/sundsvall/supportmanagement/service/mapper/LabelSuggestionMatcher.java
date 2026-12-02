package se.sundsvall.supportmanagement.service.mapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.similarity.LevenshteinDistance;
import se.sundsvall.supportmanagement.api.model.handover.LabelCandidate;
import se.sundsvall.supportmanagement.api.model.handover.MatchReason;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;

import static java.util.Collections.emptyList;
import static java.util.Comparator.comparingInt;
import static java.util.Comparator.nullsLast;
import static java.util.Locale.ROOT;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.toMap;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.BEST_EFFORT;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.RESOURCE_PATH_MATCH;

/**
 * Suggests a target label for a source label when an errand is handed over to another namespace.
 *
 * <p>
 * The two namespaces are compared within a root each, given by the client: the source label and the target labels are
 * compared on their resource paths <em>relative to</em> their root, so the roots, which differ between namespaces, add
 * nothing to the comparison. Without a root, the whole resource path is compared.
 * </p>
 *
 * <p>
 * Every candidate is ranked on the Levenshtein distance between its relative path and that of the source, the nearest
 * first. When the nearest is an exact match it is suggested with {@link MatchReason#RESOURCE_PATH_MATCH}; otherwise
 * nothing is suggested and the {@value #MAX_BEST_EFFORT_CANDIDATES} nearest candidates are returned with
 * {@link MatchReason#BEST_EFFORT}.
 * </p>
 *
 * <p>
 * Comparisons are case-insensitive. The outcome does not depend on the order of the candidates.
 * </p>
 */
public final class LabelSuggestionMatcher {

	static final int MAX_BEST_EFFORT_CANDIDATES = 5;

	// Mirrors MetadataLabelEntity#RESOURCE_PATH_SEPARATOR: resource paths are built as "root/child/grandchild"
	private static final String RESOURCE_PATH_SEPARATOR = "/";

	private static final LevenshteinDistance LEVENSHTEIN_DISTANCE = LevenshteinDistance.getDefaultInstance();

	// Orders resource paths hierarchically: segment by segment and case-insensitively, so a parent path always precedes its
	// children and a child never sorts after an unrelated sibling (a plain lexicographic sort would allow that, since the
	// separator '/' interleaves with other characters). Paths that are unset sort last.
	static final Comparator<String> RESOURCE_PATH_COMPARATOR = nullsLast(LabelSuggestionMatcher::compareResourcePathsHierarchically);

	private LabelSuggestionMatcher() {}

	/**
	 * The resource path of the label relative to the root, lowercased: the part below the root, without the separator
	 * between them. Without a root, the whole path of the label. {@code null} when the label has no path, or does not lie
	 * below the root; the root itself does not lie below itself.
	 */
	public static String toRelativePath(final MetadataLabelEntity label, final String root) {
		final var path = ofNullable(label).map(MetadataLabelEntity::getResourcePath).filter(StringUtils::isNotBlank).map(p -> p.toLowerCase(ROOT)).orElse(null);
		if (path == null || isBlank(root)) {
			return path;
		}

		final var prefix = root.toLowerCase(ROOT) + RESOURCE_PATH_SEPARATOR;
		return path.startsWith(prefix) && path.length() > prefix.length() ? path.substring(prefix.length()) : null;
	}

	/**
	 * Whether none of the given labels lies below the label in the tree, that is has a resource path starting with that of
	 * the label. A label without a path counts as a leaf.
	 */
	public static boolean isLeafAmong(final MetadataLabelEntity label, final List<MetadataLabelEntity> labels) {
		return ofNullable(label)
			.map(MetadataLabelEntity::getResourcePath)
			.filter(StringUtils::isNotBlank)
			.map(path -> path.toLowerCase(ROOT) + RESOURCE_PATH_SEPARATOR)
			.map(prefix -> ofNullable(labels).orElse(emptyList()).stream()
				.map(MetadataLabelEntity::getResourcePath)
				.filter(StringUtils::isNotBlank)
				.noneMatch(path -> path.toLowerCase(ROOT).startsWith(prefix)))
			.orElse(true);
	}

	/**
	 * Indexes the labels of a namespace on their resource path, lowercased. Labels without a path are left out; should a
	 * path occur more than once, the first label is kept.
	 */
	public static Map<String, MetadataLabelEntity> toLabelsByPath(final List<MetadataLabelEntity> labels) {
		return ofNullable(labels).orElse(emptyList()).stream()
			.filter(label -> isNotBlank(label.getResourcePath()))
			.collect(toMap(label -> label.getResourcePath().toLowerCase(ROOT), label -> label, (first, _) -> first, LinkedHashMap::new));
	}

	/**
	 * The display names of the label and its ancestors, from the root down to the label itself, looked up in the labels of
	 * its namespace. An ancestor that is not found is left out.
	 */
	public static List<String> toDisplayNameChain(final MetadataLabelEntity label, final Map<String, MetadataLabelEntity> labelsByPath) {
		final var result = new ArrayList<String>();
		if (label == null) {
			return result;
		}

		final var safeLabelsByPath = ofNullable(labelsByPath).orElse(Map.of());
		final var segments = ofNullable(label.getResourcePath()).map(path -> path.split(RESOURCE_PATH_SEPARATOR)).orElse(new String[0]);
		final var prefix = new StringBuilder();
		for (var i = 0; i < segments.length - 1; i++) {
			if (i > 0) {
				prefix.append(RESOURCE_PATH_SEPARATOR);
			}
			prefix.append(segments[i]);
			ofNullable(safeLabelsByPath.get(prefix.toString().toLowerCase(ROOT))).map(MetadataLabelEntity::getDisplayName).ifPresent(result::add);
		}
		result.add(label.getDisplayName());
		return result;
	}

	/**
	 * Matches the relative path of the source label against the target candidates.
	 *
	 * @param  sourceRelativePath the resource path of the source label relative to the source root, see
	 *                            {@link #toRelativePath}
	 * @param  candidates         the target labels below the target root, with their relative paths
	 * @return                    the suggestion, the reason for it and, for a best effort match, the nearest candidates
	 */
	public static LabelMatch match(final String sourceRelativePath, final List<MatchableCandidate> candidates) {
		if (isBlank(sourceRelativePath)) {
			return LabelMatch.none();
		}

		final var source = sourceRelativePath.toLowerCase(ROOT);
		final var ranked = ofNullable(candidates).orElse(emptyList()).stream()
			.filter(candidate -> isNotBlank(candidate.relativePath()))
			.map(candidate -> new ScoredCandidate(candidate.candidate(), LEVENSHTEIN_DISTANCE.apply(source, candidate.relativePath().toLowerCase(ROOT))))
			.sorted(comparingInt(ScoredCandidate::distance)
				.thenComparing(scored -> scored.candidate().getResourcePath(), RESOURCE_PATH_COMPARATOR))
			.toList();

		if (ranked.isEmpty()) {
			return LabelMatch.none();
		}
		if (ranked.getFirst().distance() == 0) {
			return new LabelMatch(ranked.getFirst().candidate().getId(), RESOURCE_PATH_MATCH, emptyList());
		}
		return new LabelMatch(null, BEST_EFFORT, ranked.stream()
			.limit(MAX_BEST_EFFORT_CANDIDATES)
			.map(ScoredCandidate::candidate)
			.toList());
	}

	/**
	 * Compares two non-null resource paths hierarchically: each path is split into its slash-separated segments and the
	 * segments are compared pairwise (case-insensitively). When one path is an ancestor prefix of the other, the shorter
	 * (the ancestor) sorts first. This keeps children grouped directly under their parent.
	 */
	private static int compareResourcePathsHierarchically(final String left, final String right) {
		final var leftSegments = left.split(RESOURCE_PATH_SEPARATOR, -1);
		final var rightSegments = right.split(RESOURCE_PATH_SEPARATOR, -1);
		final var sharedDepth = Math.min(leftSegments.length, rightSegments.length);

		for (var i = 0; i < sharedDepth; i++) {
			final var segmentComparison = leftSegments[i].compareToIgnoreCase(rightSegments[i]);
			if (segmentComparison != 0) {
				return segmentComparison;
			}
		}
		return Integer.compare(leftSegments.length, rightSegments.length);
	}

	/**
	 * A target label offered as a candidate, together with its resource path relative to the target root.
	 */
	public record MatchableCandidate(LabelCandidate candidate, String relativePath) {
	}

	/**
	 * The outcome of a match: the suggested target label id (null unless the reason is
	 * {@link MatchReason#RESOURCE_PATH_MATCH}), the reason (null when there was no candidate to match) and the nearest
	 * candidates (empty unless the reason is {@link MatchReason#BEST_EFFORT}).
	 */
	public record LabelMatch(String suggestedTargetId, MatchReason reason, List<LabelCandidate> candidates) {

		static LabelMatch none() {
			return new LabelMatch(null, null, emptyList());
		}
	}

	private record ScoredCandidate(LabelCandidate candidate, int distance) {
	}
}
