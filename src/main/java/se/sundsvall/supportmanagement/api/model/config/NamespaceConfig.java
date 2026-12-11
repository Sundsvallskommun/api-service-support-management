package se.sundsvall.supportmanagement.api.model.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;
import se.sundsvall.supportmanagement.api.model.subscriber.NotificationChannelType;
import se.sundsvall.supportmanagement.api.validation.ValidErrandRetention;
import se.sundsvall.supportmanagement.model.enums.EventSubType;

import static io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY;

@Schema(description = "Namespace configuration model")
public class NamespaceConfig {

	@Null
	@Schema(description = "Namespace", accessMode = READ_ONLY, examples = "CONTACTCENTER")
	private String namespace;

	@Null
	@Schema(description = "Municipality connected to the namespace", accessMode = READ_ONLY, examples = "2281")
	private String municipalityId;

	@NotNull
	@Schema(description = "Display name for the namespace", examples = "Kontaktcenter")
	private String displayName;

	@NotNull
	@Schema(description = "Prefix for errand numbers in this namespace", examples = "KC")
	private String shortCode;

	@Schema(description = "Time to live (in days) for notifications created in this namespace", examples = "40")
	private Integer notificationTTLInDays;

	@Min(1)
	@Schema(
		description = "Days a soft deleted errand in this namespace is kept before it is deleted for good. Leaving it out keeps soft deleted errands until they are restored or deleted.",
		examples = "90")
	private Integer softDeletedRetentionInDays;

	@Min(1)
	@Max(3650)
	@ValidErrandRetention
	@Schema(
		description = "Days an errand in this namespace is kept after it was last touched before it is purged for good by the nightly purge. Leaving it out purges nothing in the namespace. Must be at least as long as the minimum age the service is configured with (by default two years, which is 730 or 731 days depending on leap days), and at most ten years.",
		examples = "1095")
	private Integer errandRetentionInDays;

	@Schema(description = "Timestamp when the configuration was created", examples = "2000-10-31T01:30:00.000+02:00", accessMode = READ_ONLY)
	private OffsetDateTime created;

	@Schema(description = "Timestamp when the configuration was last modified", examples = "2000-10-31T01:30:00.000+02:00", accessMode = READ_ONLY)
	private OffsetDateTime modified;

	@Schema(description = "If set to true access control will be enabled. If no value is set it defaults to false.", examples = "true")
	private boolean accessControl;

	@Schema(description = "If set to true notification will be sent to the stakeholder when stakeholder with reporter role recieves an internal message. If no value is set it defaults to false.", examples = "true")
	private boolean notifyReporter;

	@Schema(
		description = "If set to true errands are mapped according to the fields configured for the roles held by the requesting user. Users holding no role, and all users when set to false, receive the full errand. If no value is set it defaults to false.",
		examples = "true")
	private boolean roleBasedMapping;

	@Schema(
		description = "If set to true the resources a user may reach are decided by the access mapper in addition to their labels. Leave false until the namespace has resource access configured there, otherwise no resource can be reached. If no value is set it defaults to false.",
		examples = "true")
	private boolean resourceAccessControl;

	@Schema(
		description = "If set to true an errand may hold at most one decision. Leave false where interim decisions, partial decisions or reconsideration occur. If no value is set it defaults to false.",
		examples = "true")
	private boolean singleDecisionPerErrand;

	@Schema(description = "If set to true, errands created or updated via EmailReader are notified to Telia ACE as work items. If no value is set it defaults to false.", examples = "true")
	private boolean teliaAceWorkItemEnabled;

	@Pattern(regexp = "^https?://\\S+$", message = "must be a valid http or https url")
	@Size(max = 230, message = "must be at most 230 characters, leaving room for the errand link appended to it")
	@Schema(description = "Base URL used to build the Draken link sent to Telia ACE, e.g. https://draken.sundsvall.se/kontaktsundsvall. Required when teliaAceWorkItemEnabled is true.", examples = "https://draken.sundsvall.se/kontaktsundsvall")
	private String teliaAceWorkItemBaseUrl;

	@Schema(
		description = "The process engine running the processes of this namespace, which is also the address its events are delivered to. The only one known is pw-alkt. A namespace has exactly one, and leaving it out means the namespace runs no processes at all. It cannot be combined with access control, as the access mapper only grants access to AD accounts",
		examples = "pw-alkt")
	private String processConsumer;

	@Schema(
		description = "The errand changes worth telling the process about. An event whose sub type is not listed here is not published, so a namespace with a process consumer must list ERRAND, for its processes to start, and DECISION, for a process waiting for its decision to learn that it has been made. Commands sent to the process (PROCESS, SIGNAL) are not errand changes, are never filtered by this list and may not be listed. Nor may NOTE and SYSTEM, as no event of theirs is ever published to a process. A change of status or phase is told as STATUS or PHASE apart from the ERRAND event of the change it is part of, as are an assignment (ASSIGNMENT), every label added (LABEL) and a draft being made active (ERRAND_ACTIVATION). An errand being soft deleted or restored is told as ERRAND_DELETION or ERRAND_RESTORATION, and only to a namespace listing them. Messages are logged by the channel they went through, received and sent alike: MESSAGE_EMAIL_EXTERNAL, MESSAGE_SMS_EXTERNAL, MESSAGE_WEB_MESSAGE_EXTERNAL, and MESSAGE_CONVERSATION_EXTERNAL and MESSAGE_CONVERSATION_INTERNAL for messages in conversations with the outside world and within the organisation respectively")
	private List<@NotNull EventSubType> processTriggers;

	@Schema(
		description = "If set to true emails sent to subscribers only name the errands that were updated, without describing what happened to them. If no value is set it defaults to false.",
		examples = "true")
	private boolean excludeEventDescriptionsInEmail;

	@Schema(
		description = "If set to true subscribers may be notified by sms, which only names the errands that were updated and links to them. Events routed to sms in a namespace where it is not enabled are not delivered by sms. If no value is set it defaults to false.",
		examples = "true")
	private boolean smsNotificationsEnabled;

	@Pattern(regexp = "^https?://\\S+$", message = "must be a valid http or https url")
	@Schema(
		description = "Address of an errand in the web application handling errands in this namespace, short of the errand number. Links to errands are made as <baseUrl>/<errandNumber>, a trailing slash on the base url being ignored. Leaving it out means emails carry no links to errands.",
		examples = "https://draken.sundsvall.se/VOF/arende")
	private String baseUrl;

	@ValidUuid(nullable = true)
	@Schema(
		description = "Id of a subscription profile in this namespace. When set, the reporter of an errand is subscribed to the errand with this profile as the errand is created. Leaving it out subscribes no reporter.",
		examples = "123e4567-e89b-12d3-a456-426614174000")
	private String reporterProfileId;

	@Size(min = 1)
	@Schema(
		description = "The channels a subscriber is given when the service creates one for a user, as when a user is assigned an errand without being a subscriber in the namespace. Leaving it out gives such a subscriber the INTERNAL channel alone. Subscribers already present keep their own channels.",
		examples = "[\"INTERNAL\", \"EMAIL\"]")
	private List<@NotNull NotificationChannelType> newSubscriberChannels;

	@Valid
	@Schema(
		description = "What a user whose labels only grant them limited read for an errand may reach on it. Limited read always reaches the errand itself, listing resources here extends it beyond that, up to what read access gives. The fields apply instead of the fields of any role the user holds")
	private LimitedReadAccess limitedReadAccess;

	@Valid
	@Schema(description = "Access given to the reporter of an errand. Leaving it out means reporters get nothing beyond what their labels already grant")
	private ReporterAccess reporterAccess;

	@Valid
	@Schema(description = "Restricts the errand to the listed fields for holders of a role supplied by the access mapper, when role based mapping is active. A role that is not listed is not restricted and sees the errand in full")
	private List<RoleFieldRestriction> roleFieldRestrictions;

	public static NamespaceConfig create() {
		return new NamespaceConfig();
	}

	public String getMunicipalityId() {
		return municipalityId;
	}

	public void setMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
	}

	public NamespaceConfig withMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
		return this;
	}

	public String getNamespace() {
		return namespace;
	}

	public void setNamespace(final String namespace) {
		this.namespace = namespace;
	}

	public NamespaceConfig withNamespace(final String namespace) {
		this.namespace = namespace;
		return this;
	}

	public String getDisplayName() {
		return displayName;
	}

	public void setDisplayName(final String displayName) {
		this.displayName = displayName;
	}

	public NamespaceConfig withDisplayName(final String displayName) {
		this.displayName = displayName;
		return this;
	}

	public String getShortCode() {
		return shortCode;
	}

	public void setShortCode(final String shortCode) {
		this.shortCode = shortCode;
	}

	public NamespaceConfig withShortCode(final String shortCode) {
		this.shortCode = shortCode;
		return this;
	}

	public Integer getNotificationTTLInDays() {
		return notificationTTLInDays;
	}

	public void setNotificationTTLInDays(final Integer notificationTTLInDays) {
		this.notificationTTLInDays = notificationTTLInDays;
	}

	public NamespaceConfig withNotificationTTLInDays(final Integer notificationTTLInDays) {
		this.notificationTTLInDays = notificationTTLInDays;
		return this;
	}

	public Integer getSoftDeletedRetentionInDays() {
		return softDeletedRetentionInDays;
	}

	public void setSoftDeletedRetentionInDays(final Integer softDeletedRetentionInDays) {
		this.softDeletedRetentionInDays = softDeletedRetentionInDays;
	}

	public NamespaceConfig withSoftDeletedRetentionInDays(final Integer softDeletedRetentionInDays) {
		this.softDeletedRetentionInDays = softDeletedRetentionInDays;
		return this;
	}

	public Integer getErrandRetentionInDays() {
		return errandRetentionInDays;
	}

	public void setErrandRetentionInDays(final Integer errandRetentionInDays) {
		this.errandRetentionInDays = errandRetentionInDays;
	}

	public NamespaceConfig withErrandRetentionInDays(final Integer errandRetentionInDays) {
		this.errandRetentionInDays = errandRetentionInDays;
		return this;
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public NamespaceConfig withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public OffsetDateTime getModified() {
		return modified;
	}

	public void setModified(final OffsetDateTime modified) {
		this.modified = modified;
	}

	public NamespaceConfig withModified(final OffsetDateTime modified) {
		this.modified = modified;
		return this;
	}

	public boolean isAccessControl() {
		return accessControl;
	}

	public void setAccessControl(final boolean accessControl) {
		this.accessControl = accessControl;
	}

	public NamespaceConfig withAccessControl(final boolean accessControl) {
		this.accessControl = accessControl;
		return this;
	}

	public boolean isNotifyReporter() {
		return notifyReporter;
	}

	public void setNotifyReporter(final boolean notifyReporter) {
		this.notifyReporter = notifyReporter;
	}

	public NamespaceConfig withNotifyReporter(final boolean notifyReporter) {
		this.notifyReporter = notifyReporter;
		return this;
	}

	public boolean isRoleBasedMapping() {
		return roleBasedMapping;
	}

	public void setRoleBasedMapping(final boolean roleBasedMapping) {
		this.roleBasedMapping = roleBasedMapping;
	}

	public NamespaceConfig withRoleBasedMapping(final boolean roleBasedMapping) {
		this.roleBasedMapping = roleBasedMapping;
		return this;
	}

	public boolean isResourceAccessControl() {
		return resourceAccessControl;
	}

	public void setResourceAccessControl(final boolean resourceAccessControl) {
		this.resourceAccessControl = resourceAccessControl;
	}

	public boolean isSingleDecisionPerErrand() {
		return singleDecisionPerErrand;
	}

	public void setSingleDecisionPerErrand(final boolean singleDecisionPerErrand) {
		this.singleDecisionPerErrand = singleDecisionPerErrand;
	}

	public NamespaceConfig withSingleDecisionPerErrand(final boolean singleDecisionPerErrand) {
		this.singleDecisionPerErrand = singleDecisionPerErrand;
		return this;
	}

	public NamespaceConfig withResourceAccessControl(final boolean resourceAccessControl) {
		this.resourceAccessControl = resourceAccessControl;
		return this;
	}

	public String getProcessConsumer() {
		return processConsumer;
	}

	public void setProcessConsumer(final String processConsumer) {
		this.processConsumer = processConsumer;
	}

	public NamespaceConfig withProcessConsumer(final String processConsumer) {
		this.processConsumer = processConsumer;
		return this;
	}

	public List<EventSubType> getProcessTriggers() {
		return processTriggers;
	}

	public void setProcessTriggers(final List<EventSubType> processTriggers) {
		this.processTriggers = processTriggers;
	}

	public NamespaceConfig withProcessTriggers(final List<EventSubType> processTriggers) {
		this.processTriggers = processTriggers;
		return this;
	}

	public boolean isExcludeEventDescriptionsInEmail() {
		return excludeEventDescriptionsInEmail;
	}

	public void setExcludeEventDescriptionsInEmail(final boolean excludeEventDescriptionsInEmail) {
		this.excludeEventDescriptionsInEmail = excludeEventDescriptionsInEmail;
	}

	public NamespaceConfig withExcludeEventDescriptionsInEmail(final boolean excludeEventDescriptionsInEmail) {
		this.excludeEventDescriptionsInEmail = excludeEventDescriptionsInEmail;
		return this;
	}

	public boolean isSmsNotificationsEnabled() {
		return smsNotificationsEnabled;
	}

	public void setSmsNotificationsEnabled(final boolean smsNotificationsEnabled) {
		this.smsNotificationsEnabled = smsNotificationsEnabled;
	}

	public NamespaceConfig withSmsNotificationsEnabled(final boolean smsNotificationsEnabled) {
		this.smsNotificationsEnabled = smsNotificationsEnabled;
		return this;
	}

	public String getBaseUrl() {
		return baseUrl;
	}

	public void setBaseUrl(final String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public NamespaceConfig withBaseUrl(final String baseUrl) {
		this.baseUrl = baseUrl;
		return this;
	}

	public boolean isTeliaAceWorkItemEnabled() {
		return teliaAceWorkItemEnabled;
	}

	public void setTeliaAceWorkItemEnabled(final boolean teliaAceWorkItemEnabled) {
		this.teliaAceWorkItemEnabled = teliaAceWorkItemEnabled;
	}

	public NamespaceConfig withTeliaAceWorkItemEnabled(final boolean teliaAceWorkItemEnabled) {
		this.teliaAceWorkItemEnabled = teliaAceWorkItemEnabled;
		return this;
	}

	public String getTeliaAceWorkItemBaseUrl() {
		return teliaAceWorkItemBaseUrl;
	}

	public void setTeliaAceWorkItemBaseUrl(final String teliaAceWorkItemBaseUrl) {
		this.teliaAceWorkItemBaseUrl = teliaAceWorkItemBaseUrl;
	}

	public NamespaceConfig withTeliaAceWorkItemBaseUrl(final String teliaAceWorkItemBaseUrl) {
		this.teliaAceWorkItemBaseUrl = teliaAceWorkItemBaseUrl;
		return this;
	}

	public String getReporterProfileId() {
		return reporterProfileId;
	}

	public void setReporterProfileId(final String reporterProfileId) {
		this.reporterProfileId = reporterProfileId;
	}

	public NamespaceConfig withReporterProfileId(final String reporterProfileId) {
		this.reporterProfileId = reporterProfileId;
		return this;
	}

	public List<NotificationChannelType> getNewSubscriberChannels() {
		return newSubscriberChannels;
	}

	public void setNewSubscriberChannels(final List<NotificationChannelType> newSubscriberChannels) {
		this.newSubscriberChannels = newSubscriberChannels;
	}

	public NamespaceConfig withNewSubscriberChannels(final List<NotificationChannelType> newSubscriberChannels) {
		this.newSubscriberChannels = newSubscriberChannels;
		return this;
	}

	public LimitedReadAccess getLimitedReadAccess() {
		return limitedReadAccess;
	}

	public void setLimitedReadAccess(final LimitedReadAccess limitedReadAccess) {
		this.limitedReadAccess = limitedReadAccess;
	}

	public NamespaceConfig withLimitedReadAccess(final LimitedReadAccess limitedReadAccess) {
		this.limitedReadAccess = limitedReadAccess;
		return this;
	}

	public ReporterAccess getReporterAccess() {
		return reporterAccess;
	}

	public void setReporterAccess(final ReporterAccess reporterAccess) {
		this.reporterAccess = reporterAccess;
	}

	public NamespaceConfig withReporterAccess(final ReporterAccess reporterAccess) {
		this.reporterAccess = reporterAccess;
		return this;
	}

	public List<RoleFieldRestriction> getRoleFieldRestrictions() {
		return roleFieldRestrictions;
	}

	public void setRoleFieldRestrictions(final List<RoleFieldRestriction> roleFieldRestrictions) {
		this.roleFieldRestrictions = roleFieldRestrictions;
	}

	public NamespaceConfig withRoleFieldRestrictions(final List<RoleFieldRestriction> roleFieldRestrictions) {
		this.roleFieldRestrictions = roleFieldRestrictions;
		return this;
	}

	@Override
	public int hashCode() {
		return Objects.hash(accessControl, created, displayName,
			limitedReadAccess, modified, municipalityId, namespace, notificationTTLInDays, softDeletedRetentionInDays, errandRetentionInDays, notifyReporter, processConsumer, processTriggers, reporterAccess, resourceAccessControl, singleDecisionPerErrand,
			excludeEventDescriptionsInEmail,
			smsNotificationsEnabled, baseUrl,
			reporterProfileId, newSubscriberChannels, roleFieldRestrictions, roleBasedMapping,
			shortCode,
			teliaAceWorkItemEnabled, teliaAceWorkItemBaseUrl);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) { return true; }
		if (!(obj instanceof final NamespaceConfig other)) { return false; }
		return accessControl == other.accessControl && Objects.equals(created, other.created) && Objects.equals(displayName, other.displayName) && Objects.equals(modified, other.modified) && Objects.equals(municipalityId, other.municipalityId) && Objects
			.equals(namespace, other.namespace) && Objects.equals(notificationTTLInDays, other.notificationTTLInDays) && Objects.equals(softDeletedRetentionInDays, other.softDeletedRetentionInDays) && Objects.equals(errandRetentionInDays,
				other.errandRetentionInDays) && notifyReporter == other.notifyReporter && Objects
					.equals(processConsumer, other.processConsumer) && Objects.equals(processTriggers,
						other.processTriggers) && Objects.equals(limitedReadAccess, other.limitedReadAccess) && Objects.equals(reporterAccess,
							other.reporterAccess) && resourceAccessControl == other.resourceAccessControl && singleDecisionPerErrand == other.singleDecisionPerErrand && excludeEventDescriptionsInEmail == other.excludeEventDescriptionsInEmail
			&& smsNotificationsEnabled == other.smsNotificationsEnabled && Objects.equals(
				baseUrl, other.baseUrl) && Objects.equals(reporterProfileId, other.reporterProfileId) && Objects.equals(newSubscriberChannels, other.newSubscriberChannels) && Objects.equals(roleFieldRestrictions,
					other.roleFieldRestrictions) && roleBasedMapping == other.roleBasedMapping
			&& Objects.equals(shortCode, other.shortCode) && teliaAceWorkItemEnabled == other.teliaAceWorkItemEnabled && Objects.equals(teliaAceWorkItemBaseUrl, other.teliaAceWorkItemBaseUrl);
	}

	@Override
	public String toString() {
		final var builder = new StringBuilder();
		builder.append("NamespaceConfig [namespace=").append(namespace).append(", municipalityId=").append(municipalityId).append(", displayName=").append(displayName).append(", shortCode=").append(shortCode).append(", notificationTTLInDays=").append(
			notificationTTLInDays).append(", softDeletedRetentionInDays=").append(softDeletedRetentionInDays).append(", errandRetentionInDays=").append(errandRetentionInDays).append(", created=").append(created).append(", modified=").append(modified)
			.append(", accessControl=").append(accessControl).append(
				", notifyReporter=").append(notifyReporter).append(", roleBasedMapping=").append(
					roleBasedMapping).append(", resourceAccessControl=").append(resourceAccessControl).append(", singleDecisionPerErrand=").append(singleDecisionPerErrand).append(", excludeEventDescriptionsInEmail=").append(excludeEventDescriptionsInEmail)
			.append(", smsNotificationsEnabled=").append(smsNotificationsEnabled).append(", baseUrl=").append(baseUrl).append(", reporterProfileId=").append(reporterProfileId).append(", newSubscriberChannels=").append(newSubscriberChannels).append(
				", processConsumer=").append(processConsumer).append(
					", processTriggers=")
			.append(
				processTriggers).append(", limitedReadAccess=").append(limitedReadAccess).append(", reporterAccess=").append(reporterAccess).append(", roleFieldRestrictions=").append(
					roleFieldRestrictions)
			.append(", teliaAceWorkItemEnabled=").append(teliaAceWorkItemEnabled).append(", teliaAceWorkItemBaseUrl=").append(teliaAceWorkItemBaseUrl)
			.append("]");
		return builder.toString();
	}
}
