package se.sundsvall.supportmanagement.service.access;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.core.PropertyPath;
import org.springframework.data.core.PropertyReferenceException;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;

import static java.util.Map.entry;
import static java.util.Objects.isNull;

/**
 * Which properties of the stored errand a route of a grant may be filtered and sorted on.
 * <p>
 * Leaving a field out of the answer is not enough: whether an errand is found by a filter, and where an ordering puts
 * it, say what the field holds. So a property is open only where the answer would have shown the field it belongs to.
 * It is an allow-list. A property nobody placed is closed, which is what becomes of one the API does not show at all.
 *
 * @param readable  what the route may read, null where nothing restricts it
 * @param resources the resources the route reaches on every errand it reaches
 */
record ReadableProperties(Map<ErrandField, Set<String>> readable, Set<ProtectedResource> resources) {

	/** Known to whoever is answered at all, since a listing is asked of the one and tells the other of every errand. */
	private static final Set<String> ALWAYS_OPEN = Set.of("municipalityId", "namespace");

	private static final String ATTACHMENTS = "attachments";

	private static final Map<String, ErrandField> FIELDS = Map.ofEntries(
		entry("id", ErrandField.ID),
		entry("errandNumber", ErrandField.ERRAND_NUMBER),
		entry("title", ErrandField.TITLE),
		entry("status", ErrandField.STATUS),
		entry("lifecycle", ErrandField.LIFECYCLE),
		entry("resolution", ErrandField.RESOLUTION),
		entry("channel", ErrandField.CHANNEL),
		entry("created", ErrandField.CREATED),
		entry("modified", ErrandField.MODIFIED),
		entry("touched", ErrandField.TOUCHED),
		entry("deleted", ErrandField.DELETED),
		entry("deletedBy", ErrandField.DELETED_BY),
		entry("priority", ErrandField.PRIORITY),
		entry("description", ErrandField.DESCRIPTION),
		entry("category", ErrandField.CLASSIFICATION),
		entry("type", ErrandField.CLASSIFICATION),
		entry("reporterUserId", ErrandField.REPORTER_USER_ID),
		entry("assignedUserId", ErrandField.ASSIGNED_USER_ID),
		entry("assignedGroupId", ErrandField.ASSIGNED_GROUP_ID),
		entry("businessRelated", ErrandField.BUSINESS_RELATED),
		entry("suspendedFrom", ErrandField.SUSPENSION),
		entry("suspendedTo", ErrandField.SUSPENSION),
		entry("contactReasonEntity", ErrandField.CONTACT_REASON),
		entry("contactReasonDescription", ErrandField.CONTACT_REASON_DESCRIPTION),
		entry("escalationEmail", ErrandField.ESCALATION_EMAIL),
		entry("labels", ErrandField.LABELS),
		entry("stakeholders", ErrandField.STAKEHOLDERS),
		entry("measures", ErrandField.MEASURES),
		entry("phases", ErrandField.PHASES),
		entry("actions", ErrandField.ACTIONS),
		entry("version", ErrandField.VERSION),
		entry("parameters", ErrandField.PARAMETERS),
		entry("jsonParameters", ErrandField.JSON_PARAMETERS),
		entry("externalTags", ErrandField.EXTERNAL_TAGS));

	boolean allowAll(final Collection<String> properties) {
		return properties.stream().allMatch(this::allows);
	}

	private boolean allows(final String property) {
		final var path = pathOf(property);
		if (path.isEmpty()) {
			// No property of an errand, which the repository refuses in its own words where the route is held to nothing
			return isNull(readable);
		}
		if (!resources.contains(ProtectedResource.ATTACHMENT) && reaches(path.get(), AttachmentEntity.class)) {
			return false;
		}
		if (isNull(readable)) {
			return true;
		}
		// Every child of an errand carries a reference back to it, so stakeholders.errandEntity.priority reaches by a
		// detour what priority names outright
		if (reaches(path.get(), ErrandEntity.class)) {
			return false;
		}

		final var name = path.get().getSegment();
		return ALWAYS_OPEN.contains(name) || ATTACHMENTS.equals(name) || isReadInWhole(FIELDS.get(name));
	}

	/** A field granted single keys is closed, since a filter on the collection asks about the other keys as well. */
	private boolean isReadInWhole(final ErrandField field) {
		return Optional.ofNullable(field).map(readable::get).filter(Set::isEmpty).isPresent();
	}

	private static boolean reaches(final PropertyPath path, final Class<?> type) {
		return path.stream().anyMatch(segment -> type.equals(segment.getType()));
	}

	private static Optional<PropertyPath> pathOf(final String property) {
		try {
			return Optional.of(PropertyPath.from(property, ErrandEntity.class));
		} catch (final PropertyReferenceException _) {
			return Optional.empty();
		}
	}
}
