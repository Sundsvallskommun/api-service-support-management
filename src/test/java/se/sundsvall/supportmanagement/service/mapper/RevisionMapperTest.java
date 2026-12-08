package se.sundsvall.supportmanagement.service.mapper;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.supportmanagement.api.model.revision.Revision;
import se.sundsvall.supportmanagement.integration.db.ErrandsRepository;
import se.sundsvall.supportmanagement.integration.db.model.AttachmentEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.ErrandLabelEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.MetadataLabelEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteParticipantEmbeddable;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;

import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static java.util.UUID.randomUUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@ActiveProfiles("junit")
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-junit.sql"
})
class RevisionMapperTest {

	private static final String ENTITY_UUID = randomUUID().toString();
	private static final String REVISION_UUID = randomUUID().toString();
	private static final String DESCRIPTION_VALUE = "descriptionValue";
	private static final Integer VERSION = 666;
	private static final String SNAPSHOT = "snapshot";
	private static final String ENTITY_TYPE = "entityType";
	private static final OffsetDateTime CREATED = OffsetDateTime.now();
	private static final String NOTE_UUID = randomUUID().toString();

	@Autowired
	private ErrandsRepository errandsRepository;

	@Test
	void toRevisionEntity() {
		final var revision = RevisionMapper.toRevisionEntity(createErrandEntity());

		assertThat(revision).isNotNull();
		assertThat(revision.getCreated()).isNull();
		assertThat(revision.getEntityId()).isEqualTo(ENTITY_UUID);
		assertThat(revision.getEntityType()).isEqualTo(ErrandEntity.class.getSimpleName());
		assertThat(revision.getId()).isNull();
		assertThat(revision.getSerializedSnapshot()).isEqualToIgnoringNewLines("{\"id\":\"" + ENTITY_UUID + "\",\"description\":\"" + DESCRIPTION_VALUE + "\"}");
		assertThat(revision.getVersion()).isNull();
	}

	@Test
	void toSerializedSnapshot() {
		final var serializedSnapshot = RevisionMapper.toSerializedSnapshot(createErrandEntity());
		assertThat(serializedSnapshot).isEqualToIgnoringNewLines("{\"id\":\"" + ENTITY_UUID + "\",\"description\":\"" + DESCRIPTION_VALUE + "\"}");
	}

	@Test
	void toSerializedSnapshotFromDB() {
		var errand = errandsRepository.getReferenceById("ERRAND_ID-4");
		final var serializedSnapshot = RevisionMapper.toSerializedSnapshot(errand);
		assertThat(serializedSnapshot).isEqualToIgnoringNewLines(
			"""
				{"id":"ERRAND_ID-4","externalTags":[],"stakeholders":[{"id":3004,"externalId":"EXTERNAL_ID-3","externalIdType":"ENTERPRISE","contactChannels":[],"parameters":[]}],"municipalityId":"2305","namespace":"NAMESPACE.3","title":"TITLE-3","category":"CATEGORY-3","type":"TYPE-3","status":"STATUS-3","lifecycle":"ACTIVE","priority":"PRIORITY-3","reporterUserId":"REPORTER_USER_ID-3","assignedUserId":"ASSIGNED_USER_ID-3","assignedGroupId":"ASSIGNED_GROUP_ID-3","escalationEmail":"ESCALATION_EMAIL_4","parameters":[],"jsonParameters":[],"attachments":[],"notifications":[],"actions":[],"phases":[],"labels":[],"accessLabels":[],"errandNumber":"KC-23020004","timeMeasures":[],"measures":[]}
				""");
	}

	@Test
	@DisplayName("Verification that an attachment reaches a snapshot without the file it holds, and without the id of the row holding it - a revision keeps the errand as it was, not what was uploaded to it or where that ended up")
	void toSerializedSnapshotLeavesOutWhatAnAttachmentPointsAt() {
		final var serializedSnapshot = RevisionMapper.toSerializedSnapshot(errandsRepository.getReferenceById("ERRAND_ID-1"));

		// Covers the id of the data row as well, since its name begins with the name of the association.
		assertThat(serializedSnapshot).contains("ATTACHMENT_ID-1").doesNotContain("attachmentData");
	}

	@Test
	@DisplayName("Verification that what an errand holds only once it is loaded stays out of a snapshot - otherwise the same errand would read differently written and read")
	void toSerializedSnapshotLeavesOutWhatIsOnlyThereOnceLoaded() {
		final var label = MetadataLabelEntity.create()
			.withId("label-id")
			.withDisplayName("Ansokan")
			.withResourcePath("ANSOKAN");
		final var errand = ErrandEntity.create()
			.withId(ENTITY_UUID)
			.withTempPreviousStatus("STATUS-1")
			.withLabels(List.of(ErrandLabelEmbeddable.create().withMetadataLabelId("label-id").withMetadataLabel(label)));

		assertThat(RevisionMapper.toSerializedSnapshot(errand)).isEqualToIgnoringNewLines("{\"id\":\"" + ENTITY_UUID + "\",\"labels\":[{\"metadataLabelId\":\"label-id\"}]}");
	}

	@Test
	void toSerializedSnapshotFromNull() {
		assertThat(RevisionMapper.toSerializedSnapshot((ErrandEntity) null)).isNull();
	}

	@Test
	void toRevisionEntityOfANote() {
		final var revision = RevisionMapper.toRevisionEntity(createNoteEntity());

		assertThat(revision.getCreated()).isNull();
		assertThat(revision.getId()).isNull();
		assertThat(revision.getEntityId()).isEqualTo(NOTE_UUID);
		assertThat(revision.getEntityType()).isEqualTo("NoteEntity");
		assertThat(revision.getNamespace()).isEqualTo("NAMESPACE.1");
		assertThat(revision.getMunicipalityId()).isEqualTo("2281");
		assertThat(revision.getVersion()).isNull();
		assertThat(revision.getSerializedSnapshot()).isEqualTo(RevisionMapper.toSerializedSnapshot(createNoteEntity()));
	}

	@Test
	@DisplayName("Verification that the snapshot of a note holds its fields and its participants, in their order, but not its version")
	void toSerializedSnapshotOfANote() {
		assertThat(RevisionMapper.toSerializedSnapshot(createNoteEntity())).isEqualToIgnoringNewLines("""
			{"id":"%s","municipalityId":"2281","namespace":"NAMESPACE.1","role":"FIRST_LINE_SUPPORT","subject":"Samtal","body":"Sökanden ringde.","category":"PHONE_CALL",\
			"participants":[{"name":"Kim Andersson","organizationName":"Miljökontoret","externalIdType":"EMPLOYEE_ID","externalId":"kim01and","role":"Inspektör"},{"name":"Lo Svensson"}],\
			"createdBy":"joe01doe","modifiedBy":"lis04son","created":"2026-01-01T10:00:00+01:00","modified":"2026-01-02T11:00:00+01:00"}""".formatted(NOTE_UUID));
	}

	@Test
	@DisplayName("Verification that the snapshot of a note holds neither the errand nor the content of its attachments, though the note points at an errand that has them")
	void toSerializedSnapshotOfANoteLeavesOutTheErrand() {
		final var errand = errandsRepository.getReferenceById("ERRAND_ID-1");
		final var note = createNoteEntity().withErrandEntity(errand);

		assertThat(RevisionMapper.toSerializedSnapshot(note))
			.isEqualTo(RevisionMapper.toSerializedSnapshot(createNoteEntity()))
			.doesNotContain("ERRAND_ID-1")
			.doesNotContain("ATTACHMENT_ID-1")
			.doesNotContain("errandEntity")
			.doesNotContain("attachment");
	}

	@Test
	@DisplayName("Verification that the snapshot of a note links each attachment it uses by its id and its file name, and holds nothing else of the attachment or the errand it belongs to")
	void toSerializedSnapshotOfANoteLinksItsAttachments() {
		final var attachments = errandsRepository.getReferenceById("ERRAND_ID-1").getAttachments();

		assertThat(RevisionMapper.toSerializedSnapshot(createNoteEntity().withAttachments(attachments)))
			.endsWith("""
				"attachmentLinks":[{"id":"ATTACHMENT_ID-1","fileName":"Test_image.jpg"}]}""")
			.doesNotContain("\"attachments\"")
			.doesNotContain("image/jpeg")
			.doesNotContain("attachmentData")
			.doesNotContain("errandEntity")
			.doesNotContain("ERRAND_ID-1");
	}

	@Test
	@DisplayName("Verification that the snapshot of a note links its attachments in the order of their ids, whatever their file names and the order the note holds them in, and leaves the order of the note alone")
	void toSerializedSnapshotOfANoteLinksItsAttachmentsInOrder() {
		final var first = AttachmentEntity.create().withId("ATTACHMENT-1").withFileName("bilaga.pdf");
		final var second = AttachmentEntity.create().withId("ATTACHMENT-2").withFileName("Bilaga.pdf");
		final var third = AttachmentEntity.create().withId("ATTACHMENT-0").withFileName("yttrande.txt");
		final var linkedLast = new ArrayList<>(List.of(third, second, first));

		final var snapshot = RevisionMapper.toSerializedSnapshot(createNoteEntity().withAttachments(linkedLast));

		assertThat(snapshot)
			.isEqualTo(RevisionMapper.toSerializedSnapshot(createNoteEntity().withAttachments(List.of(first, second, third))))
			.endsWith("""
				"attachmentLinks":[{"id":"ATTACHMENT-0","fileName":"yttrande.txt"},{"id":"ATTACHMENT-1","fileName":"bilaga.pdf"},{"id":"ATTACHMENT-2","fileName":"Bilaga.pdf"}]}""");
		assertThat(linkedLast).containsExactly(third, second, first);
	}

	@Test
	@DisplayName("Verification that the snapshot of a note linking no attachment holds no links")
	void toSerializedSnapshotOfANoteLinkingNoAttachment() {
		assertThat(RevisionMapper.toSerializedSnapshot(createNoteEntity().withAttachments(new ArrayList<>())))
			.endsWith("""
				"attachmentLinks":[]}""");
	}

	@Test
	void toSerializedSnapshotOfANoteFromNull() {
		assertThat(RevisionMapper.toSerializedSnapshot((NoteEntity) null)).isNull();
	}

	@Test
	void toRevision() {
		final var revision = RevisionMapper.toRevision(createRevisionEntity());

		assertThat(revision).isNotNull()
			.extracting(
				Revision::getCreated,
				Revision::getEntityId,
				Revision::getEntityType,
				Revision::getId,
				Revision::getVersion)
			.containsExactly(
				CREATED,
				ENTITY_UUID,
				ENTITY_TYPE,
				REVISION_UUID,
				VERSION);
	}

	@Test
	void toRevisionFromNull() {
		assertThat(RevisionMapper.toRevision(null)).isNull();
	}

	@Test
	void toRevisions() {
		final var revisions = RevisionMapper.toRevisions(List.of(createRevisionEntity()));

		assertThat(revisions).hasSize(1)
			.extracting(
				Revision::getCreated,
				Revision::getEntityId,
				Revision::getEntityType,
				Revision::getId,
				Revision::getVersion)
			.containsExactly(tuple(
				CREATED,
				ENTITY_UUID,
				ENTITY_TYPE,
				REVISION_UUID,
				VERSION));
	}

	@Test
	void toRevisionsFromNull() {
		assertThat(RevisionMapper.toRevisions(null)).isEmpty();
	}

	@Test
	void toRevisionsFromEmptyList() {
		assertThat(RevisionMapper.toRevisions(emptyList())).isEmpty();
	}

	@Test
	void toRevisionsListContainingNulls() {
		assertThat(RevisionMapper.toRevisions(singletonList(null))).isEmpty();
	}

	private RevisionEntity createRevisionEntity() {
		return RevisionEntity.create()
			.withCreated(CREATED)
			.withEntityId(ENTITY_UUID)
			.withEntityType(ENTITY_TYPE)
			.withId(REVISION_UUID)
			.withSerializedSnapshot(SNAPSHOT)
			.withVersion(VERSION);
	}

	private ErrandEntity createErrandEntity() {
		return ErrandEntity.create()
			.withId(ENTITY_UUID)
			.withDescription(DESCRIPTION_VALUE);
	}

	private static NoteEntity createNoteEntity() {
		return NoteEntity.create()
			.withId(NOTE_UUID)
			.withMunicipalityId("2281")
			.withNamespace("NAMESPACE.1")
			.withRole("FIRST_LINE_SUPPORT")
			.withSubject("Samtal")
			.withBody("Sökanden ringde.")
			.withCategory("PHONE_CALL")
			.withParticipants(List.of(
				NoteParticipantEmbeddable.create().withName("Kim Andersson").withOrganizationName("Miljökontoret").withExternalIdType("EMPLOYEE_ID").withExternalId("kim01and").withRole("Inspektör"),
				NoteParticipantEmbeddable.create().withName("Lo Svensson")))
			.withCreatedBy("joe01doe")
			.withModifiedBy("lis04son")
			.withCreated(OffsetDateTime.of(2026, 1, 1, 10, 0, 0, 0, ZoneOffset.ofHours(1)))
			.withModified(OffsetDateTime.of(2026, 1, 2, 11, 0, 0, 0, ZoneOffset.ofHours(1)))
			.withVersion(4L);
	}
}
