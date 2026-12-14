package se.sundsvall.supportmanagement.integration.db.util;

import java.util.List;
import org.apache.commons.lang3.Strings;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigEntity;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigValueEmbeddable;

import static java.util.Objects.isNull;
import static java.util.Optional.ofNullable;
import static org.springframework.http.HttpStatus.NOT_FOUND;

public class ConfigPropertyExtractor {
	private ConfigPropertyExtractor() {}

	public static final String PROPERTY_DISPLAY_NAME = "DISPLAY_NAME";
	public static final String PROPERTY_SHORT_CODE = "SHORT_CODE";
	public static final String PROPERTY_NOTIFICATION_TTL_IN_DAYS = "NOTIFICATION_TTL_IN_DAYS";
	public static final String PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS = "SOFT_DELETED_RETENTION_IN_DAYS";
	public static final String PROPERTY_ERRAND_RETENTION_IN_DAYS = "ERRAND_RETENTION_IN_DAYS";
	public static final String PROPERTY_ACCESS_CONTROL = "ACCESS_CONTROL";
	public static final String PROPERTY_NOTIFY_REPORTER = "NOTIFY_REPORTER";
	public static final String PROPERTY_ROLE_BASED_MAPPING = "ROLE_BASED_MAPPING";
	public static final String PROPERTY_RESOURCE_ACCESS_CONTROL = "RESOURCE_ACCESS_CONTROL";
	public static final String PROPERTY_SINGLE_DECISION_PER_ERRAND = "SINGLE_DECISION_PER_ERRAND";
	public static final String PROPERTY_PROCESS_CONSUMER = "PROCESS_CONSUMER";
	public static final String PROPERTY_PROCESS_TRIGGER = "PROCESS_TRIGGER";
	public static final String PROPERTY_TELIA_ACE_WORK_ITEM_ENABLED = "TELIA_ACE_WORK_ITEM_ENABLED";
	public static final String PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL = "TELIA_ACE_WORK_ITEM_BASE_URL";
	public static final String PROPERTY_EXCLUDE_EVENT_DESCRIPTIONS_IN_EMAIL = "EXCLUDE_EVENT_DESCRIPTIONS_IN_EMAIL";
	public static final String PROPERTY_SMS_NOTIFICATIONS_ENABLED = "SMS_NOTIFICATIONS_ENABLED";
	public static final String PROPERTY_BASE_URL = "BASE_URL";
	public static final String PROPERTY_REPORTER_PROFILE_ID = "REPORTER_PROFILE_ID";
	public static final String PROPERTY_NEW_SUBSCRIBER_CHANNELS = "NEW_SUBSCRIBER_CHANNELS";

	/**
	 * Get the value for provided key as the type that is defined for the key/value-pair or null if no property matching
	 * provided key is found.
	 *
	 * @param  nullableNamespaceConfigEntity config entity to find property value in
	 * @param  key                           value of key to match
	 * @return                               value for property whos key is matching sent in key or null if no match is
	 *                                       found
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Object> T getNullableValue(NamespaceConfigEntity nullableNamespaceConfigEntity, String key) {
		return (T) ofNullable(nullableNamespaceConfigEntity).orElse(NamespaceConfigEntity.create())
			.getValues().stream()
			.filter(configValue -> Strings.CI.equals(key, configValue.getKey()))
			.map(ConfigPropertyExtractor::asTyped)
			.findFirst()
			.orElse(null);
	}

	/**
	 * Get every value stored for provided key, as the type that is defined for the key/value-pair, or an empty list if no
	 * property matching provided key is found.
	 * <p>
	 * The multivalued counterpart to {@link #getNullableValue(NamespaceConfigEntity, String)}, which takes the first row
	 * and discards the rest. A key that may hold several rows must be read through this method.
	 *
	 * @param  nullableNamespaceConfigEntity config entity to find property values in
	 * @param  key                           value of key to match
	 * @return                               every value stored under provided key, in the order the rows are held
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Object> List<T> getValues(NamespaceConfigEntity nullableNamespaceConfigEntity, String key) {
		return (List<T>) ofNullable(nullableNamespaceConfigEntity).orElse(NamespaceConfigEntity.create())
			.getValues().stream()
			.filter(configValue -> Strings.CI.equals(key, configValue.getKey()))
			.map(ConfigPropertyExtractor::asTyped)
			.toList();
	}

	/**
	 * Get the value for provided key as the type that is defined for the key/value-pair. Method will throw exception if no
	 * property matching key is found.
	 *
	 * @param  namespaceConfigEntity config entity to find property value in
	 * @param  key                   value of key to match
	 * @return                       value for property whos key is matching sent in key
	 */
	@SuppressWarnings("unchecked")
	public static <T extends Object> T getValue(NamespaceConfigEntity namespaceConfigEntity, String key) {
		if (isNull(namespaceConfigEntity)) {
			throw Problem.valueOf(NOT_FOUND, "No configuration present");
		}

		return (T) ofNullable(getNullableValue(namespaceConfigEntity, key))
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, "No configurationproperty matching key '%s' found in configuration for municipality '%s' and namespace '%s'"
				.formatted(key, namespaceConfigEntity.getMunicipalityId(), namespaceConfigEntity.getNamespace())));
	}

	/**
	 * The value of a key/value-pair as the type that is defined for it.
	 */
	static Object asTyped(final NamespaceConfigValueEmbeddable configValue) {
		return switch (configValue.getType()) {
			case BOOLEAN -> Boolean.valueOf(configValue.getValue());
			case INTEGER -> Integer.valueOf(configValue.getValue());
			case STRING -> String.valueOf(configValue.getValue());
		};
	}
}
