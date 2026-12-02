package se.sundsvall.supportmanagement.service.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import se.sundsvall.supportmanagement.api.model.handover.LabelCandidate;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.MatchableCandidate;

import static java.util.Collections.reverse;
import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.BEST_EFFORT;
import static se.sundsvall.supportmanagement.api.model.handover.MatchReason.RESOURCE_PATH_MATCH;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.MAX_BEST_EFFORT_CANDIDATES;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.isLeafAmong;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.match;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toDisplayNameChain;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toLabelsByPath;
import static se.sundsvall.supportmanagement.service.mapper.LabelSuggestionMatcher.toRelativePath;

class LabelSuggestionMatcherTest {

	// =================================================================
	// Exact match
	// =================================================================

	@Test
	void matchExactIsSuggestedWithoutCandidates() {
		final var result = match("access/keycard", true, List.of(
			candidate("t-key", "ROOT/ACCESS/KEY", "access/key"),
			candidate("t-keycard", "ROOT/ACCESS/KEYCARD", "ACCESS/KEYCARD")), true);

		assertThat(result.suggestedTargetId()).isEqualTo("t-keycard");
		assertThat(result.reason()).isEqualTo(RESOURCE_PATH_MATCH);
		assertThat(result.candidates()).isEmpty();
	}

	// =================================================================
	// Without roots: each path whole and without its top element
	// =================================================================

	@ParameterizedTest(name = "{0} against {1}")
	@MethodSource("matchWithoutRootsArguments")
	void matchWithoutRoots(final String sourcePath, final String targetPath, final boolean exact) {
		final var result = match(sourcePath, false, List.of(candidate("t-1", targetPath, targetPath)), false);

		assertThat(result.reason()).isEqualTo(exact ? RESOURCE_PATH_MATCH : BEST_EFFORT);
		assertThat(result.suggestedTargetId()).isEqualTo(exact ? "t-1" : null);
	}

	private static Stream<Arguments> matchWithoutRootsArguments() {
		return Stream.of(
			// Different roots: both without their top element
			Arguments.of("KC/BEHORIGHET/NYCKELKORT", "ROOT/BEHORIGHET/NYCKELKORT", true),
			// A root on the target side only
			Arguments.of("CATEGORY-1/TYPE-1", "ROOT-HANDOVER/CATEGORY-1/TYPE-1", true),
			// A root on the source side only
			Arguments.of("ROOT/FAKTURA/ANNAT", "faktura/annat", true),
			// No root on either side
			Arguments.of("FAKTURA/ANNAT", "FAKTURA/ANNAT", true),
			// Without their top elements only the type is left on both sides, which is not enough
			Arguments.of("FAKTURA/ANNAT", "EKONOMI/ANNAT", false),
			Arguments.of("FAKTURA", "EKONOMI", false));
	}

	@Test
	void matchWithARootOnOneSideDropsTheTopElementOnTheOtherOnly() {
		// The source is relative to its given root; the target has no root, so ROOT is dropped from it
		final var candidates = List.of(candidate("t-1", "ROOT/BEHORIGHET/NYCKELKORT", "ROOT/BEHORIGHET/NYCKELKORT"));

		assertThat(match("behorighet/nyckelkort", true, candidates, false).suggestedTargetId()).isEqualTo("t-1");
		// With a root given on the target side too, its path is taken as it is
		assertThat(match("behorighet/nyckelkort", true, candidates, true).reason()).isEqualTo(BEST_EFFORT);
	}

	@Test
	void matchWithSeveralExactCandidatesSuggestsNothing() {
		// FAKTURA/ANNAT matches FAKTURA/ANNAT whole and X/FAKTURA/ANNAT without its top element
		final var result = match("FAKTURA/ANNAT", false, List.of(
			candidate("t-1", "FAKTURA/ANNAT", "FAKTURA/ANNAT"),
			candidate("t-2", "X/FAKTURA/ANNAT", "X/FAKTURA/ANNAT")), false);

		assertThat(result.suggestedTargetId()).isNull();
		assertThat(result.reason()).isEqualTo(BEST_EFFORT);
		assertThat(result.candidates()).extracting(LabelCandidate::getId).containsExactly("t-1", "t-2");
	}

	// =================================================================
	// Best effort
	// =================================================================

	@Test
	void matchBestEffortRanksTheNearestFirstAndSuggestsNothing() {
		// Distances from faktura/annat: faktura/anna 1, faktura/ann 2, faktura 6
		final var result = match("faktura/annat", true, List.of(
			candidate("t-faktura", "FAKTURA", "faktura"),
			candidate("t-ann", "FAKTURA/ANN", "faktura/ann"),
			candidate("t-anna", "FAKTURA/ANNA", "faktura/anna")), true);

		assertThat(result.suggestedTargetId()).isNull();
		assertThat(result.reason()).isEqualTo(BEST_EFFORT);
		assertThat(result.candidates()).extracting(LabelCandidate::getId).containsExactly("t-anna", "t-ann", "t-faktura");
	}

	@Test
	void matchBestEffortReturnsAtMostFiveCandidatesOrderedByPathOnEqualDistance() {
		// Every candidate is two edits from the source; of equally near candidates the first by resource path come first
		final var candidates = new ArrayList<>(IntStream.rangeClosed(1, 7)
			.mapToObj(i -> candidate("t-" + i, "ABC/" + i, "abc/" + i))
			.toList());
		reverse(candidates);

		final var result = match("abc", true, candidates, true);

		assertThat(result.candidates()).hasSize(MAX_BEST_EFFORT_CANDIDATES)
			.extracting(LabelCandidate::getId)
			.containsExactly("t-1", "t-2", "t-3", "t-4", "t-5");
	}

	@Test
	void matchIsIndependentOfTheOrderOfTheCandidates() {
		final var candidates = new ArrayList<>(List.of(
			candidate("t-b", "B/ANNAT", "b/annat"),
			candidate("t-a", "A/ANNAT", "a/annat"),
			candidate("t-faktura", "FAKTURA", "faktura")));
		final var result = match("c/annat", true, candidates, true);
		reverse(candidates);

		assertThat(match("c/annat", true, candidates, true)).isEqualTo(result);
		assertThat(result.candidates()).extracting(LabelCandidate::getId).containsExactly("t-a", "t-b", "t-faktura");
	}

	// =================================================================
	// No match
	// =================================================================

	@Test
	void matchWithoutCandidates() {
		final var result = match("faktura/annat", true, List.of(new MatchableCandidate(LabelCandidate.create().withId("t-root"), null)), true);

		assertThat(result.suggestedTargetId()).isNull();
		assertThat(result.reason()).isNull();
		assertThat(result.candidates()).isEmpty();
	}

	@Test
	void matchWithEmptyOrNullInput() {
		final var candidates = List.of(candidate("t-faktura", "FAKTURA", "faktura"));

		assertThat(match(null, true, candidates, true).reason()).isNull();
		assertThat(match("", true, candidates, true).reason()).isNull();
		assertThat(match("faktura", true, null, true).reason()).isNull();
		assertThat(match("faktura", true, List.of(), true).candidates()).isEmpty();
	}

	// =================================================================
	// Relative path, leaves and display name chain
	// =================================================================

	@ParameterizedTest
	@MethodSource("toRelativePathArguments")
	void toRelativePathStripsTheRoot(final MetadataLabelEntity label, final String root, final String expected) {
		assertThat(toRelativePath(label, root)).isEqualTo(expected);
	}

	private static Stream<Arguments> toRelativePathArguments() {
		return Stream.of(
			Arguments.of(label("l", "Etikett", "ROOT/ACCESS/KEYCARD"), "root", "access/keycard"),
			Arguments.of(label("l", "Etikett", "ROOT/ACCESS/KEYCARD"), "ROOT/ACCESS", "keycard"),
			// The root does not lie below itself
			Arguments.of(label("l", "Etikett", "ROOT"), "ROOT", null),
			// ROOTS starts like ROOT but does not lie below it
			Arguments.of(label("l", "Etikett", "ROOTS/ACCESS"), "ROOT", null),
			Arguments.of(label("l", "Etikett", "OTHER/ACCESS"), "ROOT", null),
			// Without a root the whole path is compared
			Arguments.of(label("l", "Etikett", "Root/Access"), null, "root/access"),
			Arguments.of(label("l", "Etikett", "Root/Access"), " ", "root/access"),
			Arguments.of(MetadataLabelEntity.create(), "ROOT", null),
			Arguments.of(MetadataLabelEntity.create(), null, null),
			Arguments.of(null, null, null));
	}

	@ParameterizedTest
	@MethodSource("isLeafAmongArguments")
	void isLeafAmongOnlyWithoutALabelBelow(final MetadataLabelEntity label, final List<MetadataLabelEntity> labels, final boolean expected) {
		assertThat(isLeafAmong(label, labels)).isEqualTo(expected);
	}

	private static Stream<Arguments> isLeafAmongArguments() {
		final var category = label("cat", "Faktura", "FAKTURA");
		final var type = label("type", "Annat", "FAKTURA/ANNAT");
		final var labels = List.of(category, type, label("sibling", "Fakturor", "FAKTURA2"));
		return Stream.of(
			Arguments.of(category, labels, false),
			Arguments.of(type, labels, true),
			// FAKTURA2 starts like FAKTURA but is not below it
			Arguments.of(category, List.of(category, label("sibling", "Fakturor", "FAKTURA2")), true),
			Arguments.of(category, List.of(category, label("type", "Annat", "faktura/annat")), false),
			Arguments.of(category, List.of(category, MetadataLabelEntity.create()), true),
			Arguments.of(category, null, true),
			Arguments.of(MetadataLabelEntity.create(), labels, true),
			Arguments.of(null, labels, true));
	}

	@Test
	void toDisplayNameChainIncludesEveryAncestor() {
		final var labels = List.of(
			label("root", "Rot", "ROOT"),
			label("cat", "Faktura", "ROOT/FAKTURA"),
			label("type", "Annat", "ROOT/FAKTURA/ANNAT"));

		assertThat(toDisplayNameChain(labels.getLast(), toLabelsByPath(labels))).containsExactly("Rot", "Faktura", "Annat");
	}

	@Test
	void toDisplayNameChainSkipsAncestorsThatAreNotFound() {
		final var leaf = label("type", "Annat", "ROOT/FAKTURA/ANNAT");

		assertThat(toDisplayNameChain(leaf, null)).containsExactly("Annat");
		assertThat(toDisplayNameChain(MetadataLabelEntity.create().withDisplayName("Utan sökväg"), null)).containsExactly("Utan sökväg");
		assertThat(toDisplayNameChain(null, null)).isEmpty();
	}

	@Test
	void toLabelsByPathSkipsLabelsWithoutPathAndKeepsTheFirstDuplicate() {
		final var first = label("first", "Först", "FAKTURA");
		final var duplicate = label("duplicate", "Dubblett", "faktura");

		final var result = toLabelsByPath(List.of(first, duplicate, MetadataLabelEntity.create().withId("no-path")));

		assertThat(result).containsOnlyKeys("faktura").containsEntry("faktura", first);
		assertThat(toLabelsByPath(null)).isEmpty();
	}

	// =================================================================
	// Helpers
	// =================================================================

	private static MetadataLabelEntity label(final String id, final String displayName, final String resourcePath) {
		return MetadataLabelEntity.create()
			.withId(id)
			.withDisplayName(displayName)
			.withResourceName(resourcePath.substring(resourcePath.lastIndexOf('/') + 1))
			.withResourcePath(resourcePath);
	}

	private static MatchableCandidate candidate(final String id, final String resourcePath, final String relativePath) {
		return new MatchableCandidate(LabelCandidate.create().withId(id).withResourcePath(resourcePath), relativePath);
	}
}
