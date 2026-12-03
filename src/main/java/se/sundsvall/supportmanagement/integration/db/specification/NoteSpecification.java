package se.sundsvall.supportmanagement.integration.db.specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.jpa.domain.Specification;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;

import static java.util.Optional.ofNullable;

public interface NoteSpecification {

	/**
	 * The notes of an errand, narrowed to a role, a party and a category where those are sent in.
	 *
	 * @param  namespace      namespace the notes belong to.
	 * @param  municipalityId id of the municipality the notes belong to.
	 * @param  errandId       id of the errand the notes belong to.
	 * @param  role           the role of the author, or {@code null} for every role.
	 * @param  partyId        the party the notes are about, or {@code null} for every party.
	 * @param  category       the category, or {@code null} for every category.
	 * @return                the specification.
	 */
	static Specification<NoteEntity> ofErrand(final String namespace, final String municipalityId, final String errandId, final String role, final String partyId, final String category) {
		return (root, _, builder) -> {
			final var predicates = new ArrayList<Predicate>();
			predicates.add(builder.equal(root.get("namespace"), namespace));
			predicates.add(builder.equal(root.get("municipalityId"), municipalityId));
			predicates.add(builder.equal(root.get("errandEntity").get("id"), errandId));
			ofNullable(role).ifPresent(value -> predicates.add(builder.equal(root.get("role"), value)));
			ofNullable(partyId).ifPresent(value -> predicates.add(builder.equal(root.get("partyId"), value)));
			ofNullable(category).ifPresent(value -> predicates.add(builder.equal(root.get("category"), value)));
			return builder.and(predicates.toArray(Predicate[]::new));
		};
	}
}
