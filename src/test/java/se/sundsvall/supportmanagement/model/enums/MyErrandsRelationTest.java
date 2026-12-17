package se.sundsvall.supportmanagement.model.enums;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.supportmanagement.model.enums.MyErrandsRelation.ASSIGNED;
import static se.sundsvall.supportmanagement.model.enums.MyErrandsRelation.GROUP;
import static se.sundsvall.supportmanagement.model.enums.MyErrandsRelation.REPORTED;

class MyErrandsRelationTest {

	@Test
	void enums() {
		assertThat(MyErrandsRelation.values()).containsExactly(ASSIGNED, GROUP, REPORTED);
	}

	@Test
	void fromValue() {
		assertThat(MyErrandsRelation.fromValue("assigned")).contains(ASSIGNED);
		assertThat(MyErrandsRelation.fromValue("group")).contains(GROUP);
		assertThat(MyErrandsRelation.fromValue("reported")).contains(REPORTED);
		assertThat(MyErrandsRelation.fromValue("ASSIGNED")).isEmpty();
		assertThat(MyErrandsRelation.fromValue(null)).isEmpty();
	}

	@Test
	void thePatternOfARequestNamesEveryValue() {
		assertThat(Arrays.stream(MyErrandsRelation.values()).map(MyErrandsRelation::getValue)).allMatch(value -> value.matches(MyErrandsRelation.VALUES_REGEXP));
		assertThat(MyErrandsRelation.VALUES_REGEXP.split("\\|")).hasSameSizeAs(MyErrandsRelation.values());
	}
}
