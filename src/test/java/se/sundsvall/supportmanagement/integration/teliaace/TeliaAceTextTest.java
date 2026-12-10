package se.sundsvall.supportmanagement.integration.teliaace;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.supportmanagement.integration.teliaace.TeliaAceText.MAX_SUBJECT_LENGTH;
import static se.sundsvall.supportmanagement.integration.teliaace.TeliaAceText.sanitizeSubject;
import static se.sundsvall.supportmanagement.integration.teliaace.TeliaAceText.truncate;

class TeliaAceTextTest {

	private static final String EMOJI = "😀";

	@Test
	void sanitizeSubject_keepsAnOrdinarySubject() {
		assertThat(sanitizeSubject("Fråga om bygglov")).isEqualTo("Fråga om bygglov");
	}

	@Test
	void sanitizeSubject_replacesControlCharactersAndCollapsesWhitespace() {
		assertThat(sanitizeSubject("\tSV:\r\n  Fråga om\u0000bygglov \u0007")).isEqualTo("SV: Fråga om bygglov");
	}

	@Test
	void sanitizeSubject_keepsNonControlCharacters() {
		assertThat(sanitizeSubject("<Fråga> & \"svar\" " + EMOJI)).isEqualTo("<Fråga> & \"svar\" " + EMOJI);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {
		" ", "\r\n\t", "\u0000"
	})
	void sanitizeSubject_returnsNullWhenNothingButWhitespaceIsLeft(final String subject) {
		assertThat(sanitizeSubject(subject)).isNull();
	}

	@Test
	void sanitizeSubject_truncatesToMaxSubjectLength() {
		assertThat(sanitizeSubject("a".repeat(MAX_SUBJECT_LENGTH + 1))).isEqualTo("a".repeat(MAX_SUBJECT_LENGTH));
	}

	@Test
	void sanitizeSubject_truncatesAfterCollapsingWhitespace() {
		final var subject = "a\r\n\r\n" + "b".repeat(MAX_SUBJECT_LENGTH - 2);

		assertThat(sanitizeSubject(subject)).isEqualTo("a " + "b".repeat(MAX_SUBJECT_LENGTH - 2));
	}

	@Test
	void truncate_leavesAShortEnoughTextAsItIs() {
		assertThat(truncate("abc", 3)).isEqualTo("abc");
		assertThat(truncate(null, 3)).isNull();
	}

	@Test
	void truncate_doesNotSplitASurrogatePair() {
		// The emoji is two chars, so a cut at 3 would leave only its first half
		assertThat(truncate("ab" + EMOJI, 3)).isEqualTo("ab");
		assertThat(truncate("ab" + EMOJI + "c", 4)).isEqualTo("ab" + EMOJI);
	}

	@Test
	void truncate_stripsWhitespaceLeftAtTheCut() {
		assertThat(truncate("ab cd", 3)).isEqualTo("ab");
	}

	@Test
	void truncate_withNoRoomLeft_returnsEmpty() {
		assertThat(truncate("abc", 0)).isEmpty();
		assertThat(truncate("abc", -1)).isEmpty();
	}
}
