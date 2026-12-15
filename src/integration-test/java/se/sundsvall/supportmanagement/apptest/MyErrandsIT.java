package se.sundsvall.supportmanagement.apptest;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.OK;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;

/**
 * MyErrands IT tests: the errands of the caller, across the namespaces of a municipality.
 */
@WireMockAppTestSuite(files = "classpath:/MyErrandsIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
class MyErrandsIT extends AbstractAppTest {

	private static final String RESPONSE_FILE = "response.json";

	private static final String PATH = "/2281/errands/mine";
	private static final String ACCESS_CONTROLLED_PATH = "/2506/errands/mine";

	@Test
	void test01_assignedToTheCaller() {
		setupCall()
			.withServicePath(PATH + "?relation=assigned")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "ASSIGNED_USER_ID-1; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The caller has reported errands in two namespaces. Each is answered with the namespace it belongs to, since the
	 * question was not asked of one.
	 */
	@Test
	void test02_reportedByTheCallerInEveryNamespace() {
		setupCall()
			.withServicePath(PATH + "?relation=reported")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "joe01doe; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Which groups a person belongs to is not known to the service, so nothing is said to wait in a queue of theirs.
	 */
	@Test
	void test03_theGroupRelationAnswersWithNothing() {
		setupCall()
			.withServicePath(PATH + "?relation=group")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "joe01doe; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test04_withoutACaller() {
		setupCall()
			.withServicePath(PATH + "?relation=assigned")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test05_aCallerThatIsNotAnAdAccount() {
		setupCall()
			.withServicePath(PATH + "?relation=assigned")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "81471222-5798-11e9-ae24-57fa13b361e1; type=partyId")
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Both namespaces of the municipality have access control, and the caller has no grant in either. The rules of a
	 * namespace let the person who reported an errand read it, with the fields a reporter is given.
	 */
	@Test
	void test06_reportedInANamespaceWithAccessControl() {
		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH + "?relation=reported")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "rob01rep; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Errands are assigned to the caller in both namespaces, but an errand is never shown for the relation alone: without
	 * a grant, the rules of the namespaces let the caller read none of them.
	 */
	@Test
	void test07_assignedInANamespaceWithAccessControlWithoutAGrant() {
		setupCall()
			.withServicePath(ACCESS_CONTROLLED_PATH + "?relation=assigned")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "ASSIGNED_USER_ID-X; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test08_narrowedByAFilterAndPaged() {
		setupCall()
			.withServicePath(PATH + "?relation=reported&filter=namespace:'PROCESS-NAMESPACE'&size=1&sort=errandNumber,asc")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "joe01doe; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test09_anUnknownRelation() {
		setupCall()
			.withServicePath(PATH + "?relation=everything")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "joe01doe; type=adAccount")
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}
}
