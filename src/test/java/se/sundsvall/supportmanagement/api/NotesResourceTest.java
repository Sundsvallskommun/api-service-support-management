package se.sundsvall.supportmanagement.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.BodyInserters;
import se.sundsvall.supportmanagement.api.model.MetaData;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.model.note.FindNotesRequest;
import se.sundsvall.supportmanagement.api.model.note.FindNotesResponse;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.note.NoteParticipant;
import se.sundsvall.supportmanagement.service.NoteService;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.IF_MATCH;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA;

@ResourceTest
class NotesResourceTest {

	private static final String PATH = "/{municipalityId}/{namespace}/errands/{errandId}/errand-notes";
	private static final String PATH_WITH_ID = PATH + "/{noteId}";
	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = randomUUID().toString();
	private static final String NOTE_ID = randomUUID().toString();
	private static final String ATTACHMENT_ID = randomUUID().toString();
	private static final Map<String, String> PATH_VARIABLES = Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID, "noteId", NOTE_ID, "attachmentId", ATTACHMENT_ID);
	private static final int LONG_BODY_LENGTH = 100_000;

	@Autowired
	private WebTestClient webTestClient;

	@Autowired
	private NoteService serviceMock;

	private static Note validNote() {
		return Note.create()
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("subject")
			.withBody("body")
			.withCategory("PHONE_CALL")
			.withParticipants(List.of(NoteParticipant.create().withName("Kim Andersson").withExternalIdType("EMPLOYEE_ID").withExternalId("kim01and")));
	}

	@Test
	void createNote() {

		// Arrange
		final var note = validNote();
		when(serviceMock.createNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), any(Note.class))).thenReturn(NOTE_ID);

		// Act
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(note)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType("*/*")
			.expectBody().isEmpty();

		// Assert
		assertThat(response.getResponseHeaders().getLocation()).hasPath("/%s/%s/errands/%s/errand-notes/%s".formatted(MUNICIPALITY_ID, NAMESPACE, ERRAND_ID, NOTE_ID));
		verify(serviceMock).createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, note);
	}

	/**
	 * A note may hold as many as a hundred participants.
	 */
	@Test
	void createNoteWithAHundredParticipants() {

		// Arrange
		final var note = validNote().withParticipants(IntStream.range(0, 100).mapToObj(i -> NoteParticipant.create().withName("name-" + i)).toList());
		when(serviceMock.createNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), any(Note.class))).thenReturn(NOTE_ID);

		// Act & Assert
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(note)
			.exchange()
			.expectStatus().isCreated();

		verify(serviceMock).createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, note);
	}

	/**
	 * The text of a note has no upper bound on its length.
	 */
	@Test
	void createNoteWithLongBody() {

		// Arrange
		final var note = validNote().withBody("x".repeat(LONG_BODY_LENGTH));
		when(serviceMock.createNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), any(Note.class))).thenReturn(NOTE_ID);

		// Act & Assert
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(note)
			.exchange()
			.expectStatus().isCreated();

		verify(serviceMock).createNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, note);
	}

	@Test
	void findNotesWithDefaults() {

		// Arrange
		final var captor = ArgumentCaptor.forClass(FindNotesRequest.class);
		final var expected = FindNotesResponse.create().withMetaData(MetaData.create().withPage(1)).withNotes(List.of(Note.create().withId(NOTE_ID)));
		when(serviceMock.findNotes(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), any(FindNotesRequest.class))).thenReturn(expected);

		// Act
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(FindNotesResponse.class)
			.returnResult()
			.getResponseBody();

		// Assert
		assertThat(response).isEqualTo(expected);
		verify(serviceMock).findNotes(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), captor.capture());
		assertThat(captor.getValue()).isEqualTo(FindNotesRequest.create());
	}

	@Test
	void findNotesWithParameters() {

		// Arrange
		final var captor = ArgumentCaptor.forClass(FindNotesRequest.class);
		when(serviceMock.findNotes(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), any(FindNotesRequest.class))).thenReturn(FindNotesResponse.create());

		// Act
		webTestClient.get()
			.uri(builder -> builder.path(PATH)
				.queryParam("page", 3)
				.queryParam("limit", 1000)
				.queryParam("role", "FIRST_LINE_SUPPORT")
				.queryParam("category", "PHONE_CALL")
				.build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isOk();

		// Assert
		verify(serviceMock).findNotes(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), captor.capture());
		assertThat(captor.getValue()).isEqualTo(FindNotesRequest.create()
			.withPage(3)
			.withLimit(1000)
			.withRole("FIRST_LINE_SUPPORT")
			.withCategory("PHONE_CALL"));
	}

	@Test
	void readNote() {

		// Arrange
		final var note = validNote().withId(NOTE_ID).withCreatedBy("jo12doe").withVersion(0L);
		when(serviceMock.readNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID)).thenReturn(note);

		// Act
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectHeader().valueEquals("ETag", "\"0\"")
			.expectBody(Note.class)
			.returnResult()
			.getResponseBody();

		// Assert
		assertThat(response).isEqualTo(note);
		verify(serviceMock).readNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID);
	}

	@Test
	void updateNote() {

		// Arrange
		final var patch = Note.create().withSubject("new subject").withParticipants(List.of());
		when(serviceMock.updateNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(NOTE_ID), eq("\"2\""), any(Note.class)))
			.thenReturn(Note.create().withId(NOTE_ID).withSubject("new subject").withVersion(3L));

		// Act
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.header(IF_MATCH, "\"2\"")
			.contentType(APPLICATION_JSON)
			.bodyValue(patch)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().valueEquals("ETag", "\"3\"")
			.expectBody(Note.class)
			.returnResult()
			.getResponseBody();

		// Assert
		assertThat(response.getSubject()).isEqualTo("new subject");
		verify(serviceMock).updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, "\"2\"", patch);
	}

	/**
	 * A patch may replace the text of a note with one of any length.
	 */
	@Test
	void updateNoteWithLongBody() {

		// Arrange
		final var patch = Note.create().withBody("x".repeat(LONG_BODY_LENGTH));
		when(serviceMock.updateNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(NOTE_ID), eq("\"2\""), any(Note.class)))
			.thenReturn(Note.create().withId(NOTE_ID).withVersion(3L));

		// Act & Assert
		webTestClient.patch()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.header(IF_MATCH, "\"2\"")
			.contentType(APPLICATION_JSON)
			.bodyValue(patch)
			.exchange()
			.expectStatus().isOk();

		verify(serviceMock).updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, "\"2\"", patch);
	}

	/**
	 * A patch without If-Match that carries none of the fields a new note requires is accepted.
	 */
	@Test
	void updateNoteWithoutIfMatchOrFields() {

		// Arrange
		when(serviceMock.updateNote(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(NOTE_ID), isNull(), any(Note.class)))
			.thenReturn(Note.create().withId(NOTE_ID).withVersion(2L));

		// Act & Assert
		webTestClient.patch()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue("{}")
			.exchange()
			.expectStatus().isOk()
			.expectHeader().valueEquals("ETag", "\"2\"");

		verify(serviceMock).updateNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null, Note.create());
	}

	@Test
	void deleteNote() {

		// Act & Assert
		webTestClient.delete()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.header(IF_MATCH, "\"2\"")
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		verify(serviceMock).deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, "\"2\"");
	}

	@Test
	void deleteNoteWithoutIfMatch() {

		// Act & Assert
		webTestClient.delete()
			.uri(builder -> builder.path(PATH_WITH_ID).build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isNoContent();

		verify(serviceMock).deleteNote(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, null);
	}

	/**
	 * The file reaches the service whole, and the location names the attachment resource of the errand, where the file is
	 * read.
	 */
	@Test
	void createNoteAttachment() {

		// Arrange
		final var received = new AtomicReference<String>();
		when(serviceMock.createNoteAttachment(eq(NAMESPACE), eq(MUNICIPALITY_ID), eq(ERRAND_ID), eq(NOTE_ID), any(MultipartFile.class))).thenAnswer(invocation -> {
			final var file = invocation.<MultipartFile>getArgument(4);
			received.set(file.getOriginalFilename() + ":" + new String(file.getBytes(), UTF_8));
			return ATTACHMENT_ID;
		});
		final var body = new MultipartBodyBuilder();
		body.part("attachment", "content".getBytes(UTF_8)).filename("yttrande.txt");

		// Act
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments").build(PATH_VARIABLES))
			.contentType(MULTIPART_FORM_DATA)
			.body(BodyInserters.fromMultipartData(body.build()))
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType("*/*")
			.expectBody().isEmpty();

		// Assert
		assertThat(response.getResponseHeaders().getLocation()).hasPath("/%s/%s/errands/%s/attachments/%s".formatted(MUNICIPALITY_ID, NAMESPACE, ERRAND_ID, ATTACHMENT_ID));
		assertThat(received.get()).isEqualTo("yttrande.txt:content");
	}

	@Test
	void linkNoteAttachment() {

		// Arrange
		final var attachment = ErrandAttachment.create().withId(ATTACHMENT_ID).withFileName("yttrande.txt");
		when(serviceMock.linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID)).thenReturn(attachment);

		// Act
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments/{attachmentId}").build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(ErrandAttachment.class)
			.returnResult();

		// Assert
		assertThat(response.getResponseHeaders().getLocation()).hasPath("/%s/%s/errands/%s/attachments/%s".formatted(MUNICIPALITY_ID, NAMESPACE, ERRAND_ID, ATTACHMENT_ID));
		assertThat(response.getResponseBody()).isEqualTo(attachment);
		verify(serviceMock).linkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID);
	}

	@Test
	void unlinkNoteAttachment() {

		// Act & Assert
		webTestClient.delete()
			.uri(builder -> builder.path(PATH_WITH_ID + "/attachments/{attachmentId}").build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		verify(serviceMock).unlinkNoteAttachment(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, NOTE_ID, ATTACHMENT_ID);
	}
}
