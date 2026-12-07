package se.sundsvall.supportmanagement.model;

import java.util.List;

/**
 * The names of the fields of the errand index that anything but the index itself refers to.
 * <p>
 * The entity mapping declares the fields under these names,
 * {@link se.sundsvall.supportmanagement.model.enums.ErrandField}
 * and {@link se.sundsvall.supportmanagement.model.enums.ProtectedResource} say which of them carry a
 * field or a resource, and the search reads the rest of the index from its descriptor. Naming a field here and nowhere
 * else is what lets a rename be caught by the compiler, and what the index model checks against the index at startup.
 * A name ending in a dot, made with {@link #under}, stands for every field below an object.
 */
public final class ErrandIndex {

	/** The index. */
	public static final String NAME = "errand";

	// Fields of the errand itself
	public static final String MUNICIPALITY_ID = "municipalityId";
	public static final String NAMESPACE = "namespace";
	public static final String ERRAND_NUMBER = "errandNumber";
	public static final String TITLE = "title";
	public static final String TITLE_SORT = "title_sort";
	public static final String STATUS = "status";
	public static final String LIFECYCLE = "lifecycle";
	public static final String RESOLUTION = "resolution";
	public static final String CHANNEL = "channel";
	public static final String CREATED = "created";
	public static final String MODIFIED = "modified";
	public static final String TOUCHED = "touched";
	public static final String DELETED = "deleted";
	public static final String DELETED_BY = "deletedBy";
	public static final String PRIORITY = "priority";
	public static final String DESCRIPTION = "description";
	public static final String CATEGORY = "category";
	public static final String TYPE = "type";
	public static final String REPORTER_USER_ID = "reporterUserId";
	public static final String ASSIGNED_USER_ID = "assignedUserId";
	public static final String ASSIGNED_GROUP_ID = "assignedGroupId";
	public static final String BUSINESS_RELATED = "businessRelated";
	public static final String SUSPENDED_FROM = "suspendedFrom";
	public static final String SUSPENDED_TO = "suspendedTo";
	public static final String CONTACT_REASON = "contactReason";
	public static final String CONTACT_REASON_DESCRIPTION = "contactReasonDescription";
	public static final String ESCALATION_EMAIL = "escalationEmail";

	// Objects on the errand
	public static final String LABELS = "labels";
	public static final String ACCESS_LABELS = "accessLabels";
	public static final String EXTERNAL_TAGS = "externalTags";
	public static final String STAKEHOLDERS = "stakeholders";
	public static final String PARAMETERS = "parameters";
	public static final String JSON_PARAMETERS = "jsonParameters";
	public static final String JSON_PARAMETERS_TEXT = "jsonParametersText";
	public static final String ATTACHMENTS = "attachments";
	public static final String PHASES = "phases";
	public static final String PHASE = "phase";
	public static final String MEASURES = "measures";
	public static final String DECISIONS = "decisions";
	public static final String STATEMENTS = "statements";
	public static final String INVESTIGATIONS = "investigations";
	public static final String NOTES = "notes";
	public static final String COMMUNICATIONS = "communications";

	// Fields within objects that the search names on its own
	public static final String METADATA_LABEL_ID = "metadataLabelId";
	public static final String ACCESS_LABEL_ID = ACCESS_LABELS + "." + METADATA_LABEL_ID;
	/**
	 * How many access labels an errand carries, which is what lets the index ask that every one of them is among the
	 * labels a user holds. Written by {@link se.sundsvall.supportmanagement.integration.db.search.AccessLabelCountBinder},
	 * and bound to no field of the errand, so a search may
	 * no more name it than it may name the labels themselves.
	 */
	public static final String ACCESS_LABEL_COUNT = "accessLabelCount";

	/**
	 * The field a search looks in when the route answering it leaves no field of the errand open - a role seeing the
	 * status alone, say, which is searched by name and not by word. Declared by
	 * {@link se.sundsvall.supportmanagement.integration.db.search.NoOpenFieldBinder} and written on
	 * no errand ever, so a word without a field finds nothing here while the fielded terms, the disjunctions and the
	 * negations of the query still compose.
	 */
	public static final String NO_OPEN_FIELD = "noOpenField";

	/**
	 * When the document was last written. Written by
	 * {@link se.sundsvall.supportmanagement.integration.db.search.IndexedAtBinder} and bound to no field of the errand.
	 * A rebuild of a namespace writes every errand of it anew and then removes the documents of the namespace it did
	 * not write, which are the ones of errands no longer in the database.
	 */
	public static final String INDEXED_AT = "indexedAt";

	/**
	 * The layout of the index, kept in the {@code _meta} of its mapping. Raised by hand with a change that leaves the
	 * documents already in the index unreachable, or reachable the wrong way, without the mapping refusing it - a change
	 * of where a field is written, or of a dynamic template in {@code search-mapping.json}. An index of another layout
	 * is reported by the health of the service as wanting a full reindex, which writes the current layout. A change the
	 * mapping refuses is reported without this, and one the nightly reindex puts right needs no raise.
	 */
	// 2: every scalar of a JSON parameter written one step below its path (JsonParametersBinder.VALUE)
	public static final int LAYOUT_VERSION = 2;

	public static final String EXTERNAL_TAG_VALUE = EXTERNAL_TAGS + ".value";
	public static final String STAKEHOLDER_EXTERNAL_ID = STAKEHOLDERS + ".externalId";

	/**
	 * The keyword fields a word without a field is looked for in besides the text: the identifiers a user is likely to
	 * paste into a search box.
	 */
	public static final List<String> IDENTIFIER_FIELDS = List.of(ERRAND_NUMBER, EXTERNAL_TAG_VALUE, STAKEHOLDER_EXTERNAL_ID);

	private ErrandIndex() {}

	/** The start of the names of every field below sent in object. */
	public static String under(final String object) {
		return object + ".";
	}
}
