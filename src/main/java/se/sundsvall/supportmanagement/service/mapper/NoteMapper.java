package se.sundsvall.supportmanagement.service.mapper;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import se.sundsvall.supportmanagement.api.model.MetaData;
import se.sundsvall.supportmanagement.api.model.note.FindNotesResponse;
import se.sundsvall.supportmanagement.api.model.note.Note;
import se.sundsvall.supportmanagement.api.model.note.NoteParticipant;
import se.sundsvall.supportmanagement.integration.db.model.ErrandEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;
import se.sundsvall.supportmanagement.integration.db.model.NoteParticipantEmbeddable;

import static java.util.Collections.emptyList;
import static java.util.Optional.ofNullable;
import static java.util.stream.Collectors.toCollection;
import static org.apache.commons.lang3.StringUtils.isEmpty;
import static se.sundsvall.supportmanagement.service.mapper.ErrandAttachmentMapper.toErrandAttachments;

public final class NoteMapper {

	private NoteMapper() {}

	/**
	 * Builds a note of the errand from the request, without attachments. The fields the caller may not set, such as the
	 * id, the attachments and the version, are not read from it.
	 */
	public static NoteEntity toNoteEntity(final Note note, final ErrandEntity errandEntity, final String namespace, final String municipalityId) {
		return NoteEntity.create()
			.withErrandEntity(errandEntity)
			.withNamespace(namespace)
			.withMunicipalityId(municipalityId)
			.withRole(note.getRole())
			.withSubject(note.getSubject())
			.withBody(note.getBody())
			.withCategory(note.getCategory())
			.withParticipants(toNoteParticipantEmbeddables(note.getParticipants()))
			.withAttachments(new ArrayList<>());
	}

	/**
	 * Applies the fields the patch carries. A null field leaves the stored value as it is, and an empty category removes
	 * the category. Participants that are sent replace the stored ones as a whole, unless they are the same participants
	 * in the same order, which leaves the stored ones in place.
	 */
	public static NoteEntity updateNoteEntity(final NoteEntity entity, final Note note) {
		ofNullable(note.getRole()).ifPresent(entity::setRole);
		ofNullable(note.getSubject()).ifPresent(entity::setSubject);
		ofNullable(note.getBody()).ifPresent(entity::setBody);
		ofNullable(note.getCategory()).ifPresent(value -> entity.setCategory(isEmpty(value) ? null : value));
		ofNullable(note.getParticipants())
			.map(NoteMapper::toNoteParticipantEmbeddables)
			.filter(participants -> !participants.equals(entity.getParticipants()))
			.ifPresent(entity::setParticipants);
		return entity;
	}

	public static Note toNote(final NoteEntity entity) {
		return Note.create()
			.withId(entity.getId())
			.withRole(entity.getRole())
			.withSubject(entity.getSubject())
			.withBody(entity.getBody())
			.withCategory(entity.getCategory())
			.withParticipants(toNoteParticipants(entity.getParticipants()))
			.withAttachments(toErrandAttachments(entity.getAttachments()))
			.withCreatedBy(entity.getCreatedBy())
			.withModifiedBy(entity.getModifiedBy())
			.withCreated(entity.getCreated())
			.withModified(entity.getModified())
			.withVersion(entity.getVersion());
	}

	public static FindNotesResponse toFindNotesResponse(final Page<NoteEntity> page) {
		return FindNotesResponse.create()
			.withMetaData(MetaData.create()
				.withPage(page.getNumber() + 1)
				.withLimit(page.getSize())
				.withCount(page.getNumberOfElements())
				.withTotalRecords(page.getTotalElements())
				.withTotalPages(page.getTotalPages()))
			.withNotes(page.getContent().stream()
				.map(NoteMapper::toNote)
				.toList());
	}

	private static List<NoteParticipantEmbeddable> toNoteParticipantEmbeddables(final List<NoteParticipant> participants) {
		return ofNullable(participants).orElse(emptyList()).stream()
			.map(participant -> NoteParticipantEmbeddable.create()
				.withName(participant.getName())
				.withOrganizationName(participant.getOrganizationName())
				.withExternalIdType(participant.getExternalIdType())
				.withExternalId(participant.getExternalId())
				.withRole(participant.getRole()))
			.collect(toCollection(ArrayList::new));
	}

	private static List<NoteParticipant> toNoteParticipants(final List<NoteParticipantEmbeddable> participants) {
		return ofNullable(participants).orElse(emptyList()).stream()
			.map(participant -> NoteParticipant.create()
				.withName(participant.getName())
				.withOrganizationName(participant.getOrganizationName())
				.withExternalIdType(participant.getExternalIdType())
				.withExternalId(participant.getExternalId())
				.withRole(participant.getRole()))
			.toList();
	}
}
