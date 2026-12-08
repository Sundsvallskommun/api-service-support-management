package se.sundsvall.supportmanagement.integration.db.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;

import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.LOWERCASE;
import static se.sundsvall.supportmanagement.integration.db.search.SearchAnalysisConfigurer.TEXT;

/**
 * Someone who took part in what a note records, such as a meeting or a phone call. Held by the note, in the order the
 * participants were given in.
 */
@Embeddable
public class NoteParticipantEmbeddable {

	@Column(name = "name", nullable = false)
	@FullTextField(analyzer = TEXT)
	private String name;

	@Column(name = "organization_name")
	@FullTextField(analyzer = TEXT)
	private String organizationName;

	/** The type of {@code externalId}, such as a type from the external-id-type metadata of the namespace. */
	@Column(name = "external_id_type", length = 128)
	@KeywordField(normalizer = LOWERCASE)
	private String externalIdType;

	@Column(name = "external_id")
	@KeywordField(normalizer = LOWERCASE)
	private String externalId;

	/** The role the participant had in what the note records. */
	@Column(name = "role")
	@KeywordField(normalizer = LOWERCASE)
	private String role;

	public static NoteParticipantEmbeddable create() {
		return new NoteParticipantEmbeddable();
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public NoteParticipantEmbeddable withName(final String name) {
		this.name = name;
		return this;
	}

	public String getOrganizationName() {
		return organizationName;
	}

	public void setOrganizationName(final String organizationName) {
		this.organizationName = organizationName;
	}

	public NoteParticipantEmbeddable withOrganizationName(final String organizationName) {
		this.organizationName = organizationName;
		return this;
	}

	public String getExternalIdType() {
		return externalIdType;
	}

	public void setExternalIdType(final String externalIdType) {
		this.externalIdType = externalIdType;
	}

	public NoteParticipantEmbeddable withExternalIdType(final String externalIdType) {
		this.externalIdType = externalIdType;
		return this;
	}

	public String getExternalId() {
		return externalId;
	}

	public void setExternalId(final String externalId) {
		this.externalId = externalId;
	}

	public NoteParticipantEmbeddable withExternalId(final String externalId) {
		this.externalId = externalId;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public NoteParticipantEmbeddable withRole(final String role) {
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
		final NoteParticipantEmbeddable that = (NoteParticipantEmbeddable) o;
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
		return "NoteParticipantEmbeddable{" +
			"name='" + name + '\'' +
			", organizationName='" + organizationName + '\'' +
			", externalIdType='" + externalIdType + '\'' +
			", externalId='" + externalId + '\'' +
			", role='" + role + '\'' +
			'}';
	}
}
