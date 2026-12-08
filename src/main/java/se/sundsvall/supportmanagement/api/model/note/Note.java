package se.sundsvall.supportmanagement.api.model.note;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import se.sundsvall.supportmanagement.api.model.attachment.ErrandAttachment;
import se.sundsvall.supportmanagement.api.validation.NullOrNotBlank;
import se.sundsvall.supportmanagement.api.validation.groups.OnCreate;
import se.sundsvall.supportmanagement.api.validation.groups.OnUpdate;

import static io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY;

/**
 * A note on an errand, stored in SupportManagement.
 * <p>
 * The required fields are demanded on creation only, and the OnUpdate group omits them. A value that is supplied is
 * checked on both creation and update, and an update may leave a required field out but not send it blank.
 */
@Schema(description = "Note model")
public class Note {

	@Schema(description = "Note ID", examples = "5f79a808-0ef3-4985-99b9-b12f23e202a7", accessMode = READ_ONLY)
	private String id;

	@Schema(description = "Role of the author. Required when the note is created", examples = "FIRST_LINE_SUPPORT", minLength = 1, maxLength = 255)
	@NotBlank(groups = {
		Default.class, OnCreate.class
	})
	@NullOrNotBlank(groups = OnUpdate.class)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String role;

	@Schema(description = "Subject of the note. Required when the note is created", examples = "Samtal med sökanden", minLength = 1, maxLength = 255)
	@NotBlank(groups = {
		Default.class, OnCreate.class
	})
	@NullOrNotBlank(groups = OnUpdate.class)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String subject;

	@Schema(description = "Text of the note. Required when the note is created", examples = "Sökanden ringde och frågade efter beslutet.", minLength = 1)
	@NotBlank(groups = {
		Default.class, OnCreate.class
	})
	@NullOrNotBlank(groups = OnUpdate.class)
	private String body;

	@Schema(description = "Category of the note, one of the note categories registered for the namespace. An empty value in an update removes it", examples = "PHONE_CALL", maxLength = 255)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String category;

	@ArraySchema(schema = @Schema(implementation = NoteParticipant.class),
		arraySchema = @Schema(description = "Participants in what the note records, in the order given. Replaced as a whole when sent in an update, where an empty list removes them all"),
		maxItems = 100)
	@Size(max = 100, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private List<@NotNull(groups = {
		Default.class, OnCreate.class, OnUpdate.class
	}) @Valid NoteParticipant> participants;

	@ArraySchema(schema = @Schema(implementation = ErrandAttachment.class, accessMode = READ_ONLY),
		arraySchema = @Schema(description = "Attachments of the errand linked to this note, without their content, sorted by file name", accessMode = READ_ONLY))
	private List<ErrandAttachment> attachments;

	@Schema(description = "Identity of the caller who created the note", examples = "jo12doe", accessMode = READ_ONLY)
	private String createdBy;

	@Schema(description = "Identity of the caller who last modified the note", examples = "jo12doe", accessMode = READ_ONLY)
	private String modifiedBy;

	@Schema(description = "Timestamp when the note was created", examples = "2000-10-31T01:30:00.000+02:00", accessMode = READ_ONLY)
	@DateTimeFormat(iso = ISO.DATE_TIME)
	private OffsetDateTime created;

	@Schema(description = "Timestamp when the note was last modified", examples = "2000-10-31T01:30:00.000+02:00", accessMode = READ_ONLY)
	@DateTimeFormat(iso = ISO.DATE_TIME)
	private OffsetDateTime modified;

	@Schema(description = "Version of the note, carried as the ETag of the resource", examples = "0", accessMode = READ_ONLY)
	private Long version;

	public static Note create() {
		return new Note();
	}

	public String getId() {
		return id;
	}

	public void setId(final String id) {
		this.id = id;
	}

	public Note withId(final String id) {
		this.id = id;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public Note withRole(final String role) {
		this.role = role;
		return this;
	}

	public String getSubject() {
		return subject;
	}

	public void setSubject(final String subject) {
		this.subject = subject;
	}

	public Note withSubject(final String subject) {
		this.subject = subject;
		return this;
	}

	public String getBody() {
		return body;
	}

	public void setBody(final String body) {
		this.body = body;
	}

	public Note withBody(final String body) {
		this.body = body;
		return this;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(final String category) {
		this.category = category;
	}

	public Note withCategory(final String category) {
		this.category = category;
		return this;
	}

	public List<NoteParticipant> getParticipants() {
		return participants;
	}

	public void setParticipants(final List<NoteParticipant> participants) {
		this.participants = participants;
	}

	public Note withParticipants(final List<NoteParticipant> participants) {
		this.participants = participants;
		return this;
	}

	public List<ErrandAttachment> getAttachments() {
		return attachments;
	}

	public void setAttachments(final List<ErrandAttachment> attachments) {
		this.attachments = attachments;
	}

	public Note withAttachments(final List<ErrandAttachment> attachments) {
		this.attachments = attachments;
		return this;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(final String createdBy) {
		this.createdBy = createdBy;
	}

	public Note withCreatedBy(final String createdBy) {
		this.createdBy = createdBy;
		return this;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

	public Note withModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
		return this;
	}

	public OffsetDateTime getCreated() {
		return created;
	}

	public void setCreated(final OffsetDateTime created) {
		this.created = created;
	}

	public Note withCreated(final OffsetDateTime created) {
		this.created = created;
		return this;
	}

	public OffsetDateTime getModified() {
		return modified;
	}

	public void setModified(final OffsetDateTime modified) {
		this.modified = modified;
	}

	public Note withModified(final OffsetDateTime modified) {
		this.modified = modified;
		return this;
	}

	public Long getVersion() {
		return version;
	}

	public void setVersion(final Long version) {
		this.version = version;
	}

	public Note withVersion(final Long version) {
		this.version = version;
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
		final Note that = (Note) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(role, that.role)
			&& Objects.equals(subject, that.subject)
			&& Objects.equals(body, that.body)
			&& Objects.equals(category, that.category)
			&& Objects.equals(participants, that.participants)
			&& Objects.equals(attachments, that.attachments)
			&& Objects.equals(createdBy, that.createdBy)
			&& Objects.equals(modifiedBy, that.modifiedBy)
			&& Objects.equals(created, that.created)
			&& Objects.equals(modified, that.modified)
			&& Objects.equals(version, that.version);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, role, subject, body, category, participants, attachments, createdBy, modifiedBy, created, modified, version);
	}

	@Override
	public String toString() {
		return "Note{" +
			"id='" + id + '\'' +
			", role='" + role + '\'' +
			", subject='" + subject + '\'' +
			", body='" + body + '\'' +
			", category='" + category + '\'' +
			", participants=" + participants +
			", attachments=" + attachments +
			", createdBy='" + createdBy + '\'' +
			", modifiedBy='" + modifiedBy + '\'' +
			", created=" + created +
			", modified=" + modified +
			", version=" + version +
			'}';
	}
}
