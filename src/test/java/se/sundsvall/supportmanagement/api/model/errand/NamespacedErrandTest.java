package se.sundsvall.supportmanagement.api.model.errand;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;
import static org.hamcrest.MatcherAssert.assertThat;

class NamespacedErrandTest {

	@Test
	void testBean() {
		assertThat(NamespacedErrand.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		final var namespace = "namespace";
		final var namespaceDisplayName = "namespaceDisplayName";
		final var errand = Errand.create().withId("id");

		final var namespacedErrand = NamespacedErrand.create()
			.withNamespace(namespace)
			.withNamespaceDisplayName(namespaceDisplayName)
			.withErrand(errand);

		assertThat(namespacedErrand).isNotNull().hasNoNullFieldsOrProperties();
		assertThat(namespacedErrand.getNamespace()).isEqualTo(namespace);
		assertThat(namespacedErrand.getNamespaceDisplayName()).isEqualTo(namespaceDisplayName);
		assertThat(namespacedErrand.getErrand()).isEqualTo(errand);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NamespacedErrand.create()).hasAllNullFieldsOrProperties();
		assertThat(new NamespacedErrand()).hasAllNullFieldsOrProperties();
	}

	@Test
	void theErrandIsWrittenBesideItsNamespaceAndNotWithinAFieldOfItsOwn() {
		final var json = JsonMapper.builder().build().readTree(JsonMapper.builder().build().writeValueAsString(NamespacedErrand.create()
			.withNamespace("MY_NAMESPACE")
			.withErrand(Errand.create().withId("id").withErrandNumber("KC-23010001"))));

		assertThat(json.get("namespace").asString()).isEqualTo("MY_NAMESPACE");
		assertThat(json.get("id").asString()).isEqualTo("id");
		assertThat(json.get("errandNumber").asString()).isEqualTo("KC-23010001");
		assertThat(json.has("errand")).isFalse();
	}
}
