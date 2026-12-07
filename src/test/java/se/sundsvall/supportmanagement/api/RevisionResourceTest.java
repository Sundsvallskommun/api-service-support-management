package se.sundsvall.supportmanagement.api;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.supportmanagement.api.model.revision.DifferenceResponse;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.service.RevisionService;

import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@ResourceTest
class RevisionResourceTest {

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
	// ERRAND REVISION TESTS
	// ==============================================================================================================

	@Test
	void getErrandRevisions() {
		// Parameter values
		final var errandId = randomUUID().toString();

		// Mock
		when(revisionServiceMock.getErrandRevisions(NAMESPACE, MUNICIPALITY_ID, errandId)).thenReturn(List.of(Revision.create()));

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBodyList(Revision.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).isNotNull();
		verify(revisionServiceMock).getErrandRevisions(NAMESPACE, MUNICIPALITY_ID, errandId);

	}

	@Test
	void getErrandDifference() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var source = 1;
		final var target = 2;

		// Mock
		when(revisionServiceMock.compareErrandRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, source, target)).thenReturn(DifferenceResponse.create());

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(ERRANDS_PATH + "/difference").queryParam("source", source).queryParam("target", target)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(DifferenceResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).isNotNull();
		verify(revisionServiceMock).compareErrandRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, source, target);
	}

	// ==============================================================================================================
	// ERRAND NOTES REVISION TESTS
	// ==============================================================================================================

	@Test
	void getErrandNoteRevisions() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		// Mock
		when(revisionServiceMock.getNoteRevisions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId)).thenReturn(List.of(Revision.create()));

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBodyList(Revision.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).isNotNull();
		verify(revisionServiceMock).getNoteRevisions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId);
	}

	@Test
	void getErrandNoteDifference() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();
		final var source = 1;
		final var target = 2;

		// Mock
		when(revisionServiceMock.compareNoteRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId, source, target)).thenReturn(DifferenceResponse.create());

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(ERRAND_NOTES_PATH + "/difference").queryParam("source", source).queryParam("target", target)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(DifferenceResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).isNotNull();
		verify(revisionServiceMock).compareNoteRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId, source, target);
	}

	@Test
	void getStoredNoteRevisions() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();

		// Mock
		when(revisionServiceMock.getStoredNoteRevisions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId)).thenReturn(List.of(Revision.create().withEntityId(noteId).withEntityType("NoteEntity").withVersion(0)));

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBodyList(Revision.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).extracting(Revision::getEntityId, Revision::getEntityType, Revision::getVersion).containsExactly(tuple(noteId, "NoteEntity", 0));
		verify(revisionServiceMock).getStoredNoteRevisions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId);
		verifyNoMoreInteractions(revisionServiceMock);
	}

	@Test
	void getStoredNoteDifference() {
		// Parameter values
		final var errandId = randomUUID().toString();
		final var noteId = randomUUID().toString();
		final var source = 0;
		final var target = 1;

		// Mock
		when(revisionServiceMock.compareStoredNoteRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId, source, target)).thenReturn(DifferenceResponse.create());

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(STORED_NOTES_PATH + "/difference").queryParam("source", source).queryParam("target", target)
			.build(Map.of("municipalityId", MUNICIPALITY_ID, "namespace", NAMESPACE, "errandId", errandId, "noteId", noteId)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(DifferenceResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(response).isNotNull();
		verify(revisionServiceMock).compareStoredNoteRevisionVersions(NAMESPACE, MUNICIPALITY_ID, errandId, noteId, source, target);
		verifyNoMoreInteractions(revisionServiceMock);
	}
}
