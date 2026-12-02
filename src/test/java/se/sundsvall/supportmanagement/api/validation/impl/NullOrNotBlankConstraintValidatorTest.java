package se.sundsvall.supportmanagement.api.validation.impl;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class NullOrNotBlankConstraintValidatorTest {

	private final NullOrNotBlankConstraintValidator validator = new NullOrNotBlankConstraintValidator();

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"PHONE_CALL", " PHONE_CALL ", "PHONE\nCALL", "PHONE_CALL\n"
	})
	void nullOrAStringWithContentIsValid(final String value) {
		assertThat(validator.isValid(value, null)).isTrue();
	}

	/**
	 * Blank as {@link String#isBlank()} judges it: besides ASCII whitespace, Unicode space separators such as the em
	 * space and the information separators U+001C to U+001F.
	 */
	@ParameterizedTest
	@ValueSource(strings = {
		"", " ", "\t\n\r", " ", "　", "\u001F"
	})
	void blankIsNotValid(final String value) {
		assertThat(validator.isValid(value, null)).isFalse();
	}
}
