package se.sundsvall.supportmanagement.api;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.stream.Stream;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.supportmanagement.api.model.metadata.NoteCategory;
import se.sundsvall.supportmanagement.service.AccessControlService;
import se.sundsvall.supportmanagement.service.MetadataService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@ResourceTest
class MetadataNoteCategoryResourceFailureTest {

	private static final String PATH = "/{municipalityId}/{namespace}/metadata/notecategories";
	private static final String NAMESPACE = "MY_NAMESPACE";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ID = "5f79a808-0ef3-4985-99b9-b12f23e202a7";
	private static final String TOO_LONG = "x".repeat(256);

	@Autowired
	private MetadataService metadataServiceMock;

	@Autowired
	private AccessControlService accessControlServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@ParameterizedTest
	@MethodSource("createNoteCategoryArguments")
	void createWithInvalidPathArguments(final String namespace, final String municipalityId, final Tuple expectedResponse) {
		final var response = webTestClient.post().uri(builder -> builder.path(PATH).build(Map.of("namespace", namespace, "municipalityId", municipalityId)))
			.bodyValue(NoteCategory.create().withName("name"))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactly(expectedResponse);

		verifyNoInteractions(metadataServiceMock, accessControlServiceMock);
	}

	private static Stream<Arguments> createNoteCategoryArguments() {
		return Stream.of(
			Arguments.of(NAMESPACE, "666", tuple("createNoteCategory.municipalityId", "not a valid municipality ID")),
			Arguments.of("invalid,namespace", MUNICIPALITY_ID, tuple("createNoteCategory.namespace", "can only contain A-Z, a-z, 0-9, - and _")));
	}

	@ParameterizedTest
	@MethodSource("createWithInvalidBodyArguments")
	void createWithInvalidBody(final NoteCategory body, final Tuple[] expectedViolations) {
		final var response = webTestClient.post().uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.bodyValue(body)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactlyInAnyOrder(expectedViolations);

		verifyNoInteractions(metadataServiceMock, accessControlServiceMock);
	}

	private static Stream<Arguments> createWithInvalidBodyArguments() {
		final var now = OffsetDateTime.now();
		return Stream.of(
			Arguments.of(NoteCategory.create().withDisplayName("Telefonsamtal"), new Tuple[] {
				tuple("createNoteCategory.body.name", "must not be blank")
			}),
			Arguments.of(NoteCategory.create().withName(" "), new Tuple[] {
				tuple("name", "must not be blank")
			}),
			Arguments.of(NoteCategory.create().withName(TOO_LONG).withDisplayName(TOO_LONG), new Tuple[] {
				tuple("name", "size must be between 0 and 255"), tuple("displayName", "size must be between 0 and 255")
			}),
			Arguments.of(NoteCategory.create().withName("name").withCreated(now).withModified(now), new Tuple[] {
				tuple("created", "must be null"), tuple("modified", "must be null")
			}));
	}

	@ParameterizedTest
	@MethodSource("updateWithInvalidBodyArguments")
	void updateWithInvalidBody(final NoteCategory body, final Tuple[] expectedViolations) {
		final var response = webTestClient.patch().uri(builder -> builder.path(PATH + "/{id}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "id", ID)))
			.bodyValue(body)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactlyInAnyOrder(expectedViolations);

		verifyNoInteractions(metadataServiceMock, accessControlServiceMock);
	}

	private static Stream<Arguments> updateWithInvalidBodyArguments() {
		final var now = OffsetDateTime.now();
		return Stream.of(
			Arguments.of(NoteCategory.create().withName(""), new Tuple[] {
				tuple("name", "must not be blank")
			}),
			Arguments.of(NoteCategory.create().withName(" "), new Tuple[] {
				tuple("name", "must not be blank")
			}),
			Arguments.of(NoteCategory.create().withName(" "), new Tuple[] {
				tuple("name", "must not be blank")
			}),
			Arguments.of(NoteCategory.create().withName(TOO_LONG).withDisplayName(TOO_LONG), new Tuple[] {
				tuple("name", "size must be between 0 and 255"), tuple("displayName", "size must be between 0 and 255")
			}),
			Arguments.of(NoteCategory.create().withCreated(now).withModified(now), new Tuple[] {
				tuple("created", "must be null"), tuple("modified", "must be null")
			}));
	}

	@ParameterizedTest
	@MethodSource("updateNoteCategoryArguments")
	void updateWithInvalidPathArguments(final String namespace, final String municipalityId, final String id, final Tuple expectedResponse) {
		final var response = webTestClient.patch().uri(builder -> builder.path(PATH + "/{id}").build(Map.of("namespace", namespace, "municipalityId", municipalityId, "id", id)))
			.bodyValue(NoteCategory.create().withDisplayName("Samtal"))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactly(expectedResponse);

		verifyNoInteractions(metadataServiceMock, accessControlServiceMock);
	}

	private static Stream<Arguments> updateNoteCategoryArguments() {
		return Stream.of(
			Arguments.of(NAMESPACE, "666", ID, tuple("updateNoteCategory.municipalityId", "not a valid municipality ID")),
			Arguments.of("invalid,namespace", MUNICIPALITY_ID, ID, tuple("updateNoteCategory.namespace", "can only contain A-Z, a-z, 0-9, - and _")),
			Arguments.of(NAMESPACE, MUNICIPALITY_ID, "invalid-id", tuple("updateNoteCategory.id", "not a valid UUID")));
	}

	@ParameterizedTest
	@MethodSource("getNoteCategoryArguments")
	void getNoteCategoryWithInvalidArguments(final String namespace, final String municipalityId, final String id, final Tuple expectedResponse) {
		final var response = webTestClient.get().uri(builder -> builder.path(PATH + "/{id}").build(Map.of("namespace", namespace, "municipalityId", municipalityId, "id", id)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactly(expectedResponse);

		verifyNoInteractions(metadataServiceMock);
	}

	private static Stream<Arguments> getNoteCategoryArguments() {
		return Stream.of(
			Arguments.of(NAMESPACE, "666", ID, tuple("getNoteCategory.municipalityId", "not a valid municipality ID")),
			Arguments.of("invalid,namespace", MUNICIPALITY_ID, ID, tuple("getNoteCategory.namespace", "can only contain A-Z, a-z, 0-9, - and _")),
			Arguments.of(NAMESPACE, MUNICIPALITY_ID, "invalid-id", tuple("getNoteCategory.id", "not a valid UUID")));
	}

	@ParameterizedTest
	@MethodSource("getNoteCategoriesArguments")
	void getNoteCategoriesWithInvalidArguments(final String namespace, final String municipalityId, final Tuple expectedResponse) {
		final var response = webTestClient.get().uri(builder -> builder.path(PATH).build(Map.of("namespace", namespace, "municipalityId", municipalityId)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactly(expectedResponse);

		verifyNoInteractions(metadataServiceMock);
	}

	private static Stream<Arguments> getNoteCategoriesArguments() {
		return Stream.of(
			Arguments.of(NAMESPACE, "666", tuple("getNoteCategories.municipalityId", "not a valid municipality ID")),
			Arguments.of("invalid,namespace", MUNICIPALITY_ID, tuple("getNoteCategories.namespace", "can only contain A-Z, a-z, 0-9, - and _")));
	}

	@ParameterizedTest
	@MethodSource("deleteArguments")
	void deleteWithInvalidArguments(final String namespace, final String municipalityId, final String id, final Tuple expectedResponse) {
		final var response = webTestClient.delete().uri(builder -> builder.path(PATH + "/{id}").build(Map.of("namespace", namespace, "municipalityId", municipalityId, "id", id)))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field, Violation::message).containsExactly(expectedResponse);

		verifyNoInteractions(metadataServiceMock, accessControlServiceMock);
	}

	private static Stream<Arguments> deleteArguments() {
		return Stream.of(
			Arguments.of(NAMESPACE, "666", ID, tuple("deleteNoteCategory.municipalityId", "not a valid municipality ID")),
			Arguments.of("invalid,namespace", MUNICIPALITY_ID, ID, tuple("deleteNoteCategory.namespace", "can only contain A-Z, a-z, 0-9, - and _")),
			Arguments.of(NAMESPACE, MUNICIPALITY_ID, "invalid-id", tuple("deleteNoteCategory.id", "not a valid UUID")));
	}
}
