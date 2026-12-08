package se.sundsvall.supportmanagement.service.mapper;

import com.google.gson.FieldAttributes;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import se.sundsvall.supportmanagement.integration.db.model.ActionConfigConditionEntity;
import se.sundsvall.supportmanagement.integration.db.model.ActionConfigParameterEntity;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandActionEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandLabelEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.ErrandPhaseEntity;
import se.sundsvall.supportmanagement.integration.db.model.JsonParameterEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.ParameterEntity;
import se.sundsvall.supportmanagement.integration.db.model.PhaseTransitionEntity;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;
import se.sundsvall.supportmanagement.integration.db.model.StakeholderEntity;
import se.sundsvall.supportmanagement.integration.db.model.TimeMeasurementEntity;

import static org.assertj.core.api.Assertions.assertThat;

class CircularReferenceExclusionStrategyTest {

	private static final CircularReferenceExclusionStrategy INSTANCE = CircularReferenceExclusionStrategy.create();

	@Test
	void create() {
		assertThat(INSTANCE).isNotNull().isInstanceOf(CircularReferenceExclusionStrategy.class);
	}

	@Test
	void shouldSkipClass() {
		assertThat(INSTANCE.shouldSkipClass(Object.class)).isFalse();
		assertThat(INSTANCE.shouldSkipClass(null)).isFalse();
	}

	@Test
	void shouldNotSkipFieldForNonDeclaredClass() {
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(RevisionEntity.class, "id", true)))).isFalse();
	}

	@Test
	void shouldNotSkipFieldForNonDeclaredFieldInDeclaredClass() {
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(AttachmentEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandActionEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ActionConfigConditionEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ActionConfigParameterEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(JsonParameterEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(StakeholderEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ParameterEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandPhaseEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(PhaseTransitionEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(TimeMeasurementEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(NoteEntity.class, "id", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(NoteEntity.class, "participants", true)))).isFalse();
	}

	@Test
	void shouldSkipFieldForDeclaredFieldInDeclaredClass() {
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(AttachmentEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandActionEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ActionConfigConditionEntity.class, "actionConfigEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ActionConfigParameterEntity.class, "actionConfigEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(JsonParameterEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(StakeholderEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ParameterEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandPhaseEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(PhaseTransitionEntity.class, "phaseEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(TimeMeasurementEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(NoteEntity.class, "errandEntity", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(NoteEntity.class, "attachments", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "decisions", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "statements", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "investigations", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "notes", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "communications", true)))).isTrue();
	}

	@Test
	@DisplayName("Verification that what the suspension job has announced stays out of a snapshot")
	void shouldSkipTheBookkeepingOfTheSuspensionJob() {
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "suspensionEndNotifiedFor", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "suspendedTo", true)))).isFalse();
	}

	@Test
	@DisplayName("Verification that what an errand holds only once it is loaded is skipped, while what is stored in its place is kept")
	void shouldSkipWhatIsOnlyThereOnceLoaded() {
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandLabelEmbeddable.class, "metadataLabel", true)))).isTrue();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "tempPreviousStatus", true)))).isTrue();

		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandLabelEmbeddable.class, "metadataLabelId", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "previousStatus", true)))).isFalse();
		assertThat(INSTANCE.shouldSkipField(new FieldAttributes(FieldUtils.getField(ErrandEntity.class, "status", true)))).isFalse();
	}
}
