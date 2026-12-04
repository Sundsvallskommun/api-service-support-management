package se.sundsvall.supportmanagement;

public final class Constants {

	public static final String SUBJECT_TEMPLATE = "Nytt meddelande kopplat till ärendet %s";
	public static final String NAMESPACE_REGEXP = "[\\w|\\-]+";
	public static final String NAMESPACE_VALIDATION_MESSAGE = "can only contain A-Z, a-z, 0-9, - and _";
	/**
	 * A JSON parameter key names one segment of the search index, under which the paths of its value are written with
	 * dots between them. A dot in the key would run the two together - a key of document with the path secret.author and
	 * a key of document.secret with the path author would name one and the same field - so the key holds none.
	 */
	public static final String JSON_PARAMETER_KEY_REGEXP = "[A-Za-z0-9_-]+";
	public static final String JSON_PARAMETER_KEY_VALIDATION_MESSAGE = "can only contain A-Z, a-z, 0-9, - and _";
	public static final String SENT_BY_HEADER = "X-Sent-By";
	/**
	 * The name of Support Management on its errands in the relations of the relation service. The services that relate
	 * their resources to errands here write the same name, without a hyphen.
	 */
	public static final String RELATION_SERVICE = "supportmanagement";
	public static final int PROCESS_KEY_LENGTH = 128;
	public static final String UNKNOWN = "UNKNOWN";
	public static final String EXTERNAL_TAG_KEY_CASE_ID = "CaseId";
	public static final String EXTERNAL_TAG_KEY_NOTE_ID = "NoteId";
	public static final String EXTERNAL_TAG_KEY_EXECUTED_BY = "ExecutedBy";
	public static final String EXTERNAL_TAG_KEY_PREVIOUS_REVISION = "PreviousRevision";
	public static final String EXTERNAL_TAG_KEY_PREVIOUS_VERSION = "PreviousVersion";
	public static final String EXTERNAL_TAG_KEY_CURRENT_REVISION = "CurrentRevision";
	public static final String EXTERNAL_TAG_KEY_CURRENT_VERSION = "CurrentVersion";
	public static final String EXTERNAL_TAG_KEY_NAMESPACE = "Namespace";
	public static final String EXTERNAL_TAG_KEY_CHANNEL = "Channel";
	public static final String EXTERNAL_TAG_KEY_STATUS = "Status";
	/**
	 * The texts of the events a note writes in the history of its errand, whether the note is kept by the notes service or
	 * stored in Support Management.
	 */
	public static final String EVENT_LOG_CREATE_ERRAND_NOTE = "Ärendenotering har skapats.";
	public static final String EVENT_LOG_UPDATE_ERRAND_NOTE = "Ärendenotering har uppdaterats.";
	public static final String EVENT_LOG_DELETE_ERRAND_NOTE = "Ärendenotering har raderats.";

	private Constants() {}
}
