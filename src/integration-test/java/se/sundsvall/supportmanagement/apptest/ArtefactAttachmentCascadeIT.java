package se.sundsvall.supportmanagement.apptest;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;

import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;

/**
 * The six removal cases the attachment link has to survive, and the linking and purpose of an errand attachment.
 * <p>
 * Every removal case verifies <b>both</b> halves of its requirement - that the right link or row went, and that the
 * right one stayed - through the API: by reading the artefacts and the attachments of the errand, or, where the whole
 * errand is removed, by the removal getting past the foreign keys and by reading the notes of another errand.
 */
@WireMockAppTestSuite(files = "classpath:/ArtefactAttachmentCascadeIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
@SqlMergeMode(MERGE)
class ArtefactAttachmentCascadeIT extends AbstractAppTest {

	private static final String NAMESPACE = "NAMESPACE-ARTEFACT";
	private static final String MUNICIPALITY_ID = "2281";
	private static final String ERRAND_ID = "a0000000-0000-0000-0000-000000000001";
	private static final String OTHER_ERRAND_ID = "cc236cf1-c00f-4479-8341-ecf5dd90b5b9";

	private static final String STATEMENT_ID = "f1000000-0000-0000-0000-000000000001";
	private static final String INVESTIGATION_ID = "f2000000-0000-0000-0000-000000000001";
	private static final String DECISION_ID = "f4000000-0000-0000-0000-000000000001";
	private static final String MEASURE_ID = "ee000000-0000-0000-0000-000000000200";
	private static final String NOTE_ID = "a7000000-0000-0000-0000-000000000001";
	private static final String ATTACHMENT_ID = "a5000000-0000-0000-0000-000000000001";
	private static final String SUPPORTING_PURPOSE_ID = "f6000000-0000-0000-0000-000000000001";
	private static final String RESPONSE_PURPOSE_ID = "f6000000-0000-0000-0000-000000000002";

	/** An attachment of the same errand that nothing is linked to. */
	private static final String UNLINKED_ATTACHMENT_ID = "a5000000-0000-0000-0000-000000000002";

	/** An attachment of the other errand, used to show that a link across errands cannot be made. */
	private static final String OTHER_ERRAND_ATTACHMENT_ID = "c697642d-4d8d-4b07-8816-025a2734b09a";

	private static final String ERRAND_PATH = "/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/errands/" + ERRAND_ID;
	private static final String OTHER_ERRAND_PATH = "/" + MUNICIPALITY_ID + "/NAMESPACE-1/errands/" + OTHER_ERRAND_ID;
	private static final String ATTACHMENTS_PATH = ERRAND_PATH + "/attachments";
	private static final String STATEMENT_PATH = ERRAND_PATH + "/statements/" + STATEMENT_ID;
	private static final String INVESTIGATION_PATH = ERRAND_PATH + "/investigations/" + INVESTIGATION_ID;
	private static final String DECISION_PATH = ERRAND_PATH + "/decisions/" + DECISION_ID;
	private static final String MEASURE_PATH = ERRAND_PATH + "/measures/" + MEASURE_ID;
	private static final String NOTE_PATH = ERRAND_PATH + "/errand-notes/" + NOTE_ID;
	private static final String CALLER = "jane02doe; type=adAccount";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	/**
	 * Case 1 - the attachment is removed with SQL, where Hibernate does not see it, as the purge job or a manual
	 * correction would. The {@code on delete cascade} of the foreign keys takes every link with it, and none of the
	 * artefacts it was linked to.
	 */
	@Test
	void test01_deletingAttachmentOutsideHibernateRemovesLinksButKeepsArtefacts() {

		readArtefacts("linked");

		jdbcTemplate.update("delete from attachment where id = ?", ATTACHMENT_ID);

		readArtefacts("unlinked");
		verifyStubs();
	}

	/**
	 * Case 2 - the attachment is unlinked from the statement. The link goes; the attachment stays on the errand.
	 */
	@Test
	void test02_unlinkingKeepsAttachmentOnErrand() {

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments/" + ATTACHMENT_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		read(STATEMENT_PATH, "statement.json");
		read(ATTACHMENTS_PATH, "attachments.json");
		verifyStubs();
	}

	/**
	 * Case 3 - the statement is removed. Its links go; the attachments they pointed at stay on the errand.
	 */
	@Test
	void test03_deletingStatementKeepsAttachments() {

		setupCall()
			.withServicePath(STATEMENT_PATH)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(STATEMENT_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		verifyStubs();
	}

	/**
	 * Case 4 - the attachment is removed through the attachment list of the errand, which is how the API removes one,
	 * once the note has unlinked it, since a note holds the attachments it links on the errand. Orphan removal takes it
	 * off the errand and the database takes the links of the artefacts with it: every one of them goes, and every
	 * artefact it was linked to stays.
	 */
	@Test
	void test04_deletingAttachmentViaErrandRemovesLinksButKeepsArtefacts() {

		setupCall()
			.withServicePath(NOTE_PATH + "/attachments/" + ATTACHMENT_ID)
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(ATTACHMENTS_PATH + "/" + ATTACHMENT_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		readArtefacts("unlinked");
		verifyStubs();
	}

	/**
	 * Case 5 - the errand is removed while it holds all four artefacts with their sections, terms, parameters and links,
	 * the attachments, and the notes with their participants and links. The foreign keys let the removal through only when
	 * every one of them goes with the errand. The notes of the other errand stay.
	 */
	@Test
	void test05_deletingErrandRemovesEverything() {

		setupCall()
			.withServicePath(ERRAND_PATH)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(OTHER_ERRAND_PATH + "/errand-notes")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse("response.json")
			.sendRequestAndVerifyResponse();
	}

	/**
	 * An attachment of another errand cannot be linked: it is looked up through the errand, so the call gives 404 and no
	 * link is written.
	 */
	@Test
	void test06_linkingAttachmentFromAnotherErrandGives404() {

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments/" + OTHER_ERRAND_ATTACHMENT_ID)
			.withHttpMethod(POST)
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();

		read(STATEMENT_PATH, "statement.json");
		read(OTHER_ERRAND_PATH + "/attachments", "attachments-of-the-other-errand.json");
		verifyStubs();
	}

	/**
	 * Linking an attachment that is already linked gives 409 and writes no second link.
	 */
	@Test
	void test07_linkingTwiceIsAConflict() {

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments/" + ATTACHMENT_ID)
			.withHttpMethod(POST)
			.withExpectedResponseStatus(CONFLICT)
			.sendRequest();

		read(STATEMENT_PATH, "statement.json");
		verifyStubs();
	}

	/**
	 * Uploading through the statement puts the attachment on the errand and links it in one call, and the location
	 * returned is the errand attachment resource.
	 */
	@Test
	void test08_uploadingThroughStatementPutsAttachmentOnErrand() throws Exception {

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments")
			.withHttpMethod(POST)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION,
				List.of(ATTACHMENTS_PATH + "/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		read(STATEMENT_PATH, "statement.json");
		verifyStubs();
	}

	/**
	 * The purpose is written on the attachment, not on any link to it, and the errand shows it in its attachment list.
	 */
	@Test
	void test09_purposeIsWrittenOnTheAttachmentAndShownByTheErrand() {

		setupCall()
			.withServicePath(ATTACHMENTS_PATH + "/" + ATTACHMENT_ID)
			.withHttpMethod(PATCH)
			.withRequest("{\"purpose\":{\"id\":\"" + RESPONSE_PURPOSE_ID + "\"}}")
			.withExpectedResponseStatus(OK)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		read(STATEMENT_PATH, "statement.json");
		verifyStubs();
	}

	/**
	 * A purpose the namespace has not registered is refused, and the purpose already set stays.
	 */
	@Test
	void test10_anUnregisteredPurposeIsRejected() {

		setupCall()
			.withServicePath(ATTACHMENTS_PATH + "/" + ATTACHMENT_ID)
			.withHttpMethod(PATCH)
			.withRequest("{\"purpose\":{\"id\":\"f6000000-0000-0000-0000-0000000000ff\"}}")
			.withExpectedResponseStatus(BAD_REQUEST)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		verifyStubs();
	}

	/**
	 * Clearing the purpose takes the reference away and nothing else: the purpose stays in the metadata of the namespace.
	 */
	@Test
	void test11_clearingThePurposeLeavesTheMetadataAlone() {

		setupCall()
			.withServicePath(ATTACHMENTS_PATH + "/" + ATTACHMENT_ID + "/purpose")
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		read("/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/metadata/attachmentpurposes/" + SUPPORTING_PURPOSE_ID, "purpose.json");
		verifyStubs();
	}

	/**
	 * Linking an attachment and unlinking it again are both changes to the statement, and each moves its version.
	 */
	@Test
	void test12_linkingAndUnlinkingMoveTheVersionOfTheStatement() {

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments/" + UNLINKED_ATTACHMENT_ID)
			.withHttpMethod(POST)
			.withExpectedResponseStatus(CREATED)
			.sendRequest();

		read(STATEMENT_PATH, "statement-linked.json");

		setupCall()
			.withServicePath(STATEMENT_PATH + "/attachments/" + UNLINKED_ATTACHMENT_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		read(STATEMENT_PATH, "statement-unlinked.json");
		verifyStubs();
	}

	/**
	 * Case 6 - the note is removed with SQL, where Hibernate does not see it. The {@code on delete cascade} of the foreign
	 * key of the links takes them with it, and none of the attachments they pointed at.
	 */
	@Test
	@Sql(statements = "delete from note where id = '" + NOTE_ID + "';")
	void test13_deletingNoteOutsideHibernateRemovesLinksButKeepsAttachments() {

		setupCall()
			.withServicePath(NOTE_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		verifyStubs();
	}

	/**
	 * An attachment a note links is not removed through the attachment list of the errand: the call gives 409, and the
	 * attachment, the links of the artefacts and the link of the note all stay as they were, the version of the note
	 * included.
	 */
	@Test
	void test14_deletingAttachmentANoteLinksIsAConflict() {

		setupCall()
			.withServicePath(ATTACHMENTS_PATH + "/" + ATTACHMENT_ID)
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(CONFLICT)
			.sendRequest();

		read(ATTACHMENTS_PATH, "attachments.json");
		readArtefacts("linked");
		verifyStubs();
	}

	/**
	 * Reads the four artefacts and the note the attachment of these cases is linked to, comparing each with its file for
	 * the state.
	 */
	private void readArtefacts(final String state) {
		read(STATEMENT_PATH, "statement-" + state + ".json");
		read(INVESTIGATION_PATH, "investigation-" + state + ".json");
		read(DECISION_PATH, "decision-" + state + ".json");
		read(MEASURE_PATH, "measure-" + state + ".json");
		read(NOTE_PATH, "note-" + state + ".json");
	}

	private void read(final String path, final String responseFile) {
		setupCall()
			.withServicePath(path)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(responseFile)
			.sendRequest();
	}
}
