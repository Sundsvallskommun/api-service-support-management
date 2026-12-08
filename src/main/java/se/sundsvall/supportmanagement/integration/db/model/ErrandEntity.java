package se.sundsvall.supportmanagement.integration.db.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.TimeZoneStorage;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.search.engine.backend.types.Aggregable;
import org.hibernate.search.engine.backend.types.Sortable;
import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.bridge.mapping.annotation.PropertyBinderRef;
import org.hibernate.search.mapper.pojo.bridge.mapping.annotation.TypeBinderRef;
import org.hibernate.search.mapper.pojo.bridge.mapping.annotation.ValueBinderRef;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.NonStandardField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.PropertyBinding;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.TypeBinding;
import se.sundsvall.supportmanagement.integration.db.model.communication.CommunicationEntity;
import se.sundsvall.supportmanagement.integration.db.model.listener.ErrandListener;
import se.sundsvall.supportmanagement.integration.db.search.AccessLabelCountBinder;
import se.sundsvall.supportmanagement.integration.db.search.IndexedAtBinder;
import se.sundsvall.supportmanagement.integration.db.search.JsonParametersBinder;
import se.sundsvall.supportmanagement.integration.db.search.NoOpenFieldBinder;
import se.sundsvall.supportmanagement.integration.db.search.OffsetDateTimeBinder;
import se.sundsvall.supportmanagement.model.ErrandIndex;
import se.sundsvall.supportmanagement.model.enums.ErrandLifecycle;

import static jakarta.persistence.CascadeType.ALL;
import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.EAGER;
import static jakarta.persistence.FetchType.LAZY;
import static org.hibernate.Length.LONG32;
import static org.hibernate.annotations.TimeZoneStorageType.NORMALIZE;
import static org.hibernate.type.SqlTypes.VARCHAR;
import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.LOWERCASE;
import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.TEXT;

@Entity
@Table(name = "errand",
	indexes = {
		@Index(name = "idx_errand_id", columnList = "id"),
		@Index(name = "idx_errand_namespace", columnList = "namespace"),
		@Index(name = "idx_errand_municipality_id", columnList = "municipality_id"),
		@Index(name = "idx_errand_municipality_id_namespace_status", columnList = "municipality_id,namespace,status"),
		@Index(name = "idx_errand_municipality_id_namespace_category", columnList = "municipality_id,namespace,category"),
		@Index(name = "idx_errand_municipality_id_namespace_type", columnList = "municipality_id,namespace,type"),
		@Index(name = "idx_errand_municipality_id_namespace_assigned_user_id", columnList = "municipality_id,namespace,assigned_user_id"),
		@Index(name = "idx_errand_municipality_id_namespace_reporter_user_id", columnList = "municipality_id,namespace,reporter_user_id"),
		@Index(name = "idx_errand_errand_number", columnList = "errand_number"),
		@Index(name = "idx_errand_municipality_id_namespace_status_created", columnList = "municipality_id,namespace,status,created"),
		@Index(name = "idx_errand_suspended_to", columnList = "suspended_to"),
		@Index(name = "idx_errand_channel", columnList = "channel"),
		@Index(name = "idx_errand_municipality_id_namespace_status_touched", columnList = "municipality_id,namespace,status,touched"),
		@Index(name = "idx_errand_municipality_id_namespace_status_modified", columnList = "municipality_id,namespace,status,modified"),
		@Index(name = "idx_errand_municipality_id_namespace_created", columnList = "municipality_id,namespace,created"),
		@Index(name = "idx_errand_municipality_id_namespace_touched", columnList = "municipality_id,namespace,touched"),
		// Carries the retention purge, which walks a namespace in id order a batch at a time and would otherwise have to
		// work through the whole namespace to find where the previous batch ended.
		@Index(name = "idx_errand_municipality_id_namespace_id", columnList = "municipality_id,namespace,id"),
		// Carries the removal of soft deleted errands, which asks a namespace for the errands soft deleted before a point
		// in time and would otherwise have to work through the whole namespace to find the few that are.
		@Index(name = "idx_errand_municipality_id_namespace_deleted", columnList = "municipality_id,namespace,deleted")
	},
	uniqueConstraints = {
		@UniqueConstraint(name = "uq_errand_number", columnNames = {
			"errand_number"
		})
	})
@EntityListeners(ErrandListener.class)
/*
 * Indexed into OpenSearch by Hibernate Search, which keeps the document in step with the entity and everything
 * reachable from it below. Field names are what the search endpoint exposes, so they follow the API model rather than
 * the columns. Keyword fields are lowercased so that a search is case-insensitive whether it targets text or codes.
 */
@Indexed(index = ErrandIndex.NAME)
@TypeBinding(binder = @TypeBinderRef(type = AccessLabelCountBinder.class))
@TypeBinding(binder = @TypeBinderRef(type = NoOpenFieldBinder.class))
@TypeBinding(binder = @TypeBinderRef(type = IndexedAtBinder.class))
public class ErrandEntity {

	@Id
	@UuidGenerator
	@Column(name = "id")
	private String id;

	@ElementCollection
	@CollectionTable(name = "external_tag",
		indexes = {
			@Index(name = "idx_external_tag_errand_id", columnList = "errand_id"),
			@Index(name = "idx_external_tag_key", columnList = "\"key\""),
			@Index(name = "idx_external_tag_value", columnList = "\"value\"")
		},
		joinColumns = @JoinColumn(name = "errand_id", referencedColumnName = "id", foreignKey = @ForeignKey(name = "fk_errand_external_tag_errand_id")),
		uniqueConstraints = @UniqueConstraint(name = "uq_external_tag_errand_id_key", columnNames = {
			"errand_id", "\"key\""
		}))
	@IndexedEmbedded(name = ErrandIndex.EXTERNAL_TAGS)
	private List<DbExternalTag> externalTags;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	@OrderBy("externalId")
	@IndexedEmbedded(name = ErrandIndex.STAKEHOLDERS)
	private List<StakeholderEntity> stakeholders;

	// Shallow: the errand is reindexed when it is given another contact reason, not when a reason is renamed, since
	// nothing leads from a contact reason back to the errands using it
	@ManyToOne
	@JoinColumn(name = "contact_reason_id", foreignKey = @ForeignKey(name = "fk_errand_contact_reason_id"))
	@IndexedEmbedded(name = ErrandIndex.CONTACT_REASON, includePaths = "reason")
	@IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
	private ContactReasonEntity contactReasonEntity;

	@Column(name = "contact_reason_description", length = 4096)
	@FullTextField(name = ErrandIndex.CONTACT_REASON_DESCRIPTION, analyzer = TEXT)
	private String contactReasonDescription;

	@Column(name = "business_related")
	@GenericField(name = ErrandIndex.BUSINESS_RELATED)
	private Boolean businessRelated;

	@Column(name = "municipality_id", nullable = false, length = 8)
	@KeywordField(name = ErrandIndex.MUNICIPALITY_ID)
	private String municipalityId;

	@Column(name = "namespace", nullable = false, length = 32)
	// Lowercased because the database compares it under a case insensitive collation: an index matching it case
	// sensitively answered nothing for a namespace the listing of the same errands found by another casing
	@KeywordField(name = ErrandIndex.NAMESPACE, normalizer = LOWERCASE)
	private String namespace;

	@Column(name = "title")
	@FullTextField(name = ErrandIndex.TITLE, analyzer = TEXT)
	@KeywordField(name = ErrandIndex.TITLE_SORT, normalizer = LOWERCASE, sortable = Sortable.YES)
	private String title;

	@Column(name = "category")
	@KeywordField(name = ErrandIndex.CATEGORY, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String category;

	@Column(name = "type", length = 128)
	@KeywordField(name = ErrandIndex.TYPE, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String type;

	@Column(name = "status", length = 64)
	@KeywordField(name = ErrandIndex.STATUS, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String status;

	@Enumerated(STRING)
	@JdbcTypeCode(VARCHAR)
	@Column(name = "lifecycle", length = 16, nullable = false, columnDefinition = "varchar(16) default 'ACTIVE'")
	@KeywordField(name = ErrandIndex.LIFECYCLE, normalizer = LOWERCASE)
	private ErrandLifecycle lifecycle;

	@Column(name = "resolution")
	@KeywordField(name = ErrandIndex.RESOLUTION, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String resolution;

	@Column(name = "description", length = LONG32)
	@FullTextField(name = ErrandIndex.DESCRIPTION, analyzer = TEXT)
	private String description;

	@Column(name = "channel")
	@KeywordField(name = ErrandIndex.CHANNEL, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String channel;

	@Column(name = "priority")
	@KeywordField(name = ErrandIndex.PRIORITY, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String priority;

	@Column(name = "reporter_user_id")
	@KeywordField(name = ErrandIndex.REPORTER_USER_ID, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String reporterUserId;

	@Column(name = "assigned_user_id")
	@KeywordField(name = ErrandIndex.ASSIGNED_USER_ID, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String assignedUserId;

	@Column(name = "assigned_group_id")
	@KeywordField(name = ErrandIndex.ASSIGNED_GROUP_ID, normalizer = LOWERCASE, sortable = Sortable.YES, aggregable = Aggregable.YES)
	private String assignedGroupId;

	@Column(name = "escalation_email")
	@KeywordField(name = ErrandIndex.ESCALATION_EMAIL, normalizer = LOWERCASE)
	private String escalationEmail;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	@OrderBy("key")
	@IndexedEmbedded(name = ErrandIndex.PARAMETERS)
	private List<ParameterEntity> parameters;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	@OrderBy("key")
	@PropertyBinding(binder = @PropertyBinderRef(type = JsonParametersBinder.class))
	private List<JsonParameterEntity> jsonParameters;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	@OrderBy("fileName")
	@IndexedEmbedded(name = ErrandIndex.ATTACHMENTS, includePaths = {
		"fileName", "mimeType"
	})
	private List<AttachmentEntity> attachments;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	private List<NotificationEntity> notifications;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	private List<ErrandActionEntity> actions;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true)
	@IndexedEmbedded(name = ErrandIndex.PHASES)
	private List<ErrandPhaseEntity> phases;

	@Column(name = "suspended_to")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.SUSPENDED_TO, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime suspendedTo;

	@Column(name = "suspended_from")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.SUSPENDED_FROM, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime suspendedFrom;

	// The suspendedTo the end of a suspension was last announced for. Written only by
	// ErrandsRepository#markSuspensionEndNotified, which is why it is not updatable: saving an errand read before that
	// would
	// otherwise put the old value back, and the end would be announced again.
	@Column(name = "suspension_end_notified_for", updatable = false)
	@TimeZoneStorage(NORMALIZE)
	private OffsetDateTime suspensionEndNotifiedFor;

	@ElementCollection
	@CollectionTable(name = "errand_labels",
		indexes = {
			@Index(name = "idx_errand_id_metadata_label_id", columnList = "errand_id, metadata_label_id"),
			@Index(name = "idx_metadata_label_id_errand_id", columnList = "metadata_label_id, errand_id"),
			@Index(name = "idx_errand_id", columnList = "errand_id"),
			@Index(name = "idx_metadata_label_id", columnList = "metadata_label_id")
		},
		joinColumns = @JoinColumn(name = "errand_id", referencedColumnName = "id", foreignKey = @ForeignKey(name = "fk_errand_labels_errand_id")))
	@IndexedEmbedded(name = ErrandIndex.LABELS, includePaths = "metadataLabelId")
	private List<ErrandLabelEmbeddable> labels;

	@ElementCollection
	@CollectionTable(name = "errand_access_labels",
		indexes = {
			@Index(name = "idx_errand_access_labels_errand_id_metadata_label_id", columnList = "errand_id, metadata_label_id"),
			@Index(name = "idx_errand_access_labels_metadata_label_id_errand_id", columnList = "metadata_label_id, errand_id"),
			@Index(name = "idx_errand_access_labels_errand_id", columnList = "errand_id"),
			@Index(name = "idx_errand_access_labels_metadata_label_id", columnList = "metadata_label_id")
		},
		joinColumns = @JoinColumn(name = "errand_id", referencedColumnName = "id", foreignKey = @ForeignKey(name = "fk_errand_access_labels_errand_id")))
	@IndexedEmbedded(name = ErrandIndex.ACCESS_LABELS, includePaths = "metadataLabelId")
	private List<AccessLabelEmbeddable> accessLabels;

	@Column(name = "created")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.CREATED, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime created;

	@Column(name = "modified")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.MODIFIED, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime modified;

	@Column(name = "touched")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.TOUCHED, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime touched;

	// Set while the errand is soft deleted, which keeps it out of every read of the API until it is restored
	@Column(name = "deleted")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(name = ErrandIndex.DELETED, valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime deleted;

	@Column(name = "deleted_by")
	@KeywordField(name = ErrandIndex.DELETED_BY, normalizer = LOWERCASE)
	private String deletedBy;

	@Column(name = "errand_number", nullable = false)
	@KeywordField(name = ErrandIndex.ERRAND_NUMBER, normalizer = LOWERCASE, sortable = Sortable.YES)
	private String errandNumber;

	@Version
	@Column(name = "version", nullable = false, columnDefinition = "bigint default 0")
	private Long version;

	@Transient
	private String tempPreviousStatus;

	// Not indexed: no field of the API model carries it, so nothing may read it, and a field nobody may read is one
	// nobody may search either
	@Column(name = "previous_status")
	private String previousStatus;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true, fetch = EAGER)
	private List<TimeMeasurementEntity> timeMeasures;

	@OneToMany(mappedBy = "errandEntity", cascade = ALL, orphanRemoval = true, fetch = EAGER)
	@IndexedEmbedded(name = ErrandIndex.MEASURES)
	private List<MeasureEntity> measures;

	/**
	 * The associations below, which exist for the search index only. Decisions, statements, investigations and notes are
	 * read and written through their own resources, and communications are tied to the errand by its number rather than a
	 * key, so none of them is otherwise a collection on the errand. Nothing cascades through them, they are kept out of
	 * equals, hashCode and toString so that comparing or logging an errand never loads them, and the errand listing
	 * refuses to filter on them, since they were never reachable there and are guarded on their own resources.
	 */
	public static final Set<String> INDEX_ONLY_ASSOCIATIONS = Set.of("decisions", "statements", "investigations", "notes", "communications");

	@OneToMany(mappedBy = "errandEntity", fetch = LAZY)
	@IndexedEmbedded(name = ErrandIndex.DECISIONS)
	private List<DecisionEntity> decisions;

	@OneToMany(mappedBy = "errandEntity", fetch = LAZY)
	@IndexedEmbedded(name = ErrandIndex.STATEMENTS)
	private List<StatementEntity> statements;

	@OneToMany(mappedBy = "errandEntity", fetch = LAZY)
	@IndexedEmbedded(name = ErrandIndex.INVESTIGATIONS)
	private List<InvestigationEntity> investigations;

	@OneToMany(mappedBy = "errandEntity", fetch = LAZY)
	@IndexedEmbedded(name = ErrandIndex.NOTES)
	private List<NoteEntity> notes;

	@OneToMany(mappedBy = "errand", fetch = LAZY)
	@IndexedEmbedded(name = ErrandIndex.COMMUNICATIONS, includePaths = {
		"subject", "messageBody", "sender", "direction", "type", "sent"
	})
	private List<CommunicationEntity> communications;

	public static ErrandEntity create() {
		return new ErrandEntity();
	}

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public ErrandEntity withId(final String id) {
		this.id = id;
		return this;
	}

	public List<ParameterEntity> getParameters() {
		return parameters;
	}

	public void setParameters(final List<ParameterEntity> parameters) {
		this.parameters = parameters;
	}

	public ErrandEntity withParameters(final List<ParameterEntity> parameters) {
		this.parameters = parameters;
		return this;
	}

	public List<JsonParameterEntity> getJsonParameters() {
		return jsonParameters;
	}

	public void setJsonParameters(final List<JsonParameterEntity> jsonParameters) {
		this.jsonParameters = jsonParameters;
	}

	public ErrandEntity withJsonParameters(final List<JsonParameterEntity> jsonParameters) {
		this.jsonParameters = jsonParameters;
		return this;
	}

	public List<DbExternalTag> getExternalTags() {
		return externalTags;
	}

	public void setExternalTags(final List<DbExternalTag> externalTags) {
		this.externalTags = externalTags;
	}

	public ErrandEntity withExternalTags(final List<DbExternalTag> externalTags) {
		this.externalTags = externalTags;
		return this;
	}

	public List<StakeholderEntity> getStakeholders() {
		return stakeholders;
	}

	public void setStakeholders(final List<StakeholderEntity> stakeholders) {
		this.stakeholders = stakeholders;
	}

	public ErrandEntity withStakeholders(final List<StakeholderEntity> stakeholders) {
		this.stakeholders = stakeholders;
		return this;
	}

	public String getMunicipalityId() {
		return municipalityId;
	}

	public void setMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
	}

	public ErrandEntity withMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
		return this;
	}

	public String getNamespace() {
		return namespace;
	}

	public void setNamespace(final String namespace) {
		this.namespace = namespace;
	}

	public ErrandEntity withNamespace(final String namespace) {
		this.namespace = namespace;
		return this;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public ErrandEntity withTitle(final String title) {
		this.title = title;
		return this;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(final String category) {
		this.category = category;
	}

	public ErrandEntity withCategory(final String category) {
		this.category = category;
		return this;
	}

	public String getType() {
		return type;
	}

	public void setType(final String type) {
		this.type = type;
	}

	public ErrandEntity withType(final String type) {
		this.type = type;
		return this;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(final String status) {
		this.status = status;
	}

	public ErrandEntity withStatus(final String status) {
		this.status = status;
		return this;
	}

	public ErrandLifecycle getLifecycle() {
		return lifecycle;
	}

	public void setLifecycle(final ErrandLifecycle lifecycle) {
		this.lifecycle = lifecycle;
	}

	public ErrandEntity withLifecycle(final ErrandLifecycle lifecycle) {
		this.lifecycle = lifecycle;
		return this;
	}

	/**
	 * Whether the errand is a draft, which SupportManagement keeps its processes, actions, communication, notifications and
	 * default search away from.
	 *
	 * @return true when the life cycle of the errand is DRAFT.
	 */
	public boolean isDraft() {
		return ErrandLifecycle.DRAFT == lifecycle;
	}

	public String getResolution() {
		return resolution;
	}

	public void setResolution(final String resolution) {
		this.resolution = resolution;
	}

	public ErrandEntity withResolution(final String resolution) {
		this.resolution = resolution;
		return this;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(final String description) {
		this.description = description;
	}

	public ErrandEntity withDescription(final String description) {
		this.description = description;
		return this;
	}

	public String getChannel() {
		return channel;
	}

	public void setChannel(final String channel) {
		this.channel = channel;
	}

	public ErrandEntity withChannel(final String channel) {
		this.channel = channel;
		return this;
	}

	public String getPriority() {
		return priority;
	}

	public void setPriority(final String priority) {
		this.priority = priority;
	}

	public ErrandEntity withPriority(final String priority) {
		this.priority = priority;
		return this;
	}

	public String getReporterUserId() {
		return reporterUserId;
	}

	public void setReporterUserId(final String reporterUserId) {
		this.reporterUserId = reporterUserId;
	}

	public ErrandEntity withReporterUserId(final String reporterUserId) {
		this.reporterUserId = reporterUserId;
		return this;
	}

	public String getAssignedUserId() {
		return assignedUserId;
	}

	public void setAssignedUserId(final String assignedUserId) {
		this.assignedUserId = assignedUserId;
	}

	public ErrandEntity withAssignedUserId(final String assignedUserId) {
		this.assignedUserId = assignedUserId;
		return this;
	}

	public String getAssignedGroupId() {
		return assignedGroupId;
	}

	public void setAssignedGroupId(final String assignedGroupId) {
		this.assignedGroupId = assignedGroupId;
	}

	public ErrandEntity withAssignedGroupId(final String assignedGroupId) {
		this.assignedGroupId = assignedGroupId;
		return this;
	}

	public String getEscalationEmail() {
		return escalationEmail;
	}

	public void setEscalationEmail(final String escalationEmail) {
		this.escalationEmail = escalationEmail;
	}

	public ErrandEntity withEscalationEmail(final String escalationEmail) {
		this.escalationEmail = escalationEmail;
		return this;
	}

	public List<AttachmentEntity> getAttachments() {
		return attachments;
	}

	public void setAttachments(final List<AttachmentEntity> attachments) {
		this.attachments = attachments;
	}

	public ErrandEntity withAttachments(final List<AttachmentEntity> attachments) {
		this.attachments = attachments;
		return this;
	}

	public List<NotificationEntity> getNotifications() {
		return notifications;
	}

	public void setNotifications(final List<NotificationEntity> notifications) {
		this.notifications = notifications;
	}

	public ErrandEntity withNotifications(final List<NotificationEntity> notifications) {
		this.notifications = notifications;
		return this;
	}

	public List<ErrandActionEntity> getActions() {
		return actions;
	}

	public void setActions(final List<ErrandActionEntity> actions) {
		this.actions = actions;
	}

	public ErrandEntity withActions(final List<ErrandActionEntity> actions) {
		this.actions = actions;
		return this;
	}

	public List<ErrandPhaseEntity> getPhases() {
		return phases;
	}

	public void setPhases(final List<ErrandPhaseEntity> phases) {
		this.phases = phases;
	}

	public ErrandEntity withPhases(final List<ErrandPhaseEntity> phases) {
		this.phases = phases;
		return this;
	}

	public List<ErrandLabelEmbeddable> getLabels() {
		return labels;
	}

	public void setLabels(final List<ErrandLabelEmbeddable> labels) {
		this.labels = labels;
	}

	public ErrandEntity withLabels(final List<ErrandLabelEmbeddable> labels) {
		this.labels = labels;
		return this;
	}

	public List<AccessLabelEmbeddable> getAccessLabels() {
		return accessLabels;
	}

	public void setAccessLabels(final List<AccessLabelEmbeddable> accessLabels) {
		this.accessLabels = accessLabels;
	}

	public ErrandEntity withAccessLabels(final List<AccessLabelEmbeddable> accessLabels) {
		this.accessLabels = accessLabels;
		return this;
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public ErrandEntity withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public OffsetDateTime getModified() {
		return modified;
	}

	public void setModified(final OffsetDateTime modified) {
		this.modified = modified;
	}

	public ErrandEntity withModified(final OffsetDateTime modified) {
		this.modified = modified;
		return this;
	}

	public OffsetDateTime getTouched() {
		// If session is not commited touched may be null. In that case fall back on comparing modified and created.
		if (touched != null) {
			return touched;
		}
		if ((modified != null) && (created != null) && modified.isAfter(created)) {
			return modified;
		}
		return created;
	}

	public void setTouched(final OffsetDateTime touched) {
		this.touched = touched;
	}

	public ErrandEntity withTouched(final OffsetDateTime touched) {
		this.touched = touched;
		return this;
	}

	public OffsetDateTime getDeleted() {
		return deleted;
	}

	public void setDeleted(final OffsetDateTime deleted) {
		this.deleted = deleted;
	}

	public ErrandEntity withDeleted(final OffsetDateTime deleted) {
		this.deleted = deleted;
		return this;
	}

	public String getDeletedBy() {
		return deletedBy;
	}

	public void setDeletedBy(final String deletedBy) {
		this.deletedBy = deletedBy;
	}

	public ErrandEntity withDeletedBy(final String deletedBy) {
		this.deletedBy = deletedBy;
		return this;
	}

	public String getErrandNumber() {
		return errandNumber;
	}

	public void setErrandNumber(final String errandNumber) {
		this.errandNumber = errandNumber;
	}

	public ErrandEntity withErrandNumber(final String errandNumber) {
		this.errandNumber = errandNumber;
		return this;
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(final Long version) {
		this.version = version;
	}

	public ErrandEntity withVersion(final Long version) {
		this.version = version;
		return this;
	}

	public ContactReasonEntity getContactReason() {
		return contactReasonEntity;
	}

	public void setContactReason(final ContactReasonEntity contactReasonEntity) {
		this.contactReasonEntity = contactReasonEntity;
	}

	public ErrandEntity withContactReason(final ContactReasonEntity contactReasonEntity) {
		this.contactReasonEntity = contactReasonEntity;
		return this;
	}

	public String getContactReasonDescription() {
		return contactReasonDescription;
	}

	public void setContactReasonDescription(final String contactReasonDescription) {
		this.contactReasonDescription = contactReasonDescription;
	}

	public ErrandEntity withContactReasonDescription(final String contactReasonDescription) {
		this.contactReasonDescription = contactReasonDescription;
		return this;
	}

	public Boolean getBusinessRelated() {
		return businessRelated;
	}

	public void setBusinessRelated(final Boolean businessRelated) {
		this.businessRelated = businessRelated;
	}

	public ErrandEntity withBusinessRelated(final Boolean businessRelated) {
		this.businessRelated = businessRelated;
		return this;
	}

	public OffsetDateTime getSuspendedTo() {
		return suspendedTo;
	}

	public void setSuspendedTo(final OffsetDateTime suspendedTo) {
		this.suspendedTo = suspendedTo;
	}

	public ErrandEntity withSuspendedTo(final OffsetDateTime suspendedTo) {
		this.suspendedTo = suspendedTo;
		return this;
	}

	public OffsetDateTime getSuspendedFrom() {
		return suspendedFrom;
	}

	public void setSuspendedFrom(final OffsetDateTime suspendedFrom) {
		this.suspendedFrom = suspendedFrom;
	}

	public ErrandEntity withSuspendedFrom(final OffsetDateTime suspendedFrom) {
		this.suspendedFrom = suspendedFrom;
		return this;
	}

	public OffsetDateTime getSuspensionEndNotifiedFor() {
		return suspensionEndNotifiedFor;
	}

	public void setSuspensionEndNotifiedFor(final OffsetDateTime suspensionEndNotifiedFor) {
		this.suspensionEndNotifiedFor = suspensionEndNotifiedFor;
	}

	public ErrandEntity withSuspensionEndNotifiedFor(final OffsetDateTime suspensionEndNotifiedFor) {
		this.suspensionEndNotifiedFor = suspensionEndNotifiedFor;
		return this;
	}

	public String getTempPreviousStatus() {
		return tempPreviousStatus;
	}

	public void setTempPreviousStatus(final String tempPreviousStatus) {
		this.tempPreviousStatus = tempPreviousStatus;
	}

	public ErrandEntity withTempPreviousStatus(final String previousStatus) {
		this.tempPreviousStatus = previousStatus;
		return this;
	}

	public List<TimeMeasurementEntity> getTimeMeasures() {
		return timeMeasures;
	}

	public void setTimeMeasures(final List<TimeMeasurementEntity> timeMeasures) {
		this.timeMeasures = timeMeasures;
	}

	public ErrandEntity withTimeMeasures(final List<TimeMeasurementEntity> timeMeasures) {
		this.timeMeasures = timeMeasures;
		return this;
	}

	public List<MeasureEntity> getMeasures() {
		return measures;
	}

	public void setMeasures(final List<MeasureEntity> measures) {
		this.measures = measures;
	}

	public ErrandEntity withMeasures(final List<MeasureEntity> measures) {
		this.measures = measures;
		return this;
	}

	public List<DecisionEntity> getDecisions() {
		return decisions;
	}

	public void setDecisions(final List<DecisionEntity> decisions) {
		this.decisions = decisions;
	}

	public List<StatementEntity> getStatements() {
		return statements;
	}

	public void setStatements(final List<StatementEntity> statements) {
		this.statements = statements;
	}

	public List<InvestigationEntity> getInvestigations() {
		return investigations;
	}

	public void setInvestigations(final List<InvestigationEntity> investigations) {
		this.investigations = investigations;
	}

	public List<NoteEntity> getNotes() {
		return notes;
	}

	public void setNotes(final List<NoteEntity> notes) {
		this.notes = notes;
	}

	public List<CommunicationEntity> getCommunications() {
		return communications;
	}

	public void setCommunications(final List<CommunicationEntity> communications) {
		this.communications = communications;
	}

	public String getPreviousStatus() {
		return previousStatus;
	}

	public void setPreviousStatus(final String previousPersistedStatus) {
		this.previousStatus = previousPersistedStatus;
	}

	public ErrandEntity withPreviousStatus(final String previousPersistedStatus) {
		this.previousStatus = previousPersistedStatus;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if ((o == null) || (getClass() != o.getClass())) {
			return false;
		}
		final ErrandEntity that = (ErrandEntity) o;
		return Objects.equals(id, that.id) && Objects.equals(externalTags, that.externalTags) && Objects.equals(stakeholders, that.stakeholders) && Objects.equals(contactReasonEntity, that.contactReasonEntity) && Objects.equals(contactReasonDescription,
			that.contactReasonDescription) && Objects.equals(businessRelated, that.businessRelated) && Objects.equals(municipalityId, that.municipalityId) && Objects.equals(namespace, that.namespace) && Objects.equals(title, that.title) && Objects.equals(
				category, that.category) && Objects.equals(type, that.type) && Objects.equals(status, that.status) && Objects.equals(lifecycle, that.lifecycle) && Objects.equals(resolution, that.resolution) && Objects.equals(description, that.description)
			&& Objects.equals(channel, that.channel)
			&& Objects.equals(priority, that.priority) && Objects.equals(reporterUserId, that.reporterUserId) && Objects.equals(assignedUserId, that.assignedUserId) && Objects.equals(assignedGroupId, that.assignedGroupId) && Objects.equals(escalationEmail,
				that.escalationEmail) && Objects.equals(parameters, that.parameters) && Objects.equals(jsonParameters, that.jsonParameters) && Objects.equals(attachments, that.attachments) && Objects.equals(notifications, that.notifications) && Objects
					.equals(actions, that.actions) && Objects.equals(phases, that.phases) && Objects.equals(suspendedTo, that.suspendedTo) && Objects.equals(
						suspendedFrom, that.suspendedFrom) && Objects.equals(suspensionEndNotifiedFor, that.suspensionEndNotifiedFor) && Objects.equals(labels, that.labels) && Objects.equals(accessLabels, that.accessLabels) && Objects.equals(created,
							that.created) && Objects.equals(modified, that.modified) && Objects.equals(
								touched, that.touched) && Objects.equals(deleted, that.deleted) && Objects.equals(deletedBy, that.deletedBy) && Objects.equals(errandNumber,
									that.errandNumber) && Objects.equals(tempPreviousStatus, that.tempPreviousStatus) && Objects.equals(previousStatus, that.previousStatus) && Objects.equals(
										timeMeasures,
										that.timeMeasures) && Objects.equals(measures, that.measures);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, externalTags, stakeholders, contactReasonEntity, contactReasonDescription, businessRelated, municipalityId, namespace, title, category, type, status, lifecycle, resolution, description, channel, priority, reporterUserId,
			assignedUserId, assignedGroupId, escalationEmail, parameters, jsonParameters, attachments, notifications, actions, phases, suspendedTo, suspendedFrom, suspensionEndNotifiedFor, labels, accessLabels, created, modified, touched, deleted,
			deletedBy, errandNumber,
			tempPreviousStatus,
			previousStatus,
			timeMeasures, measures);
	}

	@Override
	public String
		toString() {
		return "ErrandEntity{" +
			"id='" + id + '\'' +
			", externalTags=" + externalTags +
			", stakeholders=" + stakeholders +
			", contactReasonEntity=" + contactReasonEntity +
			", contactReasonDescription='" + contactReasonDescription + '\'' +
			", businessRelated=" + businessRelated +
			", municipalityId='" + municipalityId + '\'' +
			", namespace='" + namespace + '\'' +
			", title='" + title + '\'' +
			", category='" + category + '\'' +
			", type='" + type + '\'' +
			", status='" + status + '\'' +
			", lifecycle=" + lifecycle +
			", resolution='" + resolution + '\'' +
			", description='" + description + '\'' +
			", channel='" + channel + '\'' +
			", priority='" + priority + '\'' +
			", reporterUserId='" + reporterUserId + '\'' +
			", assignedUserId='" + assignedUserId + '\'' +
			", assignedGroupId='" + assignedGroupId + '\'' +
			", escalationEmail='" + escalationEmail + '\'' +
			", parameters=" + parameters +
			", jsonParameters=" + jsonParameters +
			", attachments=" + attachments +
			", notifications=" + notifications +
			", actions=" + actions +
			", phases=" + phases +
			", suspendedTo=" + suspendedTo +
			", suspendedFrom=" + suspendedFrom +
			", suspensionEndNotifiedFor=" + suspensionEndNotifiedFor +
			", labels=" + labels +
			", accessLabels=" + accessLabels +
			", created=" + created +
			", modified=" + modified +
			", touched=" + touched +
			", deleted=" + deleted +
			", deletedBy='" + deletedBy + '\'' +
			", errandNumber='" + errandNumber + '\'' +
			", version=" + version +
			", tempPreviousStatus='" + tempPreviousStatus + '\'' +
			", previousStatus='" + previousStatus + '\'' +
			", timeMeasures=" + timeMeasures +
			", measures=" + measures +
			'}';
	}
}
