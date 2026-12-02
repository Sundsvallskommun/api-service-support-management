package se.sundsvall.supportmanagement.apptest;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;

import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;

/**
 * NoteCategory Metadata IT tests.
 */
@WireMockAppTestSuite(files = "classpath:/MetadataNoteCategoryIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
class MetadataNoteCategoryIT extends AbstractAppTest {

	private static final String REQUEST_FILE = "request.json";
	private static final String RESPONSE_FILE = "response.json";
	private static final String CATEGORY_FILE = "response-category.json";
	private static final String CATEGORIES_FILE = "response-categories.json";
	private static final String NAMESPACE = "NAMESPACE-ARTEFACT";
	private static final String OTHER_NAMESPACE = "NAMESPACE-1";
	private static final String MUNICIPALITY_2281 = "2281";
	private static final String MUNICIPALITY_2309 = "2309";
	private static final String PATH = path(MUNICIPALITY_2281, NAMESPACE);
	private static final String ACCESS_CONTROLLED_PATH = path("2506", "NAMESPACE-2506");
	private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
	private static final String GENERAL_ID = "d3000000-0000-0000-0000-000000000001";
	private static final String PHONE_CALL_ID = "d3000000-0000-0000-0000-000000000002";
	private static final String MEETING_ID = "d3000000-0000-0000-0000-000000000003";
	private static final String ACCESS_CONTROLLED_ID = "d3000000-0000-0000-0000-000000000005";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static String path(final String municipalityId, final String namespace) {
		return "/" + municipalityId + "/" + namespace + "/metadata/notecategories";
	}

	/**
	 * A category registered without saying whether it is deprecated is not.
	 */
	@Test
	void test01_createNoteCategory() {
		final var headers = setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(PATH + "/" + UUID_PATTERN))
			.withExpectedResponseBodyIsNull()
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test02_getNoteCategory() {
		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_JSON_VALUE))
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Only the categories of the namespace and municipality in the path, sorted by their sort order.
	 */
	@Test
	void test03_getNoteCategories() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_JSON_VALUE))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The namespace has categories in municipality 2281 but none in 2309.
	 */
	@Test
	void test04_getNoteCategoriesIsScopedToTheMunicipality() {
		setupCall()
			.withServicePath(path(MUNICIPALITY_2309, NAMESPACE))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_JSON_VALUE))
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test05_createExistingNoteCategoryIsRejected() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(CATEGORIES_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test06_createNoteCategoryWithANameAnotherNamespaceHas() {
		final var otherNamespacePath = path(MUNICIPALITY_2281, OTHER_NAMESPACE);
		final var headers = setupCall()
			.withServicePath(otherNamespacePath)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(otherNamespacePath + "/" + UUID_PATTERN))
			.withExpectedResponseBodyIsNull()
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test07_createNoteCategoryWithANameAnotherMunicipalityHas() {
		final var otherMunicipalityPath = path(MUNICIPALITY_2309, NAMESPACE);
		final var headers = setupCall()
			.withServicePath(otherMunicipalityPath)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(otherMunicipalityPath + "/" + UUID_PATTERN))
			.withExpectedResponseBodyIsNull()
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The name and whether the category is deprecated are sent; the display name and the sort order, left out, stay as
	 * they were.
	 */
	@Test
	void test08_patchNoteCategory() {
		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(PATCH)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_JSON_VALUE))
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test09_patchToANameAnotherCategoryHasIsRejected() {
		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(PATCH)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test10_deleteNoteCategory() {
		setupCall()
			.withServicePath(PATH + "/" + MEETING_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.withExpectedResponseBodyIsNull()
			.sendRequest();

		setupCall()
			.withServicePath(PATH + "/" + MEETING_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test11_getNoteCategoryOfAnotherMunicipalityGives404() {
		setupCall()
			.withServicePath(path(MUNICIPALITY_2309, NAMESPACE) + "/" + PHONE_CALL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test12_patchNoteCategoryOfAnotherNamespaceGives404() {
		setupCall()
			.withServicePath(path(MUNICIPALITY_2281, OTHER_NAMESPACE) + "/" + PHONE_CALL_ID)
			.withHttpMethod(PATCH)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH + "/" + PHONE_CALL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test13_deleteNoteCategoryOfAnotherMunicipalityGives404() {
		setupCall()
			.withServicePath(path(MUNICIPALITY_2309, NAMESPACE) + "/" + GENERAL_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH + "/" + GENERAL_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The namespace has access control, and the user may read the note categories but not change them.
	 */
	@Test
	void test14_createNoteCategoryWithoutWriteAccessIsForbidden() {
		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH)
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORIES_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Write access to metadata/note-category is what lets the user change the note categories of an access controlled
	 * namespace.
	 */
	@Test
	void test15_createNoteCategoryWithWriteAccess() {
		final var headers = setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH)
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(ACCESS_CONTROLLED_PATH + "/" + UUID_PATTERN))
			.withExpectedResponseBodyIsNull()
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Reading the note categories of an access controlled namespace asks the access mapper nothing, so no stub is set up.
	 */
	@Test
	void test16_readNoteCategoriesIsNotGuarded() {
		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH + "/" + ACCESS_CONTROLLED_ID)
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORY_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH)
			.withHeader(SENT_BY_HEADER, SENT_BY)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(CATEGORIES_FILE)
			.sendRequestAndVerifyResponse();
	}
}
