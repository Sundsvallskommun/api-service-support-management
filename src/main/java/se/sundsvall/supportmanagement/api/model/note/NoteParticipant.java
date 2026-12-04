package se.sundsvall.supportmanagement.api.model.note;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import java.util.Objects;
import se.sundsvall.supportmanagement.api.validation.groups.OnCreate;
import se.sundsvall.supportmanagement.api.validation.groups.OnUpdate;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

/**
 * Someone who took part in what a note records. Every rule applies on creation and update alike.
 */
@Schema(description = "NoteParticipant model")
public class NoteParticipant {

	@Schema(description = "Name of the participant", examples = "Kim Andersson", requiredMode = REQUIRED, minLength = 1, maxLength = 255)
	@NotBlank(groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String name;

	@Schema(description = "Organization the participant represents", examples = "Miljökontoret", maxLength = 255)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String organizationName;

	@Schema(description = "Type of the external id of the participant", examples = "EMPLOYEE_ID", maxLength = 128)
	@Size(max = 128, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String externalIdType;

	@Schema(description = "External id of the participant", examples = "kim01and", maxLength = 255)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String externalId;

	@Schema(description = "Role of the participant", examples = "Inspector", maxLength = 255)
	@Size(max = 255, groups = {
		Default.class, OnCreate.class, OnUpdate.class
	})
	private String role;

	public static NoteParticipant create() {
		return new NoteParticipant();
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public NoteParticipant withName(final String name) {
		this.name = name;
		return this;
	}

	public String getOrganizationName() {
		return organizationName;
	}

	public void setOrganizationName(final String organizationName) {
		this.organizationName = organizationName;
	}

	public NoteParticipant withOrganizationName(final String organizationName) {
		this.organizationName = organizationName;
		return this;
	}

	public String getExternalIdType() {
		return externalIdType;
	}

	public void setExternalIdType(final String externalIdType) {
		this.externalIdType = externalIdType;
	}

	public NoteParticipant withExternalIdType(final String externalIdType) {
		this.externalIdType = externalIdType;
		return this;
	}

	public String getExternalId() {
		return externalId;
	}

	public void setExternalId(final String externalId) {
		this.externalId = externalId;
	}

	public NoteParticipant withExternalId(final String externalId) {
		this.externalId = externalId;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public NoteParticipant withRole(final String role) {
		this.role = role;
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
		final NoteParticipant that = (NoteParticipant) o;
		return Objects.equals(name, that.name)
			&& Objects.equals(organizationName, that.organizationName)
			&& Objects.equals(externalIdType, that.externalIdType)
			&& Objects.equals(externalId, that.externalId)
			&& Objects.equals(role, that.role);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, organizationName, externalIdType, externalId, role);
	}

	@Override
	public String toString() {
		return "NoteParticipant{" +
			"name='" + name + '\'' +
			", organizationName='" + organizationName + '\'' +
			", externalIdType='" + externalIdType + '\'' +
			", externalId='" + externalId + '\'' +
			", role='" + role + '\'' +
			'}';
	}
}
