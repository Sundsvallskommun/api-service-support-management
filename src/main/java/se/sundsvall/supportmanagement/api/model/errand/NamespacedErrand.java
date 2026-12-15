package se.sundsvall.supportmanagement.api.model.errand;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

import static io.swagger.v3.oas.annotations.media.Schema.AccessMode.READ_ONLY;

@Schema(description = "An errand, as it is read in its own namespace, together with the namespace it belongs to")
public class NamespacedErrand {

	@Schema(description = "Namespace the errand belongs to", example = "MY_NAMESPACE", accessMode = READ_ONLY)
	private String namespace;

	@Schema(description = "Display name of the namespace", example = "My namespace", accessMode = READ_ONLY)
	private String namespaceDisplayName;

	@JsonUnwrapped
	private Errand errand;

	public static NamespacedErrand create() {
		return new NamespacedErrand();
	}

	public String getNamespace() {
		return namespace;
	}

	public void setNamespace(final String namespace) {
		this.namespace = namespace;
	}

	public NamespacedErrand withNamespace(final String namespace) {
		this.namespace = namespace;
		return this;
	}

	public String getNamespaceDisplayName() {
		return namespaceDisplayName;
	}

	public void setNamespaceDisplayName(final String namespaceDisplayName) {
		this.namespaceDisplayName = namespaceDisplayName;
	}

	public NamespacedErrand withNamespaceDisplayName(final String namespaceDisplayName) {
		this.namespaceDisplayName = namespaceDisplayName;
		return this;
	}

	public Errand getErrand() {
		return errand;
	}

	public void setErrand(final Errand errand) {
		this.errand = errand;
	}

	public NamespacedErrand withErrand(final Errand errand) {
		this.errand = errand;
		return this;
	}

	@Override
	public int hashCode() {
		return Objects.hash(errand, namespace, namespaceDisplayName);
	}

	@Override
	public boolean equals(final Object obj) {
		if (this == obj) {
			return true;
		}
		if (!(obj instanceof final NamespacedErrand other)) {
			return false;
		}
		return Objects.equals(errand, other.errand) && Objects.equals(namespace, other.namespace) && Objects.equals(namespaceDisplayName, other.namespaceDisplayName);
	}

	@Override
	public String toString() {
		return "NamespacedErrand [namespace=" + namespace + ", namespaceDisplayName=" + namespaceDisplayName + ", errand=" + errand + "]";
	}
}
