package se.sundsvall.supportmanagement.api;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.supportmanagement.api.model.errand.Errand;
import se.sundsvall.supportmanagement.api.model.errand.NamespacedErrand;
import se.sundsvall.supportmanagement.model.enums.MyErrandsRelation;
import se.sundsvall.supportmanagement.service.MyErrandsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;

@ResourceTest
class MyErrandsResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PATH = "/{municipalityId}/errands/mine";

	@Autowired
	private MyErrandsService serviceMock;

	@Autowired
	private WebTestClient webTestClient;

	@ParameterizedTest
	@EnumSource(MyErrandsRelation.class)
	void findMyErrands(final MyErrandsRelation relation) {
		final var pageable = PageRequest.of(1, 50);
		final var errands = List.of(NamespacedErrand.create()
			.withNamespace("MY_NAMESPACE")
			.withNamespaceDisplayName("My namespace")
			.withErrand(Errand.create().withId("b82bd8ac-1507-4d9a-958d-369261eecc15").withErrandNumber("KC-26120001")));
		when(serviceMock.findMyErrands(eq(MUNICIPALITY_ID), eq(relation), isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(errands, pageable, 51));

		webTestClient.get()
			.uri(builder -> builder.path(PATH).queryParam("relation", relation.getValue()).queryParam("page", 1).queryParam("size", 50).build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody()
			// The errand is written beside its namespace, as the page of a namespace writes it
			.jsonPath("$.content[0].namespace").isEqualTo("MY_NAMESPACE")
			.jsonPath("$.content[0].namespaceDisplayName").isEqualTo("My namespace")
			.jsonPath("$.content[0].id").isEqualTo("b82bd8ac-1507-4d9a-958d-369261eecc15")
			.jsonPath("$.content[0].errandNumber").isEqualTo("KC-26120001")
			.jsonPath("$.content[0].errand").doesNotExist()
			.jsonPath("$.totalElements").isEqualTo(51);

		verify(serviceMock).findMyErrands(eq(MUNICIPALITY_ID), eq(relation), isNull(), eq(pageable));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"ASSIGNED", "mine", " "
	})
	void findMyErrandsWithARelationThatIsNoneOfThem(final String relation) {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH).queryParam("relation", relation).build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult().getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message)
			.containsExactly(tuple("findMyErrands.relation", "must be one of assigned, group or reported"));
		verifyNoInteractions(serviceMock);
	}

	@Test
	void findMyErrandsWithoutARelation() {
		webTestClient.get()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON);

		verifyNoInteractions(serviceMock);
	}

	@Test
	void findMyErrandsWithAMunicipalityThatIsNone() {
		webTestClient.get()
			.uri(builder -> builder.path(PATH).queryParam("relation", "assigned").build(Map.of("municipalityId", "not-a-municipality")))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON);

		verifyNoInteractions(serviceMock);
	}
}
