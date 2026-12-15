package se.sundsvall.supportmanagement.api;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.turkraft.springfilter.parser.node.FilterNode;
import java.io.Serial;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.supportmanagement.api.model.errand.Classification;
import se.sundsvall.supportmanagement.api.model.errand.CountResponse;
import se.sundsvall.supportmanagement.api.model.errand.Errand;
import se.sundsvall.supportmanagement.api.model.errand.ExternalTag;
import se.sundsvall.supportmanagement.api.model.errand.Measure;
import se.sundsvall.supportmanagement.api.model.errand.Priority;
import se.sundsvall.supportmanagement.api.model.errand.Stakeholder;
import se.sundsvall.supportmanagement.api.model.errand.Suspension;
import se.sundsvall.supportmanagement.api.model.metadata.Category;
import se.sundsvall.supportmanagement.api.model.metadata.ContactReason;
import se.sundsvall.supportmanagement.api.model.metadata.Role;
import se.sundsvall.supportmanagement.api.model.metadata.Status;
import se.sundsvall.supportmanagement.api.model.metadata.Type;
import se.sundsvall.supportmanagement.service.ErrandService;
import se.sundsvall.supportmanagement.service.MetadataService;
import se.sundsvall.supportmanagement.service.util.ErrandFilters;
import tools.jackson.databind.JsonNode;

import static com.fasterxml.jackson.annotation.JsonCreator.Mode.PROPERTIES;
import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.ALL;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@ResourceTest
class ErrandsResourceTest {

	private static final String PATH = "/{municipalityId}/{namespace}/errands";

	private static final String NAMESPACE = "namespace";

	private static final String MUNICIPALITY_ID = "2281";

	private static final String ERRAND_ID = UUID.randomUUID().toString();

	private static final String LOCATION = "/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/errands/" + ERRAND_ID;

	@Autowired
	private WebTestClient webTestClient;

	@Autowired
	private MetadataService metadataServiceMock;

	@Autowired
	private ErrandService errandServiceMock;

	private static Errand createErrandInstance(final String reporterUserId, final boolean withStakeholder) {
		return Errand.create()
			.withAssignedGroupId("assignedGroupId")
			.withAssignedUserId("assignedUserId")
			.withClassification(Classification.create().withCategory("category_1").withType("type_1"))
			.withStakeholders(withStakeholder ? List.of(Stakeholder.create().withExternalId(randomUUID().toString()).withExternalIdType("ENTERPRISE").withRole("ROLE_1")) : null)
			.withExternalTags(List.of(ExternalTag.create().withKey("externalTagKey").withValue("externalTagValue")))
			.withPriority(Priority.HIGH)
			.withReporterUserId(reporterUserId)
			.withStatus("status_2")
			.withTitle("title")
			.withEscalationEmail("escalation@email.com")
			.withBusinessRelated(true)
			.withSuspension(Suspension.create().withSuspendedFrom(OffsetDateTime.now()).withSuspendedTo(OffsetDateTime.now().plusDays(1)))
			.withContactReason("REASON_1");
	}

	@BeforeEach
	void setupMock() {
		when(metadataServiceMock.isValidated(any(), any(), any())).thenReturn(true);
		when(metadataServiceMock.findCategories(any(), any(), any(Sort.class))).thenReturn(List.of(Category.create().withName("CATEGORY_1"), Category.create().withName("CATEGORY_2")));
		when(metadataServiceMock.findStatuses(any(), any(), any(Sort.class))).thenReturn(List.of(Status.create().withName("STATUS_1"), Status.create().withName("STATUS_2")));
		when(metadataServiceMock.findTypes(any(), any(), any())).thenReturn(List.of(Type.create().withName("TYPE_1"), Type.create().withName("TYPE_2")));
		when(metadataServiceMock.findContactReasons(any(), any(), any(Sort.class))).thenReturn(List.of(ContactReason.create().withReason("REASON_1"), ContactReason.create().withReason("REASON_2")));
		when(metadataServiceMock.findRoles(any(), any(), any(Sort.class))).thenReturn(List.of(Role.create().withName("ROLE_1")));
	}

	@Test
	void createErrand() {
		// Parameter values
		final var errandInstance = createErrandInstance("reporterUserId", true);

		// Mock
		when(errandServiceMock.createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null)).thenReturn(ERRAND_ID);

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(ALL)
			.expectHeader().location(LOCATION)
			.expectBody().isEmpty();

		// Verification
		verify(metadataServiceMock).findCategories(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findStatuses(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findTypes(any(), any(), any());
		verify(metadataServiceMock).findRoles(eq(NAMESPACE), eq(MUNICIPALITY_ID), any(Sort.class));
		verify(errandServiceMock).createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null);
	}

	@Test
	void createErrandNoValidationOnCategory() {
		// Mock
		when(metadataServiceMock.isValidated(any(), any(), any())).thenReturn(false);
		// Parameter values
		final var errandInstance = createErrandInstance("reporterUserId", true);

		// Mock
		when(errandServiceMock.createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null)).thenReturn(ERRAND_ID);

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(ALL)
			.expectHeader().location(LOCATION)
			.expectBody().isEmpty();

		// Verification
		verify(metadataServiceMock).findStatuses(any(), any(), any(Sort.class));
		verify(errandServiceMock).createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null);
	}

	@Test
	void createErrandWithoutStakeholders() {
		// Parameter values
		final var errandInstance = createErrandInstance("reporterUserId", false);

		// Mock
		when(errandServiceMock.createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null)).thenReturn(ERRAND_ID);

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(ALL)
			.expectHeader().location(LOCATION)
			.expectBody().isEmpty();

		// Verification
		verify(metadataServiceMock).findCategories(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findStatuses(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findTypes(any(), any(), any());
		verify(errandServiceMock).createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null);
	}

	@Test
	void createErrandWithoutTitle() {
		// Parameter values
		final var errandInstance = createErrandInstance("reporterUserId", true).withTitle(null);

		// Mock
		when(errandServiceMock.createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null)).thenReturn(ERRAND_ID);

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentType(ALL)
			.expectHeader().location(LOCATION)
			.expectBody().isEmpty();

		// Verification
		verify(metadataServiceMock).findCategories(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findStatuses(any(), any(), any(Sort.class));
		verify(metadataServiceMock).findTypes(any(), any(), any());
		verify(metadataServiceMock).findRoles(eq(NAMESPACE), eq(MUNICIPALITY_ID), any(Sort.class));
		verify(errandServiceMock).createErrand(NAMESPACE, MUNICIPALITY_ID, errandInstance, null);
	}

	@Test
	void readErrand() {
		// Parameter values
		final var errand = Errand.create().withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.readErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID)).thenReturn(errand);

		// Call
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(Errand.class)
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).readErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID);
		assertThat(response).isNotNull().isEqualTo(errand);
	}

	@Test
	void findErrandsWithNoFilter() {
		// Parameter values
		final var pageable = PageRequest.of(0, 20);
		final var matches = new RestResponsePage<>(List.of(Errand.create()), pageable, 1);

		// Mock
		when(errandServiceMock.findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), any(), any())).thenReturn(matches);

		// Call
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH).build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(new ParameterizedTypeReference<Page<Errand>>() {

			})
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), any(), eq(pageable));
		assertThat(response).isNotNull();
		assertThat(response.getContent()).hasSize(1);
	}

	/**
	 * spring-filter joins every filter parameter of a request into the one tree the service is handed, which is where the
	 * index-only associations are guarded, so a second filter parameter cannot slip one past the guard.
	 */
	@ParameterizedTest
	@ValueSource(strings = {
		"title:'x'", ""
	})
	void findErrandsHandsTheServiceEveryFilterParameter(final String firstFilter) {
		final var pageable = PageRequest.of(0, 20);
		final var filterCaptor = ArgumentCaptor.forClass(FilterNode.class);
		when(errandServiceMock.findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), any(), any())).thenReturn(new RestResponsePage<>(List.of(), pageable, 0));

		webTestClient.get()
			.uri(builder -> builder.path(PATH)
				.queryParam("filter", firstFilter, "communications.subject~'secret'")
				.build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk();

		verify(errandServiceMock).findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), filterCaptor.capture(), eq(pageable));
		assertThatThrownBy(() -> ErrandFilters.verifyFilterable(filterCaptor.getValue()))
			.hasMessageContaining("Filtering on 'communications' is not supported");
	}

	@Test
	void findErrandsWithFilter() {
		// Parameter values
		final var page = 13;
		final var size = 37;
		final var pageable = PageRequest.of(page, size);
		final var matches = new PageImpl<>(List.of(Errand.create()), pageable, 1);
		final var filter = "categoryTag:'SUPPORT_CASE' and reporterUserId:'joe01doe'";

		// Mock
		when(errandServiceMock.findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.any(), eq(pageable))).thenReturn(matches);

		// Call
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH)
				.queryParam("filter", filter)
				.queryParam("page", page)
				.queryParam("size", size)
				.build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(new ParameterizedTypeReference<Page<Errand>>() {

			})
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.any(), eq(pageable));
		assertThat(response).isNotNull();
		assertThat(response.getContent()).hasSize(1);
	}

	@Test
	void findErrandsWithDateFilter() {
		// Parameter values
		final var page = 13;
		final var size = 37;
		final var pageable = PageRequest.of(page, size);
		final var matches = new PageImpl<>(List.of(Errand.create()), pageable, 1);
		final var dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");
		final var from = OffsetDateTime.now().minusMinutes(1).format(dateFormat);
		final var to = OffsetDateTime.now().format(dateFormat);
		final var filter = "created > '" + from + "' and created < '" + to + "'";

		// Mock
		when(errandServiceMock.findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.any(), eq(pageable))).thenReturn(matches);

		// Call
		final var response = webTestClient.get().uri(builder -> builder.path(PATH)
			.queryParam("filter", filter)
			.queryParam("page", page)
			.queryParam("size", size)
			.build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(new ParameterizedTypeReference<Page<Errand>>() {

			})
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).findErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.any(), eq(pageable));
		assertThat(response).isNotNull();
		assertThat(response.getContent()).hasSize(1);
	}

	@Test
	void updateErrandFullRequest() {
		// Parameter values
		final var errandInstance = createErrandInstance(null, true);
		final var updatedInstance = Errand.create().withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance)).thenReturn(updatedInstance);

		// Call
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(Errand.class)
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance);
		assertThat(response).isEqualTo(updatedInstance);
	}

	/**
	 * A patch of the errand that hands a measure back as it was read, read-only fields and version included, is
	 * accepted.
	 */
	@Test
	void updateErrandAcceptsAMeasureReadStraightBack() {
		// Parameter values
		final var errandInstance = Errand.create()
			.withMeasures(List.of(Measure.create()
				.withId("5f79a808-0ef3-4985-99b9-b12f23e202a7")
				.withType("INTERVENTION")
				.withAddedByUser("joe01doe")
				.withAddedByRole("MANAGER")
				.withStatus("ACTIVE")
				.withVersion(3L)
				.withCreated(OffsetDateTime.now())
				.withCreatedBy("joe01doe")));
		final var updatedInstance = Errand.create().withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance)).thenReturn(updatedInstance);

		// Call
		webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isOk();

		// Verification
		verify(errandServiceMock).updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance);
	}

	@Test
	void updateErrandEmptyRequest() {
		// Parameter values
		final var emptyInstance = Errand.create()
			.withBusinessRelated(false);
		final var updatedInstance = Errand.create()
			.withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, emptyInstance)).thenReturn(updatedInstance);

		// Call
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(emptyInstance)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(Errand.class)
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, emptyInstance);
		assertThat(response).isEqualTo(updatedInstance);
	}

	@Test
	void updateErrandWithoutStakeholder() {
		// Parameter values
		final var errandInstance = createErrandInstance(null, false);
		final var updatedInstance = Errand.create().withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance)).thenReturn(updatedInstance);

		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(Errand.class)
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null, errandInstance);
		assertThat(response).isEqualTo(updatedInstance);
	}

	@Test
	void updateErrandWithIfMatchHeader() {
		// Parameter values
		final var ifMatch = "\"2\"";
		final var errandInstance = createErrandInstance(null, true);
		final var updatedInstance = Errand.create().withId(ERRAND_ID);

		// Mock
		when(errandServiceMock.updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, ifMatch, errandInstance)).thenReturn(updatedInstance);

		// Call
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.header("If-Match", ifMatch)
			.contentType(APPLICATION_JSON)
			.bodyValue(errandInstance)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(Errand.class)
			.returnResult()
			.getResponseBody();

		// Verification
		verify(errandServiceMock).updateErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, ifMatch, errandInstance);
		assertThat(response).isEqualTo(updatedInstance);
	}

	@Test
	void deleteErrand() {
		webTestClient.delete()
			.uri(builder -> builder.path(PATH + "/{errandId}").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID, "errandId", ERRAND_ID)))
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		verify(errandServiceMock).deleteErrand(NAMESPACE, MUNICIPALITY_ID, ERRAND_ID, null);
	}

	@Test
	void countErrands() {
		// Parameter values
		final var count = 42L;
		final var countResponse = new CountResponse(count);

		// Mock
		when(errandServiceMock.countErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.<FilterNode>any())).thenReturn(count);

		// Call
		webTestClient.get()
			.uri(builder -> builder.path(PATH + "/count").build(Map.of("namespace", NAMESPACE, "municipalityId", MUNICIPALITY_ID)))
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_JSON)
			.expectBody(CountResponse.class)
			.isEqualTo(countResponse);

		// Verification
		verify(errandServiceMock).countErrands(eq(NAMESPACE), eq(MUNICIPALITY_ID), ArgumentMatchers.<FilterNode>any());
	}

	// Helper implementation of Page
	@JsonIgnoreProperties(ignoreUnknown = true)
	private static class RestResponsePage<T> extends PageImpl<T> {

		@Serial
		private static final long serialVersionUID = -7361702892303169935L;

		@JsonCreator(mode = PROPERTIES)
		public RestResponsePage(@JsonProperty("content") final List<T> content, @JsonProperty("number") final int number, @JsonProperty("size") final int size,
			@JsonProperty("totalElements") final Long totalElements, @JsonProperty("pageable") final JsonNode pageable, @JsonProperty("last") final boolean last,
			@JsonProperty("totalPages") final int totalPages, @JsonProperty("sort") final JsonNode sort, @JsonProperty("first") final boolean first,
			@JsonProperty("numberOfElements") final int numberOfElements) {
			super(content, PageRequest.of(number, size), totalElements);
		}

		public RestResponsePage(final List<T> content, final Pageable pageable, final long total) {
			super(content, pageable, total);
		}

		public RestResponsePage(final List<T> content) {
			super(content);
		}

		public RestResponsePage() {
			super(new ArrayList<>());
		}
	}
}
