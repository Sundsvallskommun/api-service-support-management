package se.sundsvall.supportmanagement.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import se.sundsvall.supportmanagement.integration.db.model.IdProjection;
import se.sundsvall.supportmanagement.integration.db.model.NoteEntity;

import static org.springframework.data.domain.Sort.Order.asc;
import static org.springframework.data.domain.Sort.Order.desc;

/**
 * Reads the notes of an errand through its errand.
 * <p>
 * Every lookup names the namespace, the municipality and the errand, so asking for a note of another errand finds
 * nothing. The notes of an errand are listed with a specification from
 * {@link se.sundsvall.supportmanagement.integration.db.specification.NoteSpecification}, in the order
 * {@link #NEWEST_FIRST}.
 */
@CircuitBreaker(name = "noteRepository")
public interface NoteRepository extends JpaRepository<NoteEntity, String>, JpaSpecificationExecutor<NoteEntity> {

	/** Newest first, and notes created at the same moment in the order of their ids. */
	Sort NEWEST_FIRST = Sort.by(desc("created"), asc("id"));

	Optional<NoteEntity> findByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(String namespace, String municipalityId, String errandId, String id);

	boolean existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndId(String namespace, String municipalityId, String errandId, String id);

	/**
	 * Tells whether any note of the errand links the attachment.
	 */
	boolean existsByNamespaceAndMunicipalityIdAndErrandEntityIdAndAttachmentsId(String namespace, String municipalityId, String errandId, String attachmentId);

	/**
	 * Find the ids of every note of an errand, without reading the notes.
	 */
	List<IdProjection> findIdsByNamespaceAndMunicipalityIdAndErrandEntityId(String namespace, String municipalityId, String errandId);
}
