package se.sundsvall.supportmanagement.service;

import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.integration.db.NoteCategoryRepository;
import se.sundsvall.supportmanagement.integration.db.NoteRepository;

import static java.util.Optional.ofNullable;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;

/**
 * Upholds the rules of a note that depend on the metadata of the namespace, and the rule that an attachment a note
 * links stays on the errand.
 */
@Component
public class NoteValidator {

	private static final String BAD_CATEGORY = "'%s' is not a valid note category for namespace '%s' and municipality with id '%s'";
	private static final String ATTACHMENT_OF_A_NOTE = "Attachment with id '%s' is linked to a note, and cannot be removed from errand with id '%s' until the note unlinks it";

	private final NoteCategoryRepository noteCategoryRepository;
	private final NoteRepository noteRepository;

	NoteValidator(final NoteCategoryRepository noteCategoryRepository, final NoteRepository noteRepository) {
		this.noteCategoryRepository = noteCategoryRepository;
		this.noteRepository = noteRepository;
	}

	/**
	 * Rejects a category the namespace has not registered.
	 *
	 * @param  namespace                                    namespace of the errand.
	 * @param  municipalityId                               municipality of the errand.
	 * @param  category                                     the category to check. Null is left alone.
	 * @throws se.sundsvall.dept44.problem.ThrowableProblem 400 when the namespace has no note category by that name.
	 */
	public void validateCategory(final String namespace, final String municipalityId, final String category) {
		ofNullable(category).ifPresent(value -> {
			if (!noteCategoryRepository.existsByNamespaceAndMunicipalityIdAndName(namespace, municipalityId, value)) {
				throw Problem.valueOf(BAD_REQUEST, BAD_CATEGORY.formatted(value, namespace, municipalityId));
			}
		});
	}

	/**
	 * Rejects removing an attachment from the errand while a note of the errand links it.
	 *
	 * @param  namespace                                    namespace of the errand.
	 * @param  municipalityId                               municipality of the errand.
	 * @param  errandId                                     the errand the attachment belongs to.
	 * @param  attachmentId                                 the attachment about to be removed.
	 * @throws se.sundsvall.dept44.problem.ThrowableProblem 409 when a note of the errand links the attachment.
	 */
	public void validateAttachmentRemovable(final String namespace, final String municipalityId, final String errandId, final String attachmentId) {
		if (noteRepository.existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(namespace, municipalityId, errandId, attachmentId)) {
			throw Problem.valueOf(CONFLICT, ATTACHMENT_OF_A_NOTE.formatted(attachmentId, errandId));
		}
	}
}
