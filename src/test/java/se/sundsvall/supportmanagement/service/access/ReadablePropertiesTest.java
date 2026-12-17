package se.sundsvall.supportmanagement.service.access;

import jakarta.persistence.Transient;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.model.enums.ErrandField;
import se.sundsvall.supportmanagement.model.enums.ProtectedResource;

import static org.assertj.core.api.Assertions.assertThat;

class ReadablePropertiesTest {

	private static final Set<ProtectedResource> ALL_RESOURCES = EnumSet.allOf(ProtectedResource.class);

	@ParameterizedTest
	@CsvSource({
		"title,TITLE", "category,CLASSIFICATION", "type,CLASSIFICATION", "suspendedTo,SUSPENSION", "contactReasonEntity.reason,CONTACT_REASON", "stakeholders.firstName,STAKEHOLDERS", "parameters.key,PARAMETERS"
	})
	void aPropertyFollowsTheFieldItBelongsTo(final String property, final ErrandField field) {
		assertThat(reading(Map.of(field, Set.of())).allowAll(List.of(property))).isTrue();
		assertThat(reading(Map.of(ErrandField.ID, Set.of())).allowAll(List.of(property))).isFalse();
	}

	@Test
	void everyPropertyNamedHasToBeReadable() {
		assertThat(reading(Map.of(ErrandField.TITLE, Set.of())).allowAll(List.of("title", "priority"))).isFalse();
	}

	@Test
	void aFieldGrantedSingleKeysIsClosed() {
		assertThat(reading(Map.of(ErrandField.PARAMETERS, Set.of("key"))).allowAll(List.of("parameters.values"))).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"previousStatus", "accessLabels.metadataLabelId", "notifications.content", "timeMeasures", "stakeholders.errandEntity.title", "noSuchProperty"
	})
	void whatTheAnswerDoesNotShowIsClosedWhereAnythingIsWithheld(final String property) {
		final var everyField = Arrays.stream(ErrandField.values()).collect(Collectors.toMap(Function.identity(), _ -> Set.<String>of()));

		assertThat(reading(everyField).allowAll(List.of(property))).isFalse();
		assertThat(reading(null).allowAll(List.of(property))).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"attachments.fileName", "stakeholders.errandEntity.attachments.fileName"
	})
	void attachmentsFollowTheirResource(final String property) {
		assertThat(reading(null).allowAll(List.of(property))).isTrue();
		assertThat(new ReadableProperties(null, Set.of()).allowAll(List.of(property))).isFalse();
	}

	@Test
	void whereTheErrandBelongsIsNoSecret() {
		assertThat(reading(Map.of()).allowAll(List.of("namespace", "municipalityId"))).isTrue();
	}

	/**
	 * A property added to the errand is closed until it is placed. Listed here, so that it is placed on purpose.
	 */
	@Test
	void thePropertiesLeftClosedAreKnown() {
		final var everyField = Arrays.stream(ErrandField.values()).collect(Collectors.toMap(Function.identity(), _ -> Set.<String>of()));
		final var properties = reading(everyField);

		final var closed = Arrays.stream(ErrandEntity.class.getDeclaredFields())
			.filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic() && !field.isAnnotationPresent(Transient.class))
			.map(java.lang.reflect.Field::getName)
			.filter(name -> !properties.allowAll(List.of(name)));

		assertThat(closed).containsExactlyInAnyOrder("previousStatus", "accessLabels", "notifications", "timeMeasures", "suspensionEndNotifiedFor",
			"decisions", "statements", "investigations", "notes", "communications");
	}

	private static ReadableProperties reading(final Map<ErrandField, Set<String>> readable) {
		return new ReadableProperties(readable, ALL_RESOURCES);
	}
}
