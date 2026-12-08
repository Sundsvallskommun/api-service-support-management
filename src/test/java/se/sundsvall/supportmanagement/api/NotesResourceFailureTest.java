package se.sundsvall.supportmanagement.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.note.NoteParticipant;
import se.sundsvall.supportmanagement.service.NoteService;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA;

@ResourceTest
class NotesResourceFailureTest {

	private static final String PATH = "/{municipalityId}/{namespace}/errands/{errandId}/errand-notes";
	private static final String PATH_WITH_ID = PATH + "/{noteId}";
	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = randomUUID().toString();
	private static final String NOTE_ID = randomUUID().toString();
	private static final Map<String, String> PATH_VARIABLES = Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID, "noteId", NOTE_ID);
	private static final Map<String, String> INVALID_PATH_VARIABLES = Map.of("namespace", "invalid!", "municipalityId", "invalid", "errandId", "invalid", "noteId", "invalid", "attachmentId", "invalid");
	private static final String NAMESPACE_MESSAGE = "can only contain A-Z, a-z, 0-9, - and _";
	private static final String MUNICIPALITY_ID_MESSAGE = "not a valid municipality ID";
	private static final String UUID_MESSAGE = "not a valid UUID";

	@Autowired
	private WebTestClient webTestClient;

	@Autowired
	private NoteService serviceMock;

	private static Note validNote() {
		return Note.create()
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body");
	}

	private static List<NoteParticipant> participants(final int count) {
		return IntStream.range(0, count).mapToObj(i -> NoteParticipant.create().withName("name-" + i)).toList();
	}

	private ConstraintViolationProblem post(final Map<String, String> pathVariables, final Object body) {
		return webTestClient.post()
			.uri(builder -> builder.path(PATH).build(pathVariables))
			.contentType(APPLICATION_JSON)
			.bodyValue(body)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	private ConstraintViolationProblem patch(final Map<String, String> pathVariables, final Object body) {
		return webTestClient.patch()
			.uri(builder -> builder.path(PATH_WITH_ID).build(pathVariables))
			.contentType(APPLICATION_JSON)
			.bodyValue(body)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	private ConstraintViolationProblem find(final Map<String, Object> queryParameters) {
		return webTestClient.get()
			.uri(builder -> {
				queryParameters.forEach(builder::queryParam);
				return builder.path(PATH).build(PATH_VARIABLES);
			})
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	private static void assertViolations(final ConstraintViolationProblem problem, final Tuple... violations) {
		assertThat(problem).isNotNull();
		assertThat(problem.getTitle()).isEqualTo("Constraint Violation");
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(problem.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(violations);
	}

	@Test
	void createNoteWithInvalidPathVariables() {
		assertViolations(post(INVALID_PATH_VARIABLES, validNote()),
			tuple("createNote.namespace", NAMESPACE_MESSAGE),
			tuple("createNote.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("createNote.errandId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithoutBody() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithoutRequiredFields() {
		assertViolations(post(PATH_VARIABLES, Note.create()),
			tuple("role", "must not be blank"),
			tuple("subject", "must not be blank"),
			tuple("body", "must not be blank"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithBlankFields() {
		assertViolations(post(PATH_VARIABLES, Note.create().withRole(" ").withSubject(" ").withBody(" ")),
			tuple("role", "must not be blank"),
			tuple("subject", "must not be blank"),
			tuple("body", "must not be blank"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithOverlongFields() {
		assertViolations(post(PATH_VARIABLES, Note.create()
			.withRole("x".repeat(256))
			.withSubject("x".repeat(256))
			.withBody("body")
			.withCategory("x".repeat(256))),
			tuple("role", "size must be between 0 and 255"),
			tuple("subject", "size must be between 0 and 255"),
			tuple("category", "size must be between 0 and 255"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithInvalidParticipants() {
		final var participants = new ArrayList<>(Arrays.asList(
			NoteParticipant.create().withName(" "),
			NoteParticipant.create()
				.withName("x".repeat(256))
				.withOrganizationName("x".repeat(256))
				.withExternalIdType("x".repeat(129))
				.withExternalId("x".repeat(256))
				.withRole("x".repeat(256)),
			null));

		assertViolations(post(PATH_VARIABLES, validNote().withParticipants(participants)),
			tuple("participants[0].name", "must not be blank"),
			tuple("participants[1].name", "size must be between 0 and 255"),
			tuple("participants[1].organizationName", "size must be between 0 and 255"),
			tuple("participants[1].externalIdType", "size must be between 0 and 128"),
			tuple("participants[1].externalId", "size must be between 0 and 255"),
			tuple("participants[1].role", "size must be between 0 and 255"),
			tuple("participants[2]", "must not be null"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteWithMoreThanAHundredParticipants() {
		assertViolations(post(PATH_VARIABLES, validNote().withParticipants(participants(101))),
			tuple("participants", "size must be between 0 and 100"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void findNotesWithInvalidPathVariables() {
		final var problem = webTestClient.get()
			.uri(builder -> builder.path(PATH).build(INVALID_PATH_VARIABLES))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("findNotes.namespace", NAMESPACE_MESSAGE),
			tuple("findNotes.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("findNotes.errandId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void findNotesWithTooSmallPageAndLimit() {
		assertViolations(find(Map.of("page", 0, "limit", 0)),
			tuple("page", "must be greater than or equal to 1"),
			tuple("limit", "must be greater than or equal to 1"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void findNotesWithTooLargeLimit() {
		assertViolations(find(Map.of("limit", 1001)),
			tuple("limit", "must be less than or equal to 1000"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void readNoteWithInvalidPathVariables() {
		final var problem = webTestClient.get()
			.uri(builder -> builder.path(PATH_WITH_ID).build(INVALID_PATH_VARIABLES))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("readNote.namespace", NAMESPACE_MESSAGE),
			tuple("readNote.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("readNote.errandId", UUID_MESSAGE),
			tuple("readNote.noteId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void updateNoteWithInvalidPathVariables() {
		assertViolations(patch(INVALID_PATH_VARIABLES, Note.create()),
			tuple("updateNote.namespace", NAMESPACE_MESSAGE),
			tuple("updateNote.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("updateNote.errandId", UUID_MESSAGE),
			tuple("updateNote.noteId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void updateNoteWithoutBody() {
		webTestClient.patch()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(serviceMock);
	}

	/**
	 * A field may be left out of a patch, but not sent blank.
	 */
	@Test
	void updateNoteWithBlankFields() {
		assertViolations(patch(PATH_VARIABLES, Note.create().withRole(" ").withSubject("").withBody(" ")),
			tuple("role", "must not be blank"),
			tuple("subject", "must not be blank"),
			tuple("body", "must not be blank"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void updateNoteWithOverlongFields() {
		assertViolations(patch(PATH_VARIABLES, Note.create()
			.withRole("x".repeat(256))
			.withSubject("x".repeat(256))
			.withCategory("x".repeat(256))),
			tuple("role", "size must be between 0 and 255"),
			tuple("subject", "size must be between 0 and 255"),
			tuple("category", "size must be between 0 and 255"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void updateNoteWithInvalidParticipants() {
		final var participants = new ArrayList<>(Arrays.asList(
			NoteParticipant.create(),
			NoteParticipant.create().withName("name").withExternalIdType("x".repeat(129)),
			null));

		assertViolations(patch(PATH_VARIABLES, Note.create().withParticipants(participants)),
			tuple("participants[0].name", "must not be blank"),
			tuple("participants[1].externalIdType", "size must be between 0 and 128"),
			tuple("participants[2]", "must not be null"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void updateNoteWithMoreThanAHundredParticipants() {
		assertViolations(patch(PATH_VARIABLES, Note.create().withParticipants(participants(101))),
			tuple("participants", "size must be between 0 and 100"));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void deleteNoteWithInvalidPathVariables() {
		final var problem = webTestClient.delete()
			.uri(builder -> builder.path(PATH_WITH_ID).build(INVALID_PATH_VARIABLES))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("deleteNote.namespace", NAMESPACE_MESSAGE),
			tuple("deleteNote.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("deleteNote.errandId", UUID_MESSAGE),
			tuple("deleteNote.noteId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteAttachmentWithInvalidPathVariables() {
		final var body = new MultipartBodyBuilder();
		body.part("attachment", "content".getBytes()).filename("yttrande.txt");

		final var problem = webTestClient.post()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments").build(INVALID_PATH_VARIABLES))
			.contentType(MULTIPART_FORM_DATA)
			.body(BodyInserters.fromMultipartData(body.build()))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("createNoteAttachment.namespace", NAMESPACE_MESSAGE),
			tuple("createNoteAttachment.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("createNoteAttachment.errandId", UUID_MESSAGE),
			tuple("createNoteAttachment.noteId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void createNoteAttachmentWithoutTheFile() {
		final var body = new MultipartBodyBuilder();
		body.part("noSuchPart", "content");

		final var problem = webTestClient.post()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments").build(PATH_VARIABLES))
			.contentType(MULTIPART_FORM_DATA)
			.body(BodyInserters.fromMultipartData(body.build()))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(problem).isNotNull();
		assertThat(problem.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(problem.getDetail()).isEqualTo("Required part 'attachment' is not present.");

		verifyNoInteractions(serviceMock);
	}

	@Test
	void linkNoteAttachmentWithInvalidPathVariables() {
		final var problem = webTestClient.post()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments/{attachmentId}").build(INVALID_PATH_VARIABLES))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("linkNoteAttachment.namespace", NAMESPACE_MESSAGE),
			tuple("linkNoteAttachment.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("linkNoteAttachment.errandId", UUID_MESSAGE),
			tuple("linkNoteAttachment.noteId", UUID_MESSAGE),
			tuple("linkNoteAttachment.attachmentId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}

	@Test
	void unlinkNoteAttachmentWithInvalidPathVariables() {
		final var problem = webTestClient.delete()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments/{attachmentId}").build(INVALID_PATH_VARIABLES))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertViolations(problem,
			tuple("unlinkNoteAttachment.namespace", NAMESPACE_MESSAGE),
			tuple("unlinkNoteAttachment.municipalityId", MUNICIPALITY_ID_MESSAGE),
			tuple("unlinkNoteAttachment.errandId", UUID_MESSAGE),
			tuple("unlinkNoteAttachment.noteId", UUID_MESSAGE),
			tuple("unlinkNoteAttachment.attachmentId", UUID_MESSAGE));

		verifyNoInteractions(serviceMock);
	}
}
