package se.sundsvall.supportmanagement.api.validation.impl;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import java.time.Duration;
import java.time.Period;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.supportmanagement.config.ErrandPurgeProperties;

import static java.time.LocalDate.now;
import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.DAYS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidErrandRetentionConstraintValidatorTest {

	@Mock
	private ConstraintValidatorContext constraintValidatorContextMock;

	@Mock
	private ConstraintViolationBuilder constraintViolationBuilderMock;

	private final ValidErrandRetentionConstraintValidator validator = validator("P2Y");

	private static ValidErrandRetentionConstraintValidator validator(final String minimumAge) {
		return new ValidErrandRetentionConstraintValidator(new ErrandPurgeProperties(Period.parse(minimumAge), 250, Duration.ofHours(3), Duration.ofMinutes(1)));
	}

	private static int daysOf(final Period period) {
		final var today = now(systemDefault());
		return (int) DAYS.between(today.minus(period), today);
	}

	@Test
	void retentionLongerThanMinimumAge() {
		assertThat(validator.isValid(daysOf(Period.ofYears(3)), constraintValidatorContextMock)).isTrue();

		verifyNoInteractions(constraintValidatorContextMock, constraintViolationBuilderMock);
	}

	@Test
	void retentionExactlyAtMinimumAge() {
		assertThat(validator.isValid(daysOf(Period.ofYears(2)), constraintValidatorContextMock)).isTrue();

		verifyNoInteractions(constraintValidatorContextMock, constraintViolationBuilderMock);
	}

	@Test
	void retentionADayShorterThanMinimumAge() {
		when(constraintValidatorContextMock.buildConstraintViolationWithTemplate(any())).thenReturn(constraintViolationBuilderMock);

		assertThat(validator.isValid(daysOf(Period.ofYears(2)) - 1, constraintValidatorContextMock)).isFalse();

		verify(constraintValidatorContextMock).disableDefaultConstraintViolation();
		verify(constraintValidatorContextMock).buildConstraintViolationWithTemplate("must be at least %d days (P2Y)".formatted(daysOf(Period.ofYears(2))));
		verify(constraintViolationBuilderMock).addConstraintViolation();
	}

	@ParameterizedTest
	@ValueSource(ints = {
		-1, 0
	})
	void retentionBelowOneIsRefusedEvenWithoutMinimumAge(final int retentionInDays) {
		final var noFloor = validator("P0D");
		when(constraintValidatorContextMock.buildConstraintViolationWithTemplate(any())).thenReturn(constraintViolationBuilderMock);

		assertThat(noFloor.isValid(retentionInDays, constraintValidatorContextMock)).isFalse();

		verify(constraintValidatorContextMock).buildConstraintViolationWithTemplate("must be at least 1 days (P0D)");
		verify(constraintViolationBuilderMock).addConstraintViolation();
	}

	@Test
	void configuredPeriodIsReflectedInTheMessage() {
		final var sixMonths = validator("P6M");
		when(constraintValidatorContextMock.buildConstraintViolationWithTemplate(any())).thenReturn(constraintViolationBuilderMock);

		assertThat(sixMonths.isValid(30, constraintValidatorContextMock)).isFalse();

		verify(constraintValidatorContextMock).buildConstraintViolationWithTemplate("must be at least %d days (P6M)".formatted(daysOf(Period.ofMonths(6))));
	}

	@Test
	void nullRetention() {
		assertThat(validator.isValid(null, constraintValidatorContextMock)).isTrue();

		verifyNoInteractions(constraintValidatorContextMock, constraintViolationBuilderMock);
	}
}
