package se.sundsvall.supportmanagement.integration.db.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.TimeZoneStorage;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.search.mapper.pojo.bridge.mapping.annotation.ValueBinderRef;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.NonStandardField;
import se.sundsvall.supportmanagement.integration.db.search.OffsetDateTimeBinder;

import static jakarta.persistence.FetchType.LAZY;
import static java.time.OffsetDateTime.now;
import static java.time.ZoneId.systemDefault;
import static java.time.temporal.ChronoUnit.MILLIS;
import static org.hibernate.Length.LONG32;
import static org.hibernate.annotations.TimeZoneStorageType.NORMALIZE;
import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.LOWERCASE;
import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.TEXT;

/**
 * A note on an errand, written by a caseworker or a service.
 * <p>
 * The note is removed by the database together with its errand, and its participants and its links to attachments
 * together with the note.
 */
@Entity
@Table(name = "note",
	indexes = {
		@Index(name = "idx_note_errand_id", columnList = "errand_id"),
		@Index(name = "idx_note_municipality_id_namespace", columnList = "municipality_id,namespace")
	})
public class NoteEntity {

	@Id
	@UuidGenerator
	@Column(name = "id")
	private String id;

	@ManyToOne(fetch = LAZY)
	@JoinColumn(name = "errand_id", nullable = false, foreignKey = @ForeignKey(name = "fk_note_errand_id"))
	@OnDelete(action = OnDeleteAction.CASCADE)
	private ErrandEntity errandEntity;

	@Column(name = "municipality_id", nullable = false, length = 8)
	private String municipalityId;

	@Column(name = "namespace", nullable = false, length = 32)
	private String namespace;

	/** The role of the author. */
	@Column(name = "role", nullable = false)
	@KeywordField(normalizer = LOWERCASE)
	private String role;

	@Column(name = "subject", nullable = false)
	@FullTextField(analyzer = TEXT)
	private String subject;

	@Column(name = "body", nullable = false, length = LONG32)
	@FullTextField(analyzer = TEXT)
	private String body;

	/** One of the note categories the namespace has registered, by its name. See {@link NoteCategoryEntity}. */
	@Column(name = "category")
	@KeywordField(normalizer = LOWERCASE)
	private String category;

	@ElementCollection
	@CollectionTable(name = "note_participant",
		joinColumns = @JoinColumn(name = "note_id", foreignKey = @ForeignKey(name = "fk_note_participant_note_id")))
	@OnDelete(action = OnDeleteAction.CASCADE)
	@OrderColumn(name = "participant_order", nullable = false, columnDefinition = "integer default 0")
	@IndexedEmbedded
	private List<NoteParticipantEmbeddable> participants;

	/**
	 * The attachments of the errand this note uses.
	 * <p>
	 * The attachments stay owned by the errand: nothing cascades towards the attachment, and a row of the join table is
	 * removed by the database when either side goes. The note owns the join table, so linking or unlinking an attachment
	 * is a change of the note, and an attachment a note links cannot be removed from the errand until the note unlinks it.
	 * Read in the order of the file names, and of the ids for the same file name.
	 */
	@ManyToMany
	@JoinTable(name = "note_attachment",
		joinColumns = @JoinColumn(name = "note_id"),
		inverseJoinColumns = @JoinColumn(name = "attachment_id"),
		foreignKey = @ForeignKey(name = "fk_note_attachment_note_id", options = "on delete cascade"),
		inverseForeignKey = @ForeignKey(name = "fk_note_attachment_attachment_id", options = "on delete cascade"),
		uniqueConstraints = @UniqueConstraint(name = "uq_note_attachment_note_id_attachment_id", columnNames = {
			"note_id", "attachment_id"
		}),
		indexes = {
			@Index(name = "idx_note_attachment_note_id", columnList = "note_id"),
			@Index(name = "idx_note_attachment_attachment_id", columnList = "attachment_id")
		})
	@OrderBy("fileName, id")
	private List<AttachmentEntity> attachments;

	/** The identity of the caller that wrote the note: an AD account, or the name of a service. */
	@Column(name = "created_by")
	@KeywordField(normalizer = LOWERCASE)
	private String createdBy;

	@Column(name = "modified_by")
	@KeywordField(normalizer = LOWERCASE)
	private String modifiedBy;

	@Column(name = "created")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime created;

	@Column(name = "modified")
	@TimeZoneStorage(NORMALIZE)
	@NonStandardField(valueBinder = @ValueBinderRef(type = OffsetDateTimeBinder.class))
	private OffsetDateTime modified;

	/** Carries the ETag of the resource. */
	@Version
	@Column(name = "version", nullable = false, columnDefinition = "bigint default 0")
	private Long version;

	public static NoteEntity create() {
		return new NoteEntity();
	}

	@PrePersist
	void onCreate() {
		created = now(systemDefault()).truncatedTo(MILLIS);
	}

	@PreUpdate
	void onUpdate() {
		markModified();
	}

	/**
	 * Marks the note as modified now. This makes it dirty, so the next flush updates its row and moves its version.
	 */
	public void markModified() {
		modified = now(systemDefault()).truncatedTo(MILLIS);
	}

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public NoteEntity withId(final String id) {
		this.id = id;
		return this;
	}

	public ErrandEntity getErrandEntity() {
		return errandEntity;
	}

	public void setErrandEntity(final ErrandEntity errandEntity) {
		this.errandEntity = errandEntity;
	}

	public NoteEntity withErrandEntity(final ErrandEntity errandEntity) {
		this.errandEntity = errandEntity;
		return this;
	}

	public String getMunicipalityId() {
		return municipalityId;
	}

	public void setMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
	}

	public NoteEntity withMunicipalityId(final String municipalityId) {
		this.municipalityId = municipalityId;
		return this;
	}

	public String getNamespace() {
		return namespace;
	}

	public void setNamespace(final String namespace) {
		this.namespace = namespace;
	}

	public NoteEntity withNamespace(final String namespace) {
		this.namespace = namespace;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public NoteEntity withRole(final String role) {
		this.role = role;
		return this;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(final String subject) {
		this.subject = subject;
	}

	public NoteEntity withSubject(final String subject) {
		this.subject = subject;
		return this;
	}

	public String getBody() {
		return body;
	}

	public void setBody(final String body) {
		this.body = body;
	}

	public NoteEntity withBody(final String body) {
		this.body = body;
		return this;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(final String category) {
		this.category = category;
	}

	public NoteEntity withCategory(final String category) {
		this.category = category;
		return this;
	}

	public List<NoteParticipantEmbeddable> getParticipants() {
		return participants;
	}

	public void setParticipants(final List<NoteParticipantEmbeddable> participants) {
		this.participants = participants;
	}

	public NoteEntity withParticipants(final List<NoteParticipantEmbeddable> participants) {
		this.participants = participants;
		return this;
	}

	public List<AttachmentEntity> getAttachments() {
		return attachments;
	}

	public void setAttachments(final List<AttachmentEntity> attachments) {
		this.attachments = attachments;
	}

	public NoteEntity withAttachments(final List<AttachmentEntity> attachments) {
		this.attachments = attachments;
		return this;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(final String createdBy) {
		this.createdBy = createdBy;
	}

	public NoteEntity withCreatedBy(final String createdBy) {
		this.createdBy = createdBy;
		return this;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

	public NoteEntity withModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
		return this;
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public NoteEntity withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public OffsetDateTime getModified() {
		return modified;
	}

	public void setModified(final OffsetDateTime modified) {
		this.modified = modified;
	}

	public NoteEntity withModified(final OffsetDateTime modified) {
		this.modified = modified;
		return this;
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(final Long version) {
		this.version = version;
	}

	public NoteEntity withVersion(final Long version) {
		this.version = version;
		return this;
	}

	/**
	 * Equality over every field apart from the errand and the attachments.
	 */
	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if ((o == null) || (getClass() != o.getClass())) {
			return false;
		}
		final NoteEntity that = (NoteEntity) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(municipalityId, that.municipalityId)
			&& Objects.equals(namespace, that.namespace)
			&& Objects.equals(role, that.role)
			&& Objects.equals(subject, that.subject)
			&& Objects.equals(body, that.body)
			&& Objects.equals(category, that.category)
			&& Objects.equals(participants, that.participants)
			&& Objects.equals(createdBy, that.createdBy)
			&& Objects.equals(modifiedBy, that.modifiedBy)
			&& Objects.equals(created, that.created)
			&& Objects.equals(modified, that.modified)
			&& Objects.equals(version, that.version);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, municipalityId, namespace, role, subject, body, category, participants, createdBy, modifiedBy, created, modified, version);
	}

	@Override
	public String toString() {
		return "NoteEntity{" +
			"id='" + id + '\'' +
			", errandEntity=" + (errandEntity != null ? errandEntity.getId() : "null") +
			", municipalityId='" + municipalityId + '\'' +
			", namespace='" + namespace + '\'' +
			", role='" + role + '\'' +
			", subject='" + subject + '\'' +
			", body='" + body + '\'' +
			", category='" + category + '\'' +
			", participants=" + participants +
			", createdBy='" + createdBy + '\'' +
			", modifiedBy='" + modifiedBy + '\'' +
			", created=" + created +
			", modified=" + modified +
			", version=" + version +
			'}';
	}
}
