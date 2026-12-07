package se.sundsvall.supportmanagement.api;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.supportmanagement.service.RevisionService;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;

@ResourceTest
class RevisionResourceFailuresTest {

	private static final String NAMESPACE = "namespace";

	private static final String MUNICIPALITY_ID = "2281";

	private static final String ERRANDS_PATH = "{municipalityId}/{namespace}/errands/{errandId}/revisions";

	private static final String ERRAND_NOTES_PATH = "{municipalityId}/{namespace}/errands/{errandId}/notes/{noteId}/revisions";

	private static final String STORED_NOTES_PATH = "{municipalityId}/{namespace}/errands/{errandId}/errand-notes/{noteId}/revisions";

	@Autowired
	private RevisionService revisionServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	// ==============================================================================================================
	// ERRAND REVISION FAILURE TESTS
	// ==============================================================================================================

	@Test
	void getErrandRevisionsByInvalidErrandId() {

		// Parameter values
		final var errandId = "invalid";

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandRevisions.errandId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandRevisionDifferencesByInvalidErrandId() {

		// Parameter values
		final var errandId = "invalid";

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("source", 0).queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandDiffByVersions.errandId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandRevisionDifferencesNoSourceParameter() {
		// Parameter values
		final var errandId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("target", 0)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Bad Request");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getDetail()).isEqualTo("Required parameter 'source' is not present.");

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandRevisionDifferencesNoTargetParameter() {
		// Parameter values
		final var errandId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("source", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Bad Request");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getDetail()).isEqualTo("Required parameter 'target' is not present.");

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandRevisionDifferencesNegativeValueInSource() {
		// Parameter values
		final var errandId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("source", -1).queryParam("target", 0)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandDiffByVersions.source", "must be between 0 and 2147483647"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandRevisionDifferencesNegativeValueInTarget() {
		// Parameter values
		final var errandId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("source", 0).queryParam("target", -1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandDiffByVersions.target", "must be between 0 and 2147483647"));

		verifyNoInteractions(revisionServiceMock);
	}

	// ==============================================================================================================
	// ERRAND NOTES REVISION FAILURE TESTS
	// ==============================================================================================================

	@Test
	void getErrandNoteRevisionsByInvalidErrandId() {

		// Parameter values
		final var errandId = "invalid";
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteRevisions.errandId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionsByInvalidNoteId() {

		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = "invalid";

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteRevisions.noteId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesByInvalidErrandId() {

		// Parameter values
		final var errandId = "invalid";
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", 0).queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteDiffByVersions.errandId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesByInvalidNoteId() {

		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = "invalid";

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", 0).queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteDiffByVersions.noteId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesNoSourceParameter() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Bad Request");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getDetail()).isEqualTo("Required parameter 'source' is not present.");

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesNoTargetParameter() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Bad Request");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getDetail()).isEqualTo("Required parameter 'target' is not present.");

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesNegativeValueInSource() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", -1).queryParam("target", 0)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteDiffByVersions.source", "must be between 0 and 2147483647"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getErrandNoteRevisionDifferencesNegativeValueInTarget() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", 0).queryParam("target", -1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getErrandNoteDiffByVersions.target", "must be between 0 and 2147483647"));

		verifyNoInteractions(revisionServiceMock);
	}

	// ==============================================================================================================
	// REVISIONS OF NOTES STORED IN SUPPORTMANAGEMENT, FAILURE TESTS
	// ==============================================================================================================

	@Test
	void getStoredNoteRevisionsByInvalidErrandId() {
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", "invalid", "noteId", randomUUID().toString())))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getStoredNoteRevisions.errandId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getStoredNoteRevisionsByInvalidNoteId() {
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", randomUUID().toString(), "noteId", "invalid")))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getStoredNoteRevisions.noteId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getStoredNoteRevisionDifferencesByInvalidNoteId() {
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH + "/difference").queryParam("source", 0).queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", randomUUID().toString(), "noteId", "invalid")))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getStoredNoteDiffByVersions.noteId", "not a valid UUID"));

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getStoredNoteRevisionDifferencesNoSourceParameter() {
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH + "/difference").queryParam("target", 1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", randomUUID().toString(), "noteId", randomUUID().toString())))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getDetail()).isEqualTo("Required parameter 'source' is not present.");

		verifyNoInteractions(revisionServiceMock);
	}

	@Test
	void getStoredNoteRevisionDifferencesNegativeValueInTarget() {
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH + "/difference").queryParam("source", 0).queryParam("target", -1)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", randomUUID().toString(), "noteId", randomUUID().toString())))
			.exchange()
			.expectStatus().isBadRequest()
			.expectHeader().contentType(APPLICATION_PROBLEM_JSON)
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getStoredNoteDiffByVersions.target", "must be between 0 and 2147483647"));

		verifyNoInteractions(revisionServiceMock);
	}
}
