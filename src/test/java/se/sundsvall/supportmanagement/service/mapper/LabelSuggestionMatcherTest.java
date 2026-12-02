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
		final var result = match("access/keycard", List.of(
			candidate("t-key", "ROOT/ACCESS/KEY", "access/key"),
			candidate("t-keycard", "ROOT/ACCESS/KEYCARD", "ACCESS/KEYCARD")));

		assertThat(result.suggestedTargetId()).isEqualTo("t-keycard");
		assertThat(result.reason()).isEqualTo(RESOURCE_PATH_MATCH);
		assertThat(result.candidates()).isEmpty();
	}

	// =================================================================
	// Best effort
	// =================================================================

	@Test
	void matchBestEffortRanksTheNearestFirstAndSuggestsNothing() {
		// Distances from faktura/annat: faktura/anna 1, faktura/ann 2, faktura 6
		final var result = match("faktura/annat", List.of(
			candidate("t-faktura", "FAKTURA", "faktura"),
			candidate("t-ann", "FAKTURA/ANN", "faktura/ann"),
			candidate("t-anna", "FAKTURA/ANNA", "faktura/anna")));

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

		final var result = match("abc", candidates);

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
		final var result = match("c/annat", candidates);
		reverse(candidates);

		assertThat(match("c/annat", candidates)).isEqualTo(result);
		assertThat(result.candidates()).extracting(LabelCandidate::getId).containsExactly("t-a", "t-b", "t-faktura");
	}

	// =================================================================
	// No match
	// =================================================================

	@Test
	void matchWithoutCandidates() {
		final var result = match("faktura/annat", List.of(new MatchableCandidate(LabelCandidate.create().withId("t-root"), null)));

		assertThat(result.suggestedTargetId()).isNull();
		assertThat(result.reason()).isNull();
		assertThat(result.candidates()).isEmpty();
	}

	@Test
	void matchWithEmptyOrNullInput() {
		final var candidates = List.of(candidate("t-faktura", "FAKTURA", "faktura"));

		assertThat(match(null, candidates).reason()).isNull();
		assertThat(match("", candidates).reason()).isNull();
		assertThat(match("faktura", null).reason()).isNull();
		assertThat(match("faktura", List.of()).candidates()).isEmpty();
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
