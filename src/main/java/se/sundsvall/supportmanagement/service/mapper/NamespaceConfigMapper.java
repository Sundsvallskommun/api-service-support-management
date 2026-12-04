package se.sundsvall.supportmanagement.service.mapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.apache.commons.lang3.EnumUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import se.sundsvall.supportmanagement.api.model.config.AccessDefinition;
import se.sundsvall.supportmanagement.api.model.config.AccessFieldDefinition;
import se.sundsvall.supportmanagement.api.model.config.AccessLevel;
import se.sundsvall.supportmanagement.api.model.config.AccessResourceDefinition;
import se.sundsvall.supportmanagement.api.model.config.FieldAccess;
import se.sundsvall.supportmanagement.api.model.config.LimitedReadAccess;
import se.sundsvall.supportmanagement.api.model.config.NamespaceConfig;
import se.sundsvall.supportmanagement.api.model.config.ReporterAccess;
import se.sundsvall.supportmanagement.api.model.config.ResourceAccess;
import se.sundsvall.supportmanagement.api.model.config.RoleFieldRestriction;
import se.sundsvall.supportmanagement.api.model.subscriber.NotificationChannelType;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigAccessGrantEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigEntity;
import se.sundsvall.supportmanagement.integration.db.model.NamespaceConfigValueEmbeddable;
import se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor;
import se.sundsvall.supportmanagement.model.enums.AccessGrantScope;
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.EventSubType;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.model.enums.ValueType;

import static java.util.Collections.emptyList;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.joining;
import static org.apache.commons.lang3.ObjectUtils.isEmpty;
import static se.sundsvall.dept44.util.LogUtils.sanitizeForLogging;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ACCESS_CONTROL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_BASE_URL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_DISPLAY_NAME;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ERRAND_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_EXCLUDE_EVENT_DESCRIPTIONS_IN_EMAIL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NEW_SUBSCRIBER_CHANNELS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NOTIFICATION_TTL_IN_DAYS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NOTIFY_REPORTER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_PROCESS_CONSUMER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_PROCESS_TRIGGER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_REPORTER_PROFILE_ID;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_RESOURCE_ACCESS_CONTROL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ROLE_BASED_MAPPING;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SHORT_CODE;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SINGLE_DECISION_PER_ERRAND;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SMS_NOTIFICATIONS_ENABLED;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_TELIA_ACE_WORK_ITEM_ENABLED;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.getNullableValue;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.getValue;
import static se.sundsvall.supportmanagement.model.enums.AccessGrantScope.LIMITED;
import static se.sundsvall.supportmanagement.model.enums.AccessGrantScope.REPORTER;
import static se.sundsvall.supportmanagement.model.enums.RoleAccessType.FIELD;
import static se.sundsvall.supportmanagement.model.enums.RoleAccessType.RESOURCE;
import static se.sundsvall.supportmanagement.model.enums.ValueType.BOOLEAN;
import static se.sundsvall.supportmanagement.model.enums.ValueType.INTEGER;
import static se.sundsvall.supportmanagement.model.enums.ValueType.STRING;

@Component
public class NamespaceConfigMapper {

	private static final Logger LOG = LoggerFactory.getLogger(NamespaceConfigMapper.class);

	private static final int DEFAULT_NOTIFICATION_TTL_IN_DAYS = 40;

	/**
	 * Separates the field name from the key it is limited to, e.g. "PARAMETERS:contactChannel". Only the first occurrence
	 * separates, so keys may themselves contain the separator.
	 */
	private static final String KEY_SEPARATOR = ":";

	/**
	 * Separates the channels of the stored list of channels new subscribers are given.
	 */
	private static final String CHANNEL_SEPARATOR = ",";

	private static final Comparator<FieldAtLevel> FIELD_AT_LEVEL_ORDER = Comparator
		.comparing(FieldAtLevel::field)
		.thenComparing(FieldAtLevel::level, Comparator.nullsFirst(Comparator.naturalOrder()));

	/**
	 * The values the access configuration accepts, for a client configuring access to read. Each field also carries the
	 * property it names on the errand, and each resource the path it is guarded on, so that a configuration can be
	 * matched up with what the access of an errand reports.
	 */
	public AccessDefinition toAccessDefinition() {
		return AccessDefinition.create()
			.withFields(Arrays.stream(ErrandField.values())
				.map(field -> AccessFieldDefinition.create()
					.withField(field.name())
					.withProperty(field.getPropertyName())
					.withKeyed(field.isKeyed()))
				.toList())
			.withResources(Arrays.stream(ProtectedResource.values())
				.map(resource -> AccessResourceDefinition.create()
					.withResource(resource.name())
					.withPath(resource.getPath())
					.withErrandScoped(resource.isErrandScoped()))
				.toList());
	}

	public NamespaceConfigEntity toEntity(final NamespaceConfig config, final String namespace, final String municipalityId) {
		final var entity = NamespaceConfigEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_DISPLAY_NAME, config.getDisplayName(), STRING))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_SHORT_CODE, config.getShortCode(), STRING))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_ACCESS_CONTROL, String.valueOf(config.isAccessControl()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_NOTIFY_REPORTER, String.valueOf(config.isNotifyReporter()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_ROLE_BASED_MAPPING, String.valueOf(config.isRoleBasedMapping()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_RESOURCE_ACCESS_CONTROL, String.valueOf(config.isResourceAccessControl()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_SINGLE_DECISION_PER_ERRAND, String.valueOf(config.isSingleDecisionPerErrand()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_EXCLUDE_EVENT_DESCRIPTIONS_IN_EMAIL, String.valueOf(config.isExcludeEventDescriptionsInEmail()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_SMS_NOTIFICATIONS_ENABLED, String.valueOf(config.isSmsNotificationsEnabled()), BOOLEAN))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_NOTIFICATION_TTL_IN_DAYS, String.valueOf(ofNullable(config.getNotificationTTLInDays()).orElse(DEFAULT_NOTIFICATION_TTL_IN_DAYS)), INTEGER))
			.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_TELIA_ACE_WORK_ITEM_ENABLED, String.valueOf(config.isTeliaAceWorkItemEnabled()), BOOLEAN))
			.withAccessGrants(toAccessGrants(config));

		ofNullable(config.getProcessConsumer())
			.ifPresent(consumer -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_PROCESS_CONSUMER, consumer, STRING)));

		ofNullable(config.getProcessTriggers()).orElse(emptyList())
			.forEach(trigger -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_PROCESS_TRIGGER, trigger.name(), STRING)));

		// A stored value may not be null, so an absent url, reporter profile, list of channels or retention of soft deleted
		// errands is left out rather than stored empty
		ofNullable(config.getSoftDeletedRetentionInDays())
			.ifPresent(days -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS, String.valueOf(days), INTEGER)));
		ofNullable(config.getErrandRetentionInDays())
			.ifPresent(days -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_ERRAND_RETENTION_IN_DAYS, String.valueOf(days), INTEGER)));
		ofNullable(config.getTeliaAceWorkItemBaseUrl())
			.ifPresent(baseUrl -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL, baseUrl, STRING)));
		ofNullable(config.getBaseUrl())
			.ifPresent(baseUrl -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_BASE_URL, baseUrl, STRING)));
		ofNullable(config.getReporterProfileId())
			.ifPresent(profileId -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_REPORTER_PROFILE_ID, profileId, STRING)));
		ofNullable(config.getNewSubscriberChannels())
			.ifPresent(channels -> entity.withValue(toNamespaceConfigPropertyEmbeddable(PROPERTY_NEW_SUBSCRIBER_CHANNELS, toStoredChannels(channels), STRING)));
		return entity;
	}

	public List<NamespaceConfig> toNamespaceConfigs(final List<NamespaceConfigEntity> entities) {
		return ofNullable(entities).orElse(emptyList())
			.stream()
			.map(this::toNamespaceConfig)
			.toList();
	}

	private NamespaceConfigValueEmbeddable toNamespaceConfigPropertyEmbeddable(String key, String value, ValueType type) {
		return NamespaceConfigValueEmbeddable.create()
			.withKey(key)
			.withValue(value)
			.withType(type);
	}

	public NamespaceConfig toNamespaceConfig(final NamespaceConfigEntity entity) {
		return NamespaceConfig.create()
			.withNamespace(entity.getNamespace())
			.withMunicipalityId(entity.getMunicipalityId())
			.withCreated(entity.getCreated())
			.withModified(entity.getModified())
			.withDisplayName(getValue(entity, PROPERTY_DISPLAY_NAME))
			.withShortCode(getValue(entity, PROPERTY_SHORT_CODE))
			.withAccessControl(getValue(entity, PROPERTY_ACCESS_CONTROL))
			.withNotifyReporter(getValue(entity, PROPERTY_NOTIFY_REPORTER))
			.withRoleBasedMapping(readOptionalToggle(entity, PROPERTY_ROLE_BASED_MAPPING))
			.withResourceAccessControl(readOptionalToggle(entity, PROPERTY_RESOURCE_ACCESS_CONTROL))
			.withSingleDecisionPerErrand(readOptionalToggle(entity, PROPERTY_SINGLE_DECISION_PER_ERRAND))
			.withExcludeEventDescriptionsInEmail(readOptionalToggle(entity, PROPERTY_EXCLUDE_EVENT_DESCRIPTIONS_IN_EMAIL))
			.withSmsNotificationsEnabled(readOptionalToggle(entity, PROPERTY_SMS_NOTIFICATIONS_ENABLED))
			.withBaseUrl(ConfigPropertyExtractor.getNullableValue(entity, PROPERTY_BASE_URL))
			.withReporterProfileId(ConfigPropertyExtractor.getNullableValue(entity, PROPERTY_REPORTER_PROFILE_ID))
			.withNewSubscriberChannels(toChannels(ConfigPropertyExtractor.getNullableValue(entity, PROPERTY_NEW_SUBSCRIBER_CHANNELS)))
			.withNotificationTTLInDays(getValue(entity, PROPERTY_NOTIFICATION_TTL_IN_DAYS))
			.withSoftDeletedRetentionInDays(ConfigPropertyExtractor.getNullableValue(entity, PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS))
			.withErrandRetentionInDays(ConfigPropertyExtractor.getNullableValue(entity, PROPERTY_ERRAND_RETENTION_IN_DAYS))
			.withProcessConsumer(getNullableValue(entity, PROPERTY_PROCESS_CONSUMER))
			.withProcessTriggers(toProcessTriggers(entity))
			.withTeliaAceWorkItemEnabled(readOptionalToggle(entity, PROPERTY_TELIA_ACE_WORK_ITEM_ENABLED))
			.withTeliaAceWorkItemBaseUrl(ConfigPropertyExtractor.<String>getNullableValue(entity, PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL))
			.withLimitedReadAccess(toLimitedReadAccess(entity))
			.withReporterAccess(toReporterAccess(entity))
			.withRoleFieldRestrictions(toRoleAccesses(entity));
	}

	/**
	 * The channels new subscribers are given, stored as one value listing them in order.
	 */
	private static String toStoredChannels(final List<NotificationChannelType> channels) {
		return channels.stream()
			.distinct()
			.map(NotificationChannelType::name)
			.collect(joining(CHANNEL_SEPARATOR));
	}

	/**
	 * The channels new subscribers are given, or null for a configuration that leaves them to the default. A stored
	 * channel no longer known is passed over.
	 */
	private static List<NotificationChannelType> toChannels(final String storedChannels) {
		return ofNullable(storedChannels)
			.map(value -> Arrays.stream(value.split(CHANNEL_SEPARATOR))
				.map(String::trim)
				.map(name -> EnumUtils.getEnum(NotificationChannelType.class, name))
				.filter(Objects::nonNull)
				.toList())
			.orElse(null);
	}

	/**
	 * Rebuilds the triggers of the namespace from all the rows holding them, read through
	 * {@link ConfigPropertyExtractor#getValues(NamespaceConfigEntity, String)}.
	 * <p>
	 * Values that no longer resolve to a known event sub type are skipped with a warning.
	 */
	public List<EventSubType> toProcessTriggers(final NamespaceConfigEntity entity) {
		final var triggers = ConfigPropertyExtractor.<String>getValues(entity, PROPERTY_PROCESS_TRIGGER).stream()
			.map(value -> {
				final var trigger = EnumUtils.getEnum(EventSubType.class, value);
				if (trigger == null) {
					LOG.warn("Skipping unknown process trigger '{}' for namespace '{}'", sanitizeForLogging(value), sanitizeForLogging(entity.getNamespace()));
				}
				return trigger;
			})
			.filter(Objects::nonNull)
			.sorted()
			.toList();

		return triggers.isEmpty() ? null : triggers;
	}

	/**
	 * Reads a toggle that a configuration may lack, a missing one as disabled.
	 */
	private boolean readOptionalToggle(final NamespaceConfigEntity entity, final String key) {
		return ofNullable(ConfigPropertyExtractor.<Boolean>getNullableValue(entity, key)).orElse(false);
	}

	/**
	 * Flattens the configured access into one row per grant, keyed by scope. A field without keys becomes a single row, a
	 * field with keys becomes one row per key.
	 */
	private List<NamespaceConfigAccessGrantEmbeddable> toAccessGrants(final NamespaceConfig config) {
		final var grants = new ArrayList<NamespaceConfigAccessGrantEmbeddable>();

		ofNullable(config.getLimitedReadAccess()).ifPresent(limitedReadAccess -> {
			// Limited read is read only, so a limited resource grant carries no access level.
			ofNullable(limitedReadAccess.getResources()).orElse(emptyList()).forEach(resource -> grants.add(NamespaceConfigAccessGrantEmbeddable.create()
				.withScope(LIMITED.name())
				.withType(RESOURCE)
				.withValue(resource.name())));

			addFieldGrants(grants, LIMITED.name(), limitedReadAccess.getFields());
		});

		addReporterAccess(grants, config.getReporterAccess());

		ofNullable(config.getRoleFieldRestrictions()).orElse(emptyList())
			.forEach(roleFieldRestrictions -> addFieldGrants(grants, roleFieldRestrictions.getRole(), roleFieldRestrictions.getFields()));

		return grants;
	}

	private void addReporterAccess(final List<NamespaceConfigAccessGrantEmbeddable> grants, final ReporterAccess access) {
		ofNullable(access).ifPresent(reporterAccess -> {
			ofNullable(reporterAccess.getResources()).orElse(emptyList()).forEach(resource -> grants.add(NamespaceConfigAccessGrantEmbeddable.create()
				.withScope(REPORTER.name())
				.withType(RESOURCE)
				.withValue(resource.getResource().name())
				.withAccessLevel(resource.getLevel().name())));

			addFieldGrants(grants, REPORTER.name(), reporterAccess.getFields());
		});
	}

	private void addFieldGrants(final List<NamespaceConfigAccessGrantEmbeddable> grants, final String scope, final List<FieldAccess> fields) {
		ofNullable(fields).orElse(emptyList()).forEach(field -> {
			final var level = ofNullable(field.getLevel()).map(AccessLevel::name).orElse(null);

			if (isEmpty(field.getKeys())) {
				grants.add(toFieldGrant(scope, field.getField().name(), level));
			} else {
				field.getKeys().forEach(key -> grants.add(toFieldGrant(scope, field.getField().name() + KEY_SEPARATOR + key, level)));
			}
		});
	}

	private NamespaceConfigAccessGrantEmbeddable toFieldGrant(final String scope, final String value, final String level) {
		return NamespaceConfigAccessGrantEmbeddable.create()
			.withScope(scope)
			.withType(FIELD)
			.withValue(value)
			.withAccessLevel(level);
	}

	/**
	 * Rebuilds the fields exposed to each role supplied by the access mapper. Reserved scopes are left out, they are
	 * returned through their own parts of the configuration.
	 */
	private List<RoleFieldRestriction> toRoleAccesses(final NamespaceConfigEntity entity) {
		final var roles = ofNullable(entity.getAccessGrants()).orElse(emptyList()).stream()
			.map(NamespaceConfigAccessGrantEmbeddable::getScope)
			.filter(scope -> !EnumUtils.isValidEnumIgnoreCase(AccessGrantScope.class, scope))
			.distinct()
			.sorted()
			.map(scope -> RoleFieldRestriction.create()
				.withRole(scope)
				.withFields(toFieldAccesses(grantsOfScope(entity, scope))))
			.toList();

		return roles.isEmpty() ? null : roles;
	}

	private LimitedReadAccess toLimitedReadAccess(final NamespaceConfigEntity entity) {
		final var grants = grantsOfScope(entity, LIMITED.name());

		return grants.isEmpty() ? null
			: LimitedReadAccess.create()
				.withResources(toResources(grants))
				.withFields(toFieldAccesses(grants));
	}

	private ReporterAccess toReporterAccess(final NamespaceConfigEntity entity) {
		final var grants = grantsOfScope(entity, REPORTER.name());

		return grants.isEmpty() ? null
			: ReporterAccess.create()
				.withResources(toResourceAccesses(grants))
				.withFields(toFieldAccesses(grants));
	}

	/**
	 * Values that no longer resolve to a known resource are skipped with a warning.
	 */
	private List<ProtectedResource> toResources(final List<NamespaceConfigAccessGrantEmbeddable> grants) {
		final var resources = grants.stream()
			.filter(grant -> RESOURCE == grant.getType())
			.map(grant -> {
				final var resource = EnumUtils.getEnum(ProtectedResource.class, grant.getValue());
				if (resource == null) {
					LOG.warn("Skipping unknown resource grant '{}' for scope '{}'", grant.getValue(), grant.getScope());
				}
				return resource;
			})
			.filter(Objects::nonNull)
			.toList();

		return resources.isEmpty() ? null : resources;
	}

	private List<NamespaceConfigAccessGrantEmbeddable> grantsOfScope(final NamespaceConfigEntity entity, final String scope) {
		return ofNullable(entity.getAccessGrants()).orElse(emptyList()).stream()
			.filter(grant -> scope.equalsIgnoreCase(grant.getScope()))
			.sorted(Comparator.comparing(NamespaceConfigAccessGrantEmbeddable::getValue))
			.toList();
	}

	/**
	 * Values that no longer resolve to a known resource or level are skipped with a warning.
	 */
	private List<ResourceAccess> toResourceAccesses(final List<NamespaceConfigAccessGrantEmbeddable> grants) {
		final var resources = grants.stream()
			.filter(grant -> RESOURCE == grant.getType())
			.map(grant -> {
				final var resource = EnumUtils.getEnum(ProtectedResource.class, grant.getValue());
				final var level = EnumUtils.getEnum(AccessLevel.class, grant.getAccessLevel());

				if (resource == null || level == null) {
					LOG.warn("Skipping unknown resource grant '{}' with level '{}' for scope '{}'", grant.getValue(), grant.getAccessLevel(), grant.getScope());
					return null;
				}
				return ResourceAccess.create().withResource(resource).withLevel(level);
			})
			.filter(Objects::nonNull)
			.toList();

		return resources.isEmpty() ? null : resources;
	}

	/**
	 * Values that no longer resolve to a known field are skipped with a warning.
	 * <p>
	 * A grant carrying no key means the whole collection, so it wins over any grant naming individual keys of the same
	 * field at the same level. Grants of the same field at different levels are returned as separate field accesses.
	 */
	private List<FieldAccess> toFieldAccesses(final List<NamespaceConfigAccessGrantEmbeddable> grants) {
		final Map<FieldAtLevel, List<String>> keysByField = new LinkedHashMap<>();
		final Set<FieldAtLevel> wholeCollectionFields = new LinkedHashSet<>();

		grants.stream()
			.filter(grant -> FIELD == grant.getType())
			.forEach(grant -> {
				final var separatorIndex = grant.getValue().indexOf(KEY_SEPARATOR);
				final var fieldName = separatorIndex < 0 ? grant.getValue() : grant.getValue().substring(0, separatorIndex);
				final var field = EnumUtils.getEnum(ErrandField.class, fieldName);

				if (field == null) {
					LOG.warn("Skipping unknown field grant '{}' for scope '{}'", grant.getValue(), grant.getScope());
					return;
				}

				// A level that no longer resolves is read as none at all, leaving the field to follow the errand, which is
				// what every field grant did before levels existed.
				final var grantedField = new FieldAtLevel(field, EnumUtils.getEnum(AccessLevel.class, grant.getAccessLevel()));

				final var keys = keysByField.computeIfAbsent(grantedField, _ -> new ArrayList<>());
				if (separatorIndex >= 0) {
					keys.add(grant.getValue().substring(separatorIndex + 1));
				} else {
					wholeCollectionFields.add(grantedField);
				}
			});

		if (keysByField.isEmpty()) {
			return null;
		}

		return keysByField.entrySet().stream()
			.sorted(Map.Entry.comparingByKey(FIELD_AT_LEVEL_ORDER))
			.map(entry -> FieldAccess.create()
				.withField(entry.getKey().field())
				.withLevel(entry.getKey().level())
				.withKeys(wholeCollectionFields.contains(entry.getKey()) || entry.getValue().isEmpty() ? null : entry.getValue()))
			.toList();
	}

	/**
	 * A field together with the level one scope grants it at, so the same field granted at more than one level - wholesale
	 * at the level of the errand, say, with a single key of it held to read - is kept as separate grants.
	 */
	private record FieldAtLevel(ErrandField field, AccessLevel level) {}
}
