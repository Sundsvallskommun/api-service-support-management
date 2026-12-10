package se.sundsvall.supportmanagement.config;

import java.time.Duration;
import java.time.Period;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static java.time.LocalDate.now;
import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.DAYS;
import static org.assertj.core.api.Assertions.assertThat;

class ErrandPurgePropertiesTest {

	private static ErrandPurgeProperties properties(final String minimumAge) {
		return new ErrandPurgeProperties(Period.parse(minimumAge), 250, Duration.ofHours(3), Duration.ofMinutes(1));
	}

	private static int daysOf(final Period period) {
		final var today = now(systemDefault());
		return (int) DAYS.between(today.minus(period), today);
	}

	@Test
	void permitsARetentionLongerThanTheMinimumAge() {
		assertThat(properties("P2Y").permitsRetentionInDays(daysOf(Period.ofYears(3)))).isTrue();
	}

	@Test
	void permitsARetentionExactlyAtTheMinimumAge() {
		assertThat(properties("P2Y").permitsRetentionInDays(daysOf(Period.ofYears(2)))).isTrue();
	}

	@Test
	void refusesARetentionADayShorterThanTheMinimumAge() {
		assertThat(properties("P2Y").permitsRetentionInDays(daysOf(Period.ofYears(2)) - 1)).isFalse();
	}

	@ParameterizedTest
	@ValueSource(ints = {
		-1, 0
	})
	void refusesARetentionBelowOneDayEvenWithoutAMinimumAge(final int retentionInDays) {
		assertThat(properties("P0D").permitsRetentionInDays(retentionInDays)).isFalse();
	}

	@Test
	void minimumRetentionInDaysIsTheNumberOfDaysBackToTheSameDate() {
		// 730 or 731 for two years, depending on whether a 29 February falls inside them
		assertThat(properties("P2Y").minimumRetentionInDays())
			.isEqualTo(daysOf(Period.ofYears(2)))
			.isBetween(730, 731);
	}

	@Test
	void minimumRetentionInDaysIsNeverBelowOneDay() {
		assertThat(properties("P0D").minimumRetentionInDays()).isOne();
	}

	@Test
	void permitsASingleDayWithoutAMinimumAge() {
		assertThat(properties("P0D").permitsRetentionInDays(1)).isTrue();
	}
}
