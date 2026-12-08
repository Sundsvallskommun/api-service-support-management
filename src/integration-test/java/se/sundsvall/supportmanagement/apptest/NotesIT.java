package se.sundsvall.supportmanagement.apptest;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.supportmanagement.Application;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import tools.jackson.core.type.TypeReference;

import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpHeaders.ETAG;
import static org.springframework.http.HttpHeaders.IF_MATCH;
import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.PRECONDITION_FAILED;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA;
import static org.springframework.http.MediaType.TEXT_PLAIN_VALUE;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;
import static se.sundsvall.supportmanagement.Constants.SENT_BY_HEADER;

/**
 * Errand notes stored in SupportManagement, IT tests.
 */
@WireMockAppTestSuite(files = "classpath:/NotesIT/", classes = Application.class)
@ExtendWith(OutputCaptureExtension.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
@SqlMergeMode(MERGE)
class NotesIT extends AbstractAppTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String NAMESPACE = "NAMESPACE-ARTEFACT";
	private static final String ERRAND_ID = "a0000000-0000-0000-0000-000000000001";
	private static final String OTHER_ERRAND_ID = "a0000000-0000-0000-0000-000000000002";
	private static final String NOTE_1 = "a7000000-0000-0000-0000-000000000001";
	private static final String NOTE_2 = "a7000000-0000-0000-0000-000000000002";
	private static final String NOTE_3 = "a7000000-0000-0000-0000-000000000003";
	private static final String NOTE_OF_OTHER_ERRAND = "a7000000-0000-0000-0000-000000000006";

	private static final String ERRAND_PATH = "/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/errands/" + ERRAND_ID;
	private static final String PATH = ERRAND_PATH + "/errand-notes";
	private static final String ATTACHMENTS_PATH = ERRAND_PATH + "/attachments";
	private static final String RESOURCE_CONTROLLED_ERRAND_PATH = "/2506/NAMESPACE-2507/errands/9b2a7c14-3d5e-4f60-8a91-2c3d4e5f6a7b";
	private static final String RESOURCE_CONTROLLED_PATH = RESOURCE_CONTROLLED_ERRAND_PATH + "/errand-notes";
	private static final String RESOURCE_CONTROLLED_NOTE = "a7000000-0000-0000-0000-000000000005";
	private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

	/** Linked to the first note by the test data. */
	private static final String LINKED_ATTACHMENT = "a5000000-0000-0000-0000-000000000001";
	/** An attachment of the errand that nothing is linked to, with a file name before that of the linked one. */
	private static final String UNLINKED_ATTACHMENT = "a5000000-0000-0000-0000-000000000002";
	/** An attachment of the other errand of the namespace, added by {@link #ATTACHMENT_ON_OTHER_ERRAND}. */
	private static final String ATTACHMENT_OF_OTHER_ERRAND = "a5000000-0000-0000-0000-000000000003";
	/** Linked to the note of the resource controlled errand by {@link #ATTACHMENTS_ON_RESOURCE_CONTROLLED_ERRAND}. */
	private static final String RESOURCE_CONTROLLED_LINKED_ATTACHMENT = "a5000000-0000-0000-0000-000000000004";
	/** An attachment of the resource controlled errand that nothing is linked to. */
	private static final String RESOURCE_CONTROLLED_UNLINKED_ATTACHMENT = "a5000000-0000-0000-0000-000000000005";

	private static final String REQUEST_FILE = "request.json";
	private static final String RESPONSE_FILE = "response.json";
	private static final String NOTE_RESPONSE_FILE = "note.json";
	private static final String REVISIONS_RESPONSE_FILE = "revisions.json";
	private static final String CALLER = "jane02doe; type=adAccount";

	private static final String OTHER_ERRAND = """
		INSERT INTO errand(municipality_id, id, namespace, priority, status, title, type, created, errand_number, business_related, touched)
		VALUES ('2281', 'a0000000-0000-0000-0000-000000000002', 'NAMESPACE-ARTEFACT', 'LOW', 'STATUS-1', 'Ett annat ärende', 'TYPE-1',
		        '2024-01-10 12:00:00.000', 'AR-24010002', false, '2024-01-10 12:00:00.000');
		""";
	private static final String NOTE_ON_OTHER_ERRAND = """
		INSERT INTO note(id, errand_id, municipality_id, namespace, role, subject, body, created, created_by, version)
		VALUES ('a7000000-0000-0000-0000-000000000006', 'a0000000-0000-0000-0000-000000000002', '2281', 'NAMESPACE-ARTEFACT', 'FIRST_LINE_SUPPORT',
		        'Samtal', 'Ett samtal om det andra ärendet.', '2026-01-01 10:00:00.000', 'joe01doe', 0);
		""";
	private static final String ATTACHMENT_ON_OTHER_ERRAND = """
		INSERT INTO attachment_data(file) VALUES ('68656a');
		INSERT INTO attachment(id, attachment_data_id, file_name, mime_type, errand_id, namespace, municipality_id, file_size, sequence_number)
		VALUES ('a5000000-0000-0000-0000-000000000003', LAST_INSERT_ID(), 'annat.txt', 'text/plain', 'a0000000-0000-0000-0000-000000000002', 'NAMESPACE-ARTEFACT', '2281', 3, 1);
		""";
	private static final String ATTACHMENTS_ON_RESOURCE_CONTROLLED_ERRAND = """
		INSERT INTO attachment_data(file) VALUES ('68656a');
		INSERT INTO attachment(id, attachment_data_id, file_name, mime_type, errand_id, namespace, municipality_id, file_size, sequence_number)
		VALUES ('a5000000-0000-0000-0000-000000000004', LAST_INSERT_ID(), 'kvitto.txt', 'text/plain', '9b2a7c14-3d5e-4f60-8a91-2c3d4e5f6a7b', 'NAMESPACE-2507', '2506', 3, 1);
		INSERT INTO attachment_data(file) VALUES ('68656a');
		INSERT INTO attachment(id, attachment_data_id, file_name, mime_type, errand_id, namespace, municipality_id, file_size, sequence_number)
		VALUES ('a5000000-0000-0000-0000-000000000005', LAST_INSERT_ID(), 'faktura.txt', 'text/plain', '9b2a7c14-3d5e-4f60-8a91-2c3d4e5f6a7b', 'NAMESPACE-2507', '2506', 3, 2);
		INSERT INTO note_attachment(note_id, attachment_id) VALUES ('a7000000-0000-0000-0000-000000000005', 'a5000000-0000-0000-0000-000000000004');
		""";
	private static final String SOFT_DELETED = "update errand set deleted = '2026-01-05 10:00:00.000', deleted_by = 'joe01doe' where id = '" + ERRAND_ID + "';";
	private static final String CASE_ID = "INSERT INTO external_tag(errand_id, `key`, `value`) VALUES ('" + ERRAND_ID + "', 'CaseId', 'PRH-2026-000123');";
	private static final String ASSIGNED = "update errand set assigned_user_id = 'ass01ign' where id = '" + ERRAND_ID + "';";

	private static final String LOGGED_BODY = "Sökanden berättade i förtroende om sin sjukdom.";
	private static final String LOGGED_NAME = "Robin Nyberg";
	private static final String LOGGED_EXTERNAL_ID = "rob07nyb";
	private static final Pattern MASKED_BODY = Pattern.compile("\\\\?\"body\\\\?\"\\s*:\\s*\\\\?\"\\[masked]\\\\?\"");
	private static final Pattern MASKED_NAME = Pattern.compile("\\\\?\"name\\\\?\"\\s*:\\s*\\\\?\"\\[masked]\\\\?\"");
	private static final Pattern MASKED_EXTERNAL_ID = Pattern.compile("\\\\?\"externalId\\\\?\"\\s*:\\s*\\\\?\"\\[masked]\\\\?\"");

	private static String notePath(final String noteId) {
		return PATH + "/" + noteId;
	}

	private static String revisionsPath(final String noteId) {
		return notePath(noteId) + "/revisions";
	}

	private static String noteAttachmentsPath(final String noteId) {
		return notePath(noteId) + "/attachments";
	}

	private static String noteAttachmentPath(final String noteId, final String attachmentId) {
		return noteAttachmentsPath(noteId) + "/" + attachmentId;
	}

	/**
	 * The note is created by the caller named in the header, and the read-only fields the request carries are left out of
	 * it.
	 */
	@Test
	void test01_createNote() {
		final var headers = setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(PATH + "/" + UUID_PATTERN))
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The participants are read in their order.
	 */
	@Test
	void test02_readNote() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Newest first, and the two notes created at the same moment in the order of their ids. The note of the other errand
	 * of the namespace is not among them.
	 */
	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND
	})
	void test03_findNotes() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test04_findNotesPaged() {
		setupCall()
			.withServicePath(PATH + "?page=2&limit=2")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test05_findNotesByRole() {
		setupCall()
			.withServicePath(PATH + "?role=FIRST_LINE_SUPPORT")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test06_findNotesByCategory() {
		setupCall()
			.withServicePath(PATH + "?category=MEETING")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The fields sent replace the stored ones, the participants as a whole, and the fields left out keep their values.
	 */
	@Test
	void test07_updateNote() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withHeader(IF_MATCH, "\"0\"")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * An empty list of participants removes them all. A patch without If-Match is not checked against the version.
	 */
	@Test
	void test08_updateNoteRemovingTheParticipants() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * A patch carrying the values the note already holds leaves its version, modified time and modifier as they were.
	 */
	@Test
	void test09_updateNoteWithoutChanges() {
		setupCall()
			.withServicePath(notePath(NOTE_2))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withHeader(IF_MATCH, "\"2\"")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("2"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_2))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("2"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		wiremock.verify(0, postRequestedFor(urlPathMatching("/api-eventlog/.*")));

		setupCall()
			.withServicePath(revisionsPath(NOTE_2))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(REVISIONS_RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test10_updateNoteWithStaleIfMatch() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withHeader(IF_MATCH, "\"7\"")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(PRECONDITION_FAILED)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test11_deleteNote() {
		setupCall()
			.withServicePath(notePath(NOTE_3))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withHeader(IF_MATCH, "\"0\"")
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_3))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test12_createNoteWithoutCaller() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test13_createNoteWithCategoryTheNamespaceHasNotRegistered() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(BAD_REQUEST)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * A note is reached through its own errand only, also within the namespace.
	 */
	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND
	})
	void test14_readNoteThroughAnotherErrand() {
		setupCall()
			.withServicePath(notePath(NOTE_OF_OTHER_ERRAND))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath("/" + MUNICIPALITY_ID + "/" + NAMESPACE + "/errands/" + OTHER_ERRAND_ID + "/errand-notes/" + NOTE_OF_OTHER_ERRAND)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.sendRequestAndVerifyResponse();
	}

	@Test
	@Sql(statements = SOFT_DELETED)
	void test15_readNoteOfSoftDeletedErrand() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	@Sql(statements = SOFT_DELETED)
	void test16_createNoteOnSoftDeletedErrand() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Creating, changing and deleting notes, which writes them to the search index in the document of the errand, leaves
	 * the errand as it was: neither its version, its modified time nor a revision of it moves.
	 */
	@Test
	void test17_notesLeaveTheErrandAlone() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_3))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(ERRAND_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(ERRAND_PATH + "/revisions")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(REVISIONS_RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The text of a note and the names and external ids of its participants are masked in the payload log, in the request
	 * and in the response alike.
	 */
	@Test
	void test18_theContentOfANoteIsNeverLogged(final CapturedOutput output) {
		final var headers = setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(output.getAll())
			.doesNotContain(LOGGED_BODY)
			.doesNotContain(LOGGED_NAME)
			.doesNotContain(LOGGED_EXTERNAL_ID);
		assertThat(MASKED_BODY.matcher(output.getAll()).results().count()).as("the text of the request and of the response, masked").isGreaterThanOrEqualTo(2);
		assertThat(MASKED_NAME.matcher(output.getAll()).results().count()).as("the name of the request and of the response, masked").isGreaterThanOrEqualTo(2);
		assertThat(MASKED_EXTERNAL_ID.matcher(output.getAll()).results().count()).as("the external id of the request and of the response, masked").isGreaterThanOrEqualTo(2);
	}

	/**
	 * A user whose labels reach the errand at read and whom the access mapper grants the notes at read reads them.
	 */
	@Test
	void test19_readWithNoteGrantAtRead() {
		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "notr01ead; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The same grants do not reach the writing of a note, and the notes are left as they were.
	 */
	@Test
	void test20_writeWithNoteGrantAtRead() {
		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, "notr02ead; type=adAccount")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "notr02ead; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * A grant of the notes at read/write carries the write, though the labels reach the errand at read only.
	 */
	@Test
	void test21_writeWithNoteGrantAtReadWrite() {
		final var headers = setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, "notrw01; type=adAccount")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(RESOURCE_CONTROLLED_PATH + "/" + UUID_PATTERN))
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "notrw01; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Reaching the errand does not reach its notes: without a grant of the notes they are not read.
	 */
	@Test
	void test22_readWithoutNoteGrant() {
		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "errr01ead; type=adAccount")
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * An empty category removes the category of the note, and the other fields keep their values.
	 */
	@Test
	void test23_updateNoteRemovingTheCategory() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withHeader(IF_MATCH, "\"0\"")
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Creating a note writes revision 0 of it, and an event pointing at that revision under the errand.
	 */
	@Test
	@Sql(statements = CASE_ID)
	void test24_createNoteWritesRevisionZero() {
		final var location = setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.sendRequest()
			.getResponseHeaders()
			.getLocation()
			.getPath();
		final var noteId = location.substring(location.lastIndexOf('/') + 1);

		final var revisions = setupCall()
			.withServicePath(location + "/revisions")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(REVISIONS_RESPONSE_FILE)
			.sendRequest()
			.andReturnBody(new TypeReference<List<Revision>>() {});

		assertThat(revisions).extracting(Revision::getEntityId).containsExactly(noteId);
		final var revisionId = revisions.getFirst().getId();
		wiremock.verify(1, postRequestedFor(urlPathEqualTo("/api-eventlog/" + MUNICIPALITY_ID + "/" + ERRAND_ID))
			.withRequestBody(matchingJsonPath("$.metadata[?(@.key == 'NoteId' && @.value == '" + noteId + "')]"))
			.withRequestBody(matchingJsonPath("$.metadata[?(@.key == 'CurrentRevision' && @.value == '" + revisionId + "')]"))
			.withRequestBody(matchingJsonPath("$[?(@.historyReference == '" + revisionId + "')]")));

		verifyStubs();
	}

	/**
	 * A note without revisions gets revision 0 at its first change and an event without a previous revision. Its next
	 * change gets the next version, the difference between them is that of the text, and deleting the note writes an event
	 * pointing at its latest revision.
	 */
	@Test
	@Sql(statements = CASE_ID)
	void test25_changesOfANoteWriteRevisionsAndEvents() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest("request-first.json")
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest("request-second.json")
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(REVISIONS_RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1) + "/difference?source=0&target=1")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse("difference.json")
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test26_differenceOfAVersionThatDoesNotExist() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1) + "/difference?source=0&target=1")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The revisions of a note are reached through its own errand only, also within the namespace.
	 */
	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND
	})
	void test27_revisionsOfANoteThroughAnotherErrand() {
		setupCall()
			.withServicePath(revisionsPath(NOTE_OF_OTHER_ERRAND))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_OF_OTHER_ERRAND) + "/difference?source=0&target=1")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	@Sql(statements = SOFT_DELETED)
	void test28_revisionsOfANoteOfASoftDeletedErrand() {
		setupCall()
			.withServicePath(revisionsPath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * A grant of the notes does not reach their revisions.
	 */
	@Test
	void test29_readRevisionsWithoutRevisionGrant() {
		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/revisions")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "notr03ead; type=adAccount")
			.withExpectedResponseStatus(FORBIDDEN)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test30_readRevisionsWithRevisionGrant() {
		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/revisions")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, "revlr01; type=adAccount")
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * An event log answering with an error leaves the note written.
	 */
	@Test
	void test31_eventLogAnsweringWithAnErrorLeavesTheNoteWritten() {
		final var headers = setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.sendRequest()
			.getResponseHeaders();

		setupCall()
			.withServicePath(headers.getLocation().getPath())
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The events the event log holds for the notes of the errand are listed with the events of the errand.
	 */
	@Test
	void test32_readTheNoteEventsOfTheErrand() {
		setupCall()
			.withServicePath(ERRAND_PATH + "/events?sort=created,ASC")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The user the errand is assigned to is notified of a note written by another.
	 */
	@Test
	@Sql(statements = ASSIGNED)
	void test33_theAssigneeIsNotifiedOfANote() {
		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.sendRequest();

		setupCall()
			.withServicePath(ERRAND_PATH + "/notifications")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * The user the errand is assigned to is notified of the deletion of a note that has revisions.
	 */
	@Test
	@Sql(statements = ASSIGNED)
	void test34_theAssigneeIsNotifiedOfADeletedNote() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(ERRAND_PATH + "/notifications")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	/**
	 * A file uploaded through the note becomes an attachment of the errand, read with its content through the attachment
	 * resource of the errand, and the note links it among its attachments by file name. The upload is a change of the
	 * note, and writes the event of the new attachment of the errand besides that of the note.
	 */
	@Test
	void test35_uploadAttachmentThroughNote() throws IOException {
		final var location = setupCall()
			.withServicePath(noteAttachmentsPath(NOTE_1))
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(ATTACHMENTS_PATH + "/" + UUID_PATTERN))
			.sendRequest()
			.getResponseHeaders()
			.getLocation()
			.getPath();

		setupCall()
			.withServicePath(location)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(TEXT_PLAIN_VALUE))
			.withExpectedBinaryResponse("test.txt")
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		verifyOneRevisionAndOneUpdateEventOf(NOTE_1);
		wiremock.verify(1, postRequestedFor(urlPathEqualTo("/api-eventlog/" + MUNICIPALITY_ID + "/" + ERRAND_ID))
			.withRequestBody(matchingJsonPath("$[?(@.type == 'UPDATE' && @.subType == 'ATTACHMENT')]")));
		wiremock.verify(2, postRequestedFor(urlPathMatching("/api-eventlog/.*")));
		verifyStubs();
	}

	/**
	 * An attachment of the errand is linked to the note, and the attachments of the note are read sorted by file name,
	 * both one note at a time and in the list.
	 */
	@Test
	void test36_linkAttachment() {
		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, UNLINKED_ATTACHMENT))
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(ATTACHMENTS_PATH + "/" + UNLINKED_ATTACHMENT))
			.withJsonAssertOptions(null)
			.withExpectedResponse("attachment.json")
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		verifyOneRevisionAndOneUpdateEventOf(NOTE_1);
		verifyStubs();
	}

	@Test
	void test37_linkAttachmentThatIsAlreadyLinked() {
		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, LINKED_ATTACHMENT))
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(CONFLICT)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		verifyTheFirstNoteIsUnchanged();
		verifyStubs();
	}

	/**
	 * An attachment of another errand of the same namespace is out of reach of the note.
	 */
	@Test
	@Sql(statements = {
		OTHER_ERRAND, ATTACHMENT_ON_OTHER_ERRAND
	})
	void test38_linkAttachmentOfAnotherErrand() {
		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, ATTACHMENT_OF_OTHER_ERRAND))
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		verifyTheFirstNoteIsUnchanged();
		verifyStubs();
	}

	/**
	 * Unlinking takes the attachment off the note, and leaves it on the errand.
	 */
	@Test
	void test39_unlinkAttachment() {
		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, LINKED_ATTACHMENT))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("1"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(ATTACHMENTS_PATH)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse("attachments.json")
			.sendRequest();

		verifyOneRevisionAndOneUpdateEventOf(NOTE_1);
		verifyStubs();
	}

	@Test
	void test40_unlinkAttachmentThatIsNotLinked() {
		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, UNLINKED_ATTACHMENT))
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NOT_FOUND)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		verifyTheFirstNoteIsUnchanged();
		verifyStubs();
	}

	/**
	 * The attachments of a note are reached through its own errand, namespace and municipality only.
	 */
	@Test
	@Sql(statements = {
		OTHER_ERRAND, NOTE_ON_OTHER_ERRAND
	})
	void test41_attachmentsOfANoteThroughAnotherErrand() throws FileNotFoundException {
		for (final var foreignNotePath : List.of(
			notePath(NOTE_OF_OTHER_ERRAND),
			"/" + MUNICIPALITY_ID + "/NAMESPACE-1/errands/" + ERRAND_ID + "/errand-notes/" + NOTE_1,
			"/2262/" + NAMESPACE + "/errands/" + ERRAND_ID + "/errand-notes/" + NOTE_1)) {
			verifyAttachmentsOfTheNoteAreNotFound(foreignNotePath);
		}

		verifyTheFirstNoteIsUnchanged();
		verifyStubs();
	}

	@Test
	@Sql(statements = SOFT_DELETED)
	void test42_attachmentsOfANoteOfASoftDeletedErrand() throws FileNotFoundException {
		verifyAttachmentsOfTheNoteAreNotFound(notePath(NOTE_1));

		wiremock.verify(0, postRequestedFor(urlPathMatching("/api-eventlog/.*")));
		verifyStubs();
	}

	/**
	 * Uploading through a note writes an attachment of the errand, which a grant of the notes does not reach: a caller who
	 * may write the notes but only read the attachments is refused, and nothing is stored.
	 */
	@Test
	void test43_uploadWithoutWriteGrantOfTheAttachments() throws FileNotFoundException {
		final var caller = "notatt01; type=adAccount";

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments")
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, caller)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(FORBIDDEN)
			.sendRequest();

		verifyNothingIsStoredOnTheResourceControlledErrand(caller);
		verifyStubs();
	}

	/**
	 * A caller who may write the attachments but only read the notes is refused, and nothing is stored.
	 */
	@Test
	void test44_uploadWithoutWriteGrantOfTheNotes() throws FileNotFoundException {
		final var caller = "attnot01; type=adAccount";

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments")
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, caller)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(FORBIDDEN)
			.sendRequest();

		verifyNothingIsStoredOnTheResourceControlledErrand(caller);
		verifyStubs();
	}

	/**
	 * A caller who may write both the notes and the attachments uploads through the note.
	 */
	@Test
	void test45_uploadWithWriteGrantsOfTheNotesAndTheAttachments() throws IOException {
		final var caller = "notattrw01; type=adAccount";

		final var location = setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments")
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, caller)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(RESOURCE_CONTROLLED_ERRAND_PATH + "/attachments/" + UUID_PATTERN))
			.sendRequest()
			.getResponseHeaders()
			.getLocation()
			.getPath();

		setupCall()
			.withServicePath(location)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withExpectedBinaryResponse("test.txt")
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		verifyStubs();
	}

	/**
	 * The difference between the revisions before and after a link names the attachment linked by its id and its file
	 * name, and nothing else of it, and the next change of the note differs from the link by that change alone.
	 */
	@Test
	void test46_differenceOfALink() {
		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest("request-first.json")
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(noteAttachmentPath(NOTE_1, UNLINKED_ATTACHMENT))
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(CREATED)
			.sendRequest();

		setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(PATCH)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withRequest("request-second.json")
			.withExpectedResponseStatus(OK)
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1) + "/difference?source=0&target=1")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse("difference-of-the-link.json")
			.sendRequest();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1) + "/difference?source=1&target=2")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withJsonAssertOptions(null)
			.withExpectedResponse("difference-after-the-link.json")
			.sendRequestAndVerifyResponse();
	}

	/**
	 * Linking and unlinking are changes of the note, so a caller who may only read the notes is refused both, and the note
	 * is left as it was.
	 */
	@Test
	@Sql(statements = ATTACHMENTS_ON_RESOURCE_CONTROLLED_ERRAND)
	void test47_linkAndUnlinkWithNoteGrantAtRead() {
		final var caller = "notr01ead; type=adAccount";

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments/" + RESOURCE_CONTROLLED_UNLINKED_ATTACHMENT)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(FORBIDDEN)
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments/" + RESOURCE_CONTROLLED_LINKED_ATTACHMENT)
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(FORBIDDEN)
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		wiremock.verify(0, postRequestedFor(urlPathMatching("/api-eventlog/.*")));
		verifyStubs();
	}

	/**
	 * Linking and unlinking need the grant of the notes alone: a caller who may write the notes and has no grant of the
	 * attachments links one, gets back what the errand holds about it, and unlinks another.
	 */
	@Test
	@Sql(statements = ATTACHMENTS_ON_RESOURCE_CONTROLLED_ERRAND)
	void test48_linkAndUnlinkWithNoteGrantAtReadWriteWithoutAttachmentGrant() {
		final var caller = "notrw01; type=adAccount";

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments/" + RESOURCE_CONTROLLED_UNLINKED_ATTACHMENT)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of(RESOURCE_CONTROLLED_ERRAND_PATH + "/attachments/" + RESOURCE_CONTROLLED_UNLINKED_ATTACHMENT))
			.withJsonAssertOptions(null)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE + "/attachments/" + RESOURCE_CONTROLLED_LINKED_ATTACHMENT)
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequest();

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("2"))
			.withJsonAssertOptions(null)
			.withExpectedResponse(NOTE_RESPONSE_FILE)
			.sendRequest();

		verifyStubs();
	}

	/**
	 * Verifies that the note has one revision, revision 0 since the test data gives the note none, and that one update
	 * event of the note has been written.
	 */
	private void verifyOneRevisionAndOneUpdateEventOf(final String noteId) {
		wiremock.verify(1, postRequestedFor(urlPathEqualTo("/api-eventlog/" + MUNICIPALITY_ID + "/" + ERRAND_ID))
			.withRequestBody(matchingJsonPath("$[?(@.type == 'UPDATE' && @.sourceType == 'Note')]"))
			.withRequestBody(matchingJsonPath("$.metadata[?(@.key == 'NoteId' && @.value == '" + noteId + "')]")));

		final var revisions = setupCall()
			.withServicePath(revisionsPath(noteId))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.sendRequest()
			.andReturnBody(new TypeReference<List<Revision>>() {});
		assertThat(revisions).extracting(Revision::getVersion).containsExactly(0);
	}

	/**
	 * Verifies that the first note is as the test data has it: at version 0, linked to its one attachment, without
	 * revisions, and that no event has been written.
	 */
	private void verifyTheFirstNoteIsUnchanged() {
		wiremock.verify(0, postRequestedFor(urlPathMatching("/api-eventlog/.*")));

		final var note = setupCall()
			.withServicePath(notePath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.sendRequest()
			.andReturnBody(new TypeReference<Note>() {});
		assertThat(note.getAttachments()).extracting(ErrandAttachment::getId).containsExactly(LINKED_ATTACHMENT);
		assertThat(note.getModifiedBy()).isNull();

		setupCall()
			.withServicePath(revisionsPath(NOTE_1))
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse("[]")
			.sendRequest();
	}

	private void verifyAttachmentsOfTheNoteAreNotFound(final String notePath) throws FileNotFoundException {
		setupCall()
			.withServicePath(notePath + "/attachments")
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withContentType(MULTIPART_FORM_DATA)
			.withRequestFile("attachment", "test.txt")
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();

		setupCall()
			.withServicePath(notePath + "/attachments/" + UNLINKED_ATTACHMENT)
			.withHttpMethod(POST)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();

		setupCall()
			.withServicePath(notePath + "/attachments/" + LINKED_ATTACHMENT)
			.withHttpMethod(DELETE)
			.withHeader(SENT_BY_HEADER, CALLER)
			.withExpectedResponseStatus(NOT_FOUND)
			.sendRequest();
	}

	/**
	 * Verifies, as the caller, that the resource controlled errand still has no attachments and that its note links none,
	 * and that no event has been written.
	 */
	private void verifyNothingIsStoredOnTheResourceControlledErrand(final String caller) {
		wiremock.verify(0, postRequestedFor(urlPathMatching("/api-eventlog/.*")));

		setupCall()
			.withServicePath(RESOURCE_CONTROLLED_ERRAND_PATH + "/attachments")
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse("[]")
			.sendRequest();

		final var note = setupCall()
			.withServicePath(RESOURCE_CONTROLLED_PATH + "/" + RESOURCE_CONTROLLED_NOTE)
			.withHttpMethod(GET)
			.withHeader(SENT_BY_HEADER, caller)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(ETAG, List.of("0"))
			.sendRequest()
			.andReturnBody(new TypeReference<Note>() {});
		assertThat(note.getAttachments()).isEmpty();
	}
}
