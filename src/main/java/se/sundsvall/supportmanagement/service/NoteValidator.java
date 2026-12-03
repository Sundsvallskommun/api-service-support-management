package se.sundsvall.supportmanagement.service;

import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.supportmanagement.integration.db.NoteCategoryRepository;

import static java.util.Optional.ofNullable;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

/**
 * Upholds the rules of a note that depend on the metadata of the namespace.
 */
@Component
public class NoteValidator {

	private static final String BAD_CATEGORY = "'%s' is not a valid note category for namespace '%s' and municipality with id '%s'";

	private final NoteCategoryRepository noteCategoryRepository;

	NoteValidator(final NoteCategoryRepository noteCategoryRepository) {
		this.noteCategoryRepository = noteCategoryRepository;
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
}
