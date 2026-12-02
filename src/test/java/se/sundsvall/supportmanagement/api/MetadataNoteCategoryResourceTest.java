package se.sundsvall.supportmanagement.api;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.api.model.metadata.NoteCategory;
import se.sundsvall.supportmanagement.service.AccessControlService;
import se.sundsvall.supportmanagement.service.MetadataService;

import static generated.se.sundsvall.accessmapper.Access.AccessLevelEnum.RW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.MediaType.ALL;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static se.sundsvall.supportmanagement.model.enums.ProtectedResource.METADATA_NOTE_CATEGORY;

@ResourceTest
class MetadataNoteCategoryResourceTest {

	private static final String PATH = "/{municipalityId}/{namespace}/metadata/notecategories";
	private static final String NAMESPACE = "namespace";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ID = "5f79a808-0ef3-4985-99b9-b12f23e202a7";

	private static final Map<String, String> PATH_VARIABLES = Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "id", ID);

	@Autowired
	private MetadataService metadataServiceMock;

	@Autowired
	private AccessControlService accessControlServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void createNoteCategory() {

		// Arrange
		final var noteCategory = NoteCategory.create().withName("PHONE_CALL").withDisplayName("Telefonsamtal").withSortOrder(1);
		when(metadataServiceMock.createNoteCategory(NAMESPACE, MUNICIPALITY_ID, noteCategory)).thenReturn(ID);

		// Act & Verify
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(noteCategory)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(ALL)
			.expectHeader().location("/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/metadata/notecategories/" + ID)
			.expectBody().isEmpty();

		verify(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);
		verify(metadataServiceMock).createNoteCategory(NAMESPACE, MUNICIPALITY_ID, noteCategory);
	}

	@Test
	void createNoteCategoryWithoutWriteAccess() {

		// Arrange
		doThrow(Problem.valueOf(FORBIDDEN, "no")).when(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);

		// Act & Verify
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(NoteCategory.create().withName("PHONE_CALL"))
			.exchange()
			.expectStatus().isForbidden();

		verifyNoInteractions(metadataServiceMock);
	}

	@Test
	void getNoteCategory() {

		// Arrange
		final var noteCategory = NoteCategory.create().withId(ID).withName("PHONE_CALL").withDeprecated(false);
		when(metadataServiceMock.getNoteCategory(NAMESPACE, MUNICIPALITY_ID, ID)).thenReturn(noteCategory);

		// Act
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH + "/{id}").build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(NoteCategory.class)
			.returnResult()
			.getResponseBody();

		// Verify
		assertThat(response).isEqualTo(noteCategory);
		verify(metadataServiceMock).getNoteCategory(NAMESPACE, MUNICIPALITY_ID, ID);
		verifyNoInteractions(accessControlServiceMock);
	}

	@Test
	void getNoteCategories() {

		// Arrange
		final var noteCategories = List.of(NoteCategory.create().withId(ID).withName("PHONE_CALL"));
		when(metadataServiceMock.findNoteCategories(NAMESPACE, MUNICIPALITY_ID, Sort.unsorted())).thenReturn(noteCategories);

		// Act
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH).build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBodyList(NoteCategory.class)
			.returnResult()
			.getResponseBody();

		// Verify
		assertThat(response).isEqualTo(noteCategories);
		verify(metadataServiceMock).findNoteCategories(NAMESPACE, MUNICIPALITY_ID, Sort.unsorted());
		verifyNoInteractions(accessControlServiceMock);
	}

	/**
	 * A patch need not carry the name.
	 */
	@Test
	void updateNoteCategory() {

		// Arrange
		final var noteCategory = NoteCategory.create().withDisplayName("Samtal").withDeprecated(true);
		when(metadataServiceMock.updateNoteCategory(NAMESPACE, MUNICIPALITY_ID, ID, noteCategory)).thenReturn(NoteCategory.create().withId(ID).withName("PHONE_CALL").withDisplayName("Samtal").withDeprecated(true));

		// Act
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{id}").build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(noteCategory)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(NoteCategory.class)
			.returnResult()
			.getResponseBody();

		// Verify
		assertThat(response).isEqualTo(NoteCategory.create().withId(ID).withName("PHONE_CALL").withDisplayName("Samtal").withDeprecated(true));
		verify(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);
		verify(metadataServiceMock).updateNoteCategory(NAMESPACE, MUNICIPALITY_ID, ID, noteCategory);
	}

	@Test
	void updateNoteCategoryWithoutWriteAccess() {

		// Arrange
		doThrow(Problem.valueOf(FORBIDDEN, "no")).when(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);

		// Act & Verify
		webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{id}").build(PATH_VARIABLES))
			.contentType(APPLICATION_JSON)
			.bodyValue(NoteCategory.create().withDisplayName("Samtal"))
			.exchange()
			.expectStatus().isForbidden();

		verifyNoInteractions(metadataServiceMock);
	}

	@Test
	void deleteNoteCategory() {

		// Act & Verify
		webTestClient.delete()
			.uri(builder -> builder.path(PATH + "/{id}").build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isNoContent()
			.expectHeader().contentType(ALL)
			.expectBody().isEmpty();

		verify(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);
		verify(metadataServiceMock).deleteNoteCategory(NAMESPACE, MUNICIPALITY_ID, ID);
	}

	@Test
	void deleteNoteCategoryWithoutWriteAccess() {

		// Arrange
		doThrow(Problem.valueOf(FORBIDDEN, "no")).when(accessControlServiceMock).verifyNamespaceAuthorization(NAMESPACE, MUNICIPALITY_ID, METADATA_NOTE_CATEGORY, RW);

		// Act & Verify
		webTestClient.delete()
			.uri(builder -> builder.path(PATH + "/{id}").build(PATH_VARIABLES))
			.exchange()
			.expectStatus().isForbidden();

		verifyNoInteractions(metadataServiceMock);
	}
}
