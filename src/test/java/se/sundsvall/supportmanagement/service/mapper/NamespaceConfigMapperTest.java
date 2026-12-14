package se.sundsvall.supportmanagement.service.mapper;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.EventSubType;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;
import se.sundsvall.supportmanagement.model.enums.RoleAccessType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ACCESS_CONTROL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_BASE_URL;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_DISPLAY_NAME;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_ERRAND_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NEW_SUBSCRIBER_CHANNELS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NOTIFICATION_TTL_IN_DAYS;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_NOTIFY_REPORTER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_PROCESS_CONSUMER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_PROCESS_TRIGGER;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_REPORTER_PROFILE_ID;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SHORT_CODE;
import static se.sundsvall.supportmanagement.integration.db.util.ConfigPropertyExtractor.PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS;
import static se.sundsvall.supportmanagement.model.enums.RoleAccessType.FIELD;
import static se.sundsvall.supportmanagement.model.enums.RoleAccessType.RESOURCE;
import static se.sundsvall.supportmanagement.model.enums.ValueType.BOOLEAN;
import static se.sundsvall.supportmanagement.model.enums.ValueType.INTEGER;
import static se.sundsvall.supportmanagement.model.enums.ValueType.STRING;

class NamespaceConfigMapperTest {

	private static final String BASE_URL = "https://draken.example.com";
	private static final String REPORTER_PROFILE_ID = "123e4567-e89b-12d3-a456-426614174000";
	private static final int SOFT_DELETED_RETENTION_IN_DAYS = 90;
	private static final int ERRAND_RETENTION_IN_DAYS = 1095;

	private final NamespaceConfigMapper mapper = new NamespaceConfigMapper();

	private static NamespaceConfigEntity createEntity(final String municipalityId, final String namespace, final String shortCode, final String displayName,
		final OffsetDateTime created, final OffsetDateTime modified, final boolean accessControl, final boolean notifyReporter) {
		return NamespaceConfigEntity.create()
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withValues(List.of(
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ACCESS_CONTROL).withType(BOOLEAN).withValue(String.valueOf(accessControl)),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_DISPLAY_NAME).withType(STRING).withValue(displayName),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFICATION_TTL_IN_DAYS).withType(INTEGER).withValue(String.valueOf(40)),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS).withType(INTEGER).withValue(String.valueOf(SOFT_DELETED_RETENTION_IN_DAYS)),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ERRAND_RETENTION_IN_DAYS).withType(INTEGER).withValue(String.valueOf(ERRAND_RETENTION_IN_DAYS)),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFY_REPORTER).withType(BOOLEAN).withValue(String.valueOf(notifyReporter)),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_SHORT_CODE).withType(STRING).withValue(shortCode),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_BASE_URL).withType(STRING).withValue(BASE_URL),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_REPORTER_PROFILE_ID).withType(STRING).withValue(REPORTER_PROFILE_ID),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NEW_SUBSCRIBER_CHANNELS).withType(STRING).withValue("INTERNAL,EMAIL")))
			.withCreated(created)
			.withModified(modified);
	}

	@ParameterizedTest
	@ValueSource(booleans = {
		true, false
	})
	void toEntity(boolean toggleValue) {
		final var municipalityId = "municipalityId";
		final var namespace = "namespace";
		final var shortCode = "shortCode";
		final var displayName = "displayName";
		final var notificationTTLInDays = 123;

		final var config = NamespaceConfig.create()
			.withDisplayName(displayName)
			.withNotificationTTLInDays(notificationTTLInDays)
			.withSoftDeletedRetentionInDays(SOFT_DELETED_RETENTION_IN_DAYS)
			.withErrandRetentionInDays(ERRAND_RETENTION_IN_DAYS)
			.withShortCode(shortCode)
			.withAccessControl(toggleValue)
			.withNotifyReporter(!toggleValue)
			.withBaseUrl(BASE_URL)
			.withReporterProfileId(REPORTER_PROFILE_ID)
			// A channel named twice is stored once
			.withNewSubscriberChannels(List.of(NotificationChannelType.INTERNAL, NotificationChannelType.EMAIL, NotificationChannelType.INTERNAL));

		final var entity = mapper.toEntity(config, namespace, municipalityId);

		assertThat(entity).hasNoNullFieldsOrPropertiesExcept("id", "created", "modified");
		assertThat(entity.getValues()).allSatisfy(value -> assertThat(value).hasNoNullFieldsOrProperties());

		assertThat(entity.getNamespace()).isEqualTo(namespace);
		assertThat(entity.getMunicipalityId()).isEqualTo(municipalityId);

		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_DISPLAY_NAME)).isEqualTo(displayName);
		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_SHORT_CODE)).isEqualTo(shortCode);
		assertThat((Integer) ConfigPropertyExtractor.getValue(entity, PROPERTY_NOTIFICATION_TTL_IN_DAYS)).isEqualTo(notificationTTLInDays);
		assertThat((Integer) ConfigPropertyExtractor.getValue(entity, PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS)).isEqualTo(SOFT_DELETED_RETENTION_IN_DAYS);
		assertThat((Integer) ConfigPropertyExtractor.getValue(entity, PROPERTY_ERRAND_RETENTION_IN_DAYS)).isEqualTo(ERRAND_RETENTION_IN_DAYS);
		assertThat((Boolean) ConfigPropertyExtractor.getValue(entity, PROPERTY_ACCESS_CONTROL)).isEqualTo(toggleValue);
		assertThat((Boolean) ConfigPropertyExtractor.getValue(entity, PROPERTY_NOTIFY_REPORTER)).isEqualTo(!toggleValue);
		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_BASE_URL)).isEqualTo(BASE_URL);
		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_REPORTER_PROFILE_ID)).isEqualTo(REPORTER_PROFILE_ID);
		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_NEW_SUBSCRIBER_CHANNELS)).isEqualTo("INTERNAL,EMAIL");
	}

	@Test
	void toEntityWithMissingNotificationTTL() {
		final var municipalityId = "municipalityId";
		final var namespace = "namespace";
		final var shortCode = "shortCode";
		final var displayName = "displayName";
		final var accessControl = true;
		final var notifyReporter = true;
		final var config = NamespaceConfig.create()
			.withDisplayName(displayName)
			.withShortCode(shortCode)
			.withAccessControl(accessControl)
			.withNotifyReporter(notifyReporter);

		final var entity = mapper.toEntity(config, namespace, municipalityId);

		assertThat(entity).hasNoNullFieldsOrPropertiesExcept("id", "created", "modified");
		assertThat(entity.getValues()).allSatisfy(value -> assertThat(value).hasNoNullFieldsOrProperties());

		assertThat(entity.getNamespace()).isEqualTo(namespace);
		assertThat(entity.getMunicipalityId()).isEqualTo(municipalityId);

		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_DISPLAY_NAME)).isEqualTo(displayName);
		assertThat((String) ConfigPropertyExtractor.getValue(entity, PROPERTY_SHORT_CODE)).isEqualTo(shortCode);
		assertThat((Integer) ConfigPropertyExtractor.getValue(entity, PROPERTY_NOTIFICATION_TTL_IN_DAYS)).isEqualTo(40);
		assertThat((Boolean) ConfigPropertyExtractor.getValue(entity, PROPERTY_ACCESS_CONTROL)).isEqualTo(accessControl);
		assertThat((Boolean) ConfigPropertyExtractor.getValue(entity, PROPERTY_NOTIFY_REPORTER)).isEqualTo(notifyReporter);
		assertThat(entity.getValues()).extracting(NamespaceConfigValueEmbeddable::getKey).doesNotContain(PROPERTY_BASE_URL, PROPERTY_REPORTER_PROFILE_ID, PROPERTY_NEW_SUBSCRIBER_CHANNELS, PROPERTY_SOFT_DELETED_RETENTION_IN_DAYS,
			PROPERTY_ERRAND_RETENTION_IN_DAYS);
	}

	@Test
	void toNamespaceConfig() {
		final var municipalityId = "municipalityId";
		final var namespace = "namespace";
		final var shortCode = "shortCode";
		final var displayName = "displayName";
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();
		final var accessControl = true;
		final var notifyReporter = true;

		final var entity = createEntity(municipalityId, namespace, shortCode, displayName, created, modified, accessControl, notifyReporter);

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config).hasNoNullFieldsOrPropertiesExcept("notificationTTLInDays", "processConsumer", "processTriggers", "limitedReadAccess", "reporterAccess", "roleFieldRestrictions", "teliaAceWorkItemBaseUrl");
		assertThat(config.getNamespace()).isEqualTo(namespace);
		assertThat(config.getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(config.getDisplayName()).isEqualTo(displayName);
		assertThat(config.getShortCode()).isEqualTo(shortCode);
		assertThat(config.getCreated()).isEqualTo(created);
		assertThat(config.getModified()).isEqualTo(modified);
		assertThat(config.isAccessControl()).isEqualTo(accessControl);
		assertThat(config.isNotifyReporter()).isEqualTo(notifyReporter);
		assertThat(config.getBaseUrl()).isEqualTo(BASE_URL);
		assertThat(config.getReporterProfileId()).isEqualTo(REPORTER_PROFILE_ID);
		assertThat(config.getNewSubscriberChannels()).containsExactly(NotificationChannelType.INTERNAL, NotificationChannelType.EMAIL);
		assertThat(config.getSoftDeletedRetentionInDays()).isEqualTo(SOFT_DELETED_RETENTION_IN_DAYS);
		assertThat(config.getErrandRetentionInDays()).isEqualTo(ERRAND_RETENTION_IN_DAYS);
	}

	@Test
	void toNamespaceConfigPassesOverAChannelNoLongerKnown() {
		final var entity = NamespaceConfigEntity.create()
			.withValues(List.of(
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ACCESS_CONTROL).withType(BOOLEAN).withValue("false"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_DISPLAY_NAME).withType(STRING).withValue("displayName"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFICATION_TTL_IN_DAYS).withType(INTEGER).withValue("40"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFY_REPORTER).withType(BOOLEAN).withValue("false"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_SHORT_CODE).withType(STRING).withValue("shortCode"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NEW_SUBSCRIBER_CHANNELS).withType(STRING).withValue("EMAIL, PIGEON")));

		assertThat(mapper.toNamespaceConfig(entity).getNewSubscriberChannels()).containsExactly(NotificationChannelType.EMAIL);
	}

	@Test
	void toEntityAndBackRoundTripsTeliaAceWorkItemConfig() {
		final var teliaAceWorkItemBaseUrl = "https://draken.sundsvall.se/kontaktsundsvall";
		final var config = NamespaceConfig.create()
			.withDisplayName("displayName")
			.withShortCode("shortCode")
			.withTeliaAceWorkItemEnabled(true)
			.withTeliaAceWorkItemBaseUrl(teliaAceWorkItemBaseUrl);

		final var entity = mapper.toEntity(config, "namespace", "municipalityId");

		assertThat((Boolean) ConfigPropertyExtractor.getValue(entity, ConfigPropertyExtractor.PROPERTY_TELIA_ACE_WORK_ITEM_ENABLED)).isTrue();
		assertThat((String) ConfigPropertyExtractor.getValue(entity, ConfigPropertyExtractor.PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL)).isEqualTo(teliaAceWorkItemBaseUrl);

		final var roundTripped = mapper.toNamespaceConfig(entity);

		assertThat(roundTripped.isTeliaAceWorkItemEnabled()).isTrue();
		assertThat(roundTripped.getTeliaAceWorkItemBaseUrl()).isEqualTo(teliaAceWorkItemBaseUrl);
	}

	@Test
	void toEntityLeavesOutTeliaAceWorkItemBaseUrlWhenNull() {
		final var config = NamespaceConfig.create().withDisplayName("displayName").withShortCode("shortCode");

		final var entity = mapper.toEntity(config, "namespace", "municipalityId");

		assertThat(entity.getValues()).extracting(NamespaceConfigValueEmbeddable::getKey).doesNotContain(ConfigPropertyExtractor.PROPERTY_TELIA_ACE_WORK_ITEM_BASE_URL);
		assertThat(mapper.toNamespaceConfig(entity).getTeliaAceWorkItemBaseUrl()).isNull();
	}

	@Test
	void toNamespaceConfigWithoutBaseUrl() {
		final var entity = NamespaceConfigEntity.create()
			.withValues(List.of(
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_ACCESS_CONTROL).withType(BOOLEAN).withValue("false"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_DISPLAY_NAME).withType(STRING).withValue("displayName"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFICATION_TTL_IN_DAYS).withType(INTEGER).withValue("40"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_NOTIFY_REPORTER).withType(BOOLEAN).withValue("false"),
				NamespaceConfigValueEmbeddable.create().withKey(PROPERTY_SHORT_CODE).withType(STRING).withValue("shortCode")));

		assertThat(mapper.toNamespaceConfig(entity).getBaseUrl()).isNull();
		assertThat(mapper.toNamespaceConfig(entity).getReporterProfileId()).isNull();
		assertThat(mapper.toNamespaceConfig(entity).getNewSubscriberChannels()).isNull();
	}

	@Test
	void toNamespaceConfigs() {
		final var municipalityId = "municipalityId";
		final var namespace = "namespace";
		final var shortCode = "shortCode";
		final var displayName = "displayName";
		final var created = OffsetDateTime.now().minusDays(1);
		final var modified = OffsetDateTime.now();
		final var accessControl = true;
		final var notifyReporter = true;

		final var entities = List.of(createEntity(municipalityId, namespace, shortCode, displayName, created, modified, accessControl, notifyReporter));

		final var configs = mapper.toNamespaceConfigs(entities);

		assertThat(configs).hasSize(1).satisfiesExactly(config -> {
			assertThat(config).hasNoNullFieldsOrPropertiesExcept("processConsumer", "processTriggers", "limitedReadAccess", "reporterAccess", "roleFieldRestrictions", "teliaAceWorkItemBaseUrl");
			assertThat(config.getNamespace()).isEqualTo(namespace);
			assertThat(config.getMunicipalityId()).isEqualTo(municipalityId);
			assertThat(config.getDisplayName()).isEqualTo(displayName);
			assertThat(config.getShortCode()).isEqualTo(shortCode);
			assertThat(config.getCreated()).isEqualTo(created);
			assertThat(config.getModified()).isEqualTo(modified);
			assertThat(config.isAccessControl()).isEqualTo(accessControl);
			assertThat(config.isNotifyReporter()).isEqualTo(notifyReporter);
		});
	}

	@Test
	void toNamespaceConfigsFromNull() {
		assertThat(mapper.toNamespaceConfigs(null)).isEmpty();
	}

	@Test
	void toEntityFlattensEachBlockIntoScopedRows() {
		final var config = NamespaceConfig.create()
			.withDisplayName("displayName")
			.withShortCode("shortCode")
			.withLimitedReadAccess(LimitedReadAccess.create().withFields(List.of(FieldAccess.create().withField(ErrandField.STATUS))))
			.withReporterAccess(ReporterAccess.create()
				.withResources(List.of(ResourceAccess.create().withResource(ProtectedResource.COMMUNICATION).withLevel(AccessLevel.R)))
				.withFields(List.of(
					FieldAccess.create().withField(ErrandField.TITLE),
					FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("key-1", "key-2")))))
			.withRoleFieldRestrictions(List.of(RoleFieldRestriction.create()
				.withRole("FIRST_LINE_CASE_OFFICER")
				.withFields(List.of(FieldAccess.create().withField(ErrandField.DESCRIPTION)))));

		final var entity = mapper.toEntity(config, "namespace", "municipalityId");

		assertThat(entity.getAccessGrants())
			.extracting(NamespaceConfigAccessGrantEmbeddable::getScope, NamespaceConfigAccessGrantEmbeddable::getType, NamespaceConfigAccessGrantEmbeddable::getValue, NamespaceConfigAccessGrantEmbeddable::getAccessLevel)
			.containsExactly(
				tuple("LIMITED", FIELD, "STATUS", null),
				tuple("REPORTER", RESOURCE, "COMMUNICATION", "R"),
				tuple("REPORTER", FIELD, "TITLE", null),
				tuple("REPORTER", FIELD, "PARAMETERS:key-1", null),
				tuple("REPORTER", FIELD, "PARAMETERS:key-2", null),
				tuple("FIRST_LINE_CASE_OFFICER", FIELD, "DESCRIPTION", null));
	}

	@Test
	void toNamespaceConfigRebuildsEachBlockFromRows() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true)
			.withAccessGrants(List.of(
				accessGrantRow("LIMITED", FIELD, "STATUS", null),
				accessGrantRow("REPORTER", RESOURCE, "COMMUNICATION", "R"),
				accessGrantRow("REPORTER", FIELD, "TITLE", null),
				accessGrantRow("REPORTER", FIELD, "PARAMETERS:key-1", null),
				accessGrantRow("REPORTER", FIELD, "PARAMETERS:key-2", null),
				accessGrantRow("FIRST_LINE_CASE_OFFICER", FIELD, "DESCRIPTION", null)));

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getLimitedReadAccess().getFields()).containsExactly(FieldAccess.create().withField(ErrandField.STATUS));

		assertThat(config.getReporterAccess().getResources()).containsExactly(ResourceAccess.create().withResource(ProtectedResource.COMMUNICATION).withLevel(AccessLevel.R));
		assertThat(config.getReporterAccess().getFields()).containsExactly(
			FieldAccess.create().withField(ErrandField.TITLE),
			FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("key-1", "key-2")));

		assertThat(config.getRoleFieldRestrictions()).containsExactly(RoleFieldRestriction.create()
			.withRole("FIRST_LINE_CASE_OFFICER")
			.withFields(List.of(FieldAccess.create().withField(ErrandField.DESCRIPTION))));
	}

	@Test
	void toNamespaceConfigLetsAKeylessGrantWinOverAKeyedOneForTheSameField() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true)
			.withAccessGrants(List.of(
				accessGrantRow("FIRST_LINE_CASE_OFFICER", FIELD, "PARAMETERS", null),
				accessGrantRow("FIRST_LINE_CASE_OFFICER", FIELD, "PARAMETERS:key-1", null)));

		final var config = mapper.toNamespaceConfig(entity);

		// A grant without keys means the whole collection, so it may not be narrowed by a grant naming a single key.
		assertThat(config.getRoleFieldRestrictions()).containsExactly(RoleFieldRestriction.create()
			.withRole("FIRST_LINE_CASE_OFFICER")
			.withFields(List.of(FieldAccess.create().withField(ErrandField.PARAMETERS))));
	}

	@Test
	void toNamespaceConfigKeepsAFieldGrantedAtTwoLevelsApart() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true)
			.withAccessGrants(List.of(
				accessGrantRow("FIRST_LINE_CASE_OFFICER", FIELD, "PARAMETERS", null),
				accessGrantRow("FIRST_LINE_CASE_OFFICER", FIELD, "PARAMETERS:read-only", "R")));

		final var config = mapper.toNamespaceConfig(entity);

		// The keyless grant wins only within its own level. Held at another one it is a second grant saying something
		// else, and collapsing the two would lose the narrower of them.
		assertThat(config.getRoleFieldRestrictions()).containsExactly(RoleFieldRestriction.create()
			.withRole("FIRST_LINE_CASE_OFFICER")
			.withFields(List.of(
				FieldAccess.create().withField(ErrandField.PARAMETERS),
				FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("read-only")).withLevel(AccessLevel.R))));
	}

	@Test
	void toEntityWritesTheLevelOfEveryKeyOfAFieldGrant() {
		final var request = NamespaceConfig.create()
			.withRoleFieldRestrictions(List.of(RoleFieldRestriction.create()
				.withRole("FIRST_LINE_CASE_OFFICER")
				.withFields(List.of(FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("key-1", "key-2")).withLevel(AccessLevel.R)))));

		final var entity = mapper.toEntity(request, "namespace", "municipalityId");

		assertThat(entity.getAccessGrants())
			.extracting(NamespaceConfigAccessGrantEmbeddable::getValue, NamespaceConfigAccessGrantEmbeddable::getAccessLevel)
			.containsExactly(tuple("PARAMETERS:key-1", "R"), tuple("PARAMETERS:key-2", "R"));
	}

	@Test
	void toEntityLeavesTheLevelOffAGrantCarryingNone() {
		final var request = NamespaceConfig.create()
			.withRoleFieldRestrictions(List.of(RoleFieldRestriction.create()
				.withRole("FIRST_LINE_CASE_OFFICER")
				.withFields(List.of(FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("key-1"))))));

		final var entity = mapper.toEntity(request, "namespace", "municipalityId");

		// A grant without a level follows the errand, which is stored as no level at all.
		assertThat(entity.getAccessGrants()).singleElement()
			.extracting(NamespaceConfigAccessGrantEmbeddable::getAccessLevel).isNull();
	}

	@Test
	void toNamespaceConfigKeepsKeysContainingTheSeparator() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true)
			.withAccessGrants(List.of(accessGrantRow("LIMITED", FIELD, "PARAMETERS:ns:key", null)));

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getLimitedReadAccess().getFields()).containsExactly(
			FieldAccess.create().withField(ErrandField.PARAMETERS).withKeys(List.of("ns:key")));
	}

	@Test
	void toNamespaceConfigSkipsRowsThatNoLongerResolve() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true)
			.withAccessGrants(List.of(
				accessGrantRow("REPORTER", FIELD, "NO_SUCH_FIELD", null),
				accessGrantRow("REPORTER", RESOURCE, "NO_SUCH_RESOURCE", "R"),
				accessGrantRow("REPORTER", RESOURCE, "ERRAND", "NO_SUCH_LEVEL"),
				accessGrantRow("REPORTER", FIELD, "TITLE", null)));

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getReporterAccess().getResources()).isNull();
		assertThat(config.getReporterAccess().getFields()).containsExactly(FieldAccess.create().withField(ErrandField.TITLE));
	}

	@Test
	void toNamespaceConfigWithoutAccessGrants() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true);

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getLimitedReadAccess()).isNull();
		assertThat(config.getReporterAccess()).isNull();
		assertThat(config.getRoleFieldRestrictions()).isNull();
		assertThat(config.isRoleBasedMapping()).isFalse();
	}

	@Test
	void toEntityWritesEachProcessTriggerAsItsOwnRow() {
		final var config = NamespaceConfig.create()
			.withDisplayName("displayName")
			.withShortCode("shortCode")
			.withProcessConsumer("pw-alkt")
			.withProcessTriggers(List.of(EventSubType.ERRAND, EventSubType.MESSAGE_CONVERSATION_EXTERNAL, EventSubType.DECISION));

		final var entity = mapper.toEntity(config, "namespace", "municipalityId");

		assertThat(entity.getValues())
			.filteredOn(value -> PROPERTY_PROCESS_CONSUMER.equals(value.getKey()) || PROPERTY_PROCESS_TRIGGER.equals(value.getKey()))
			.extracting(NamespaceConfigValueEmbeddable::getKey, NamespaceConfigValueEmbeddable::getValue, NamespaceConfigValueEmbeddable::getType)
			.containsExactly(
				tuple(PROPERTY_PROCESS_CONSUMER, "pw-alkt", STRING),
				tuple(PROPERTY_PROCESS_TRIGGER, "ERRAND", STRING),
				tuple(PROPERTY_PROCESS_TRIGGER, "MESSAGE_CONVERSATION_EXTERNAL", STRING),
				tuple(PROPERTY_PROCESS_TRIGGER, "DECISION", STRING));
	}

	@Test
	void toEntityWithoutProcessConfigurationWritesNoProcessRows() {
		final var config = NamespaceConfig.create()
			.withDisplayName("displayName")
			.withShortCode("shortCode");

		final var entity = mapper.toEntity(config, "namespace", "municipalityId");

		// The value column does not take null, so a namespace running no processes must leave the rows out entirely
		assertThat(entity.getValues())
			.extracting(NamespaceConfigValueEmbeddable::getKey)
			.doesNotContain(PROPERTY_PROCESS_CONSUMER, PROPERTY_PROCESS_TRIGGER);
	}

	@Test
	void toNamespaceConfigReadsEveryProcessTrigger() {
		final var entity = withProcessRows(createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true),
			processRow(PROPERTY_PROCESS_CONSUMER, "pw-alkt"),
			processRow(PROPERTY_PROCESS_TRIGGER, "MESSAGE_CONVERSATION_EXTERNAL"),
			processRow(PROPERTY_PROCESS_TRIGGER, "ERRAND"),
			processRow(PROPERTY_PROCESS_TRIGGER, "DECISION"));

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getProcessConsumer()).isEqualTo("pw-alkt");
		assertThat(config.getProcessTriggers()).containsExactly(EventSubType.DECISION, EventSubType.ERRAND, EventSubType.MESSAGE_CONVERSATION_EXTERNAL);
	}

	@Test
	void toNamespaceConfigSkipsProcessTriggersThatNoLongerResolve() {
		final var entity = withProcessRows(createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true),
			processRow(PROPERTY_PROCESS_TRIGGER, "NO_SUCH_SUB_TYPE"),
			processRow(PROPERTY_PROCESS_TRIGGER, "ERRAND"));

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getProcessTriggers()).containsExactly(EventSubType.ERRAND);
	}

	@Test
	void toNamespaceConfigWithoutProcessConfiguration() {
		final var entity = createEntity("municipalityId", "namespace", "shortCode", "displayName", null, null, true, true);

		final var config = mapper.toNamespaceConfig(entity);

		assertThat(config.getProcessConsumer()).isNull();
		assertThat(config.getProcessTriggers()).isNull();
	}

	/**
	 * Adds process rows to a namespace built by {@link #createEntity}, by rebuilding its immutable rows.
	 */
	private static NamespaceConfigEntity withProcessRows(final NamespaceConfigEntity entity, final NamespaceConfigValueEmbeddable... rows) {
		final var values = new ArrayList<>(entity.getValues());
		values.addAll(List.of(rows));
		return entity.withValues(values);
	}

	private static NamespaceConfigValueEmbeddable processRow(final String key, final String value) {
		return NamespaceConfigValueEmbeddable.create().withKey(key).withValue(value).withType(STRING);
	}

	private static NamespaceConfigAccessGrantEmbeddable accessGrantRow(final String scope, final RoleAccessType type, final String value, final String accessLevel) {
		return NamespaceConfigAccessGrantEmbeddable.create()
			.withScope(scope)
			.withType(type)
			.withValue(value)
			.withAccessLevel(accessLevel);
	}

	/**
	 * Verifies that the access definition publishes every field and every resource, in the order of their enums.
	 */
	@Test
	void toAccessDefinitionPublishesEveryFieldAndResource() {
		final var definition = mapper.toAccessDefinition();

		assertThat(definition.getFields())
			.hasSameSizeAs(ErrandField.values())
			.extracting(AccessFieldDefinition::getField)
			.containsExactly(Arrays.stream(ErrandField.values()).map(Enum::name).toArray(String[]::new));

		assertThat(definition.getResources())
			.hasSameSizeAs(ProtectedResource.values())
			.extracting(AccessResourceDefinition::getResource)
			.containsExactly(Arrays.stream(ProtectedResource.values()).map(Enum::name).toArray(String[]::new));
	}

	/**
	 * Each entry carries what connects the configured value to the rest of the API - the property the access of an errand
	 * reports a field by, and the path an access pattern is matched against.
	 */
	@Test
	void toAccessDefinitionCarriesThePropertyAndThePath() {
		final var definition = mapper.toAccessDefinition();

		assertThat(definition.getFields())
			.filteredOn(field -> "PARAMETERS".equals(field.getField()))
			.singleElement()
			.satisfies(field -> {
				assertThat(field.getProperty()).isEqualTo("parameters");
				assertThat(field.isKeyed()).isTrue();
			});

		assertThat(definition.getResources())
			.filteredOn(resource -> "COMMUNICATION".equals(resource.getResource()))
			.singleElement()
			.satisfies(resource -> {
				assertThat(resource.getPath()).isEqualTo("errand/communication");
				assertThat(resource.isErrandScoped()).isTrue();
			});

		assertThat(definition.getResources())
			.filteredOn(resource -> "NAMESPACE_CONFIG".equals(resource.getResource()))
			.singleElement()
			.satisfies(resource -> assertThat(resource.isErrandScoped()).isFalse());
	}
}
