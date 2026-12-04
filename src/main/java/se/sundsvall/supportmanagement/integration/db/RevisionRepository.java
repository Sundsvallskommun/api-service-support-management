package se.sundsvall.supportmanagement.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import se.sundsvall.supportmanagement.integration.db.model.IdProjection;
import se.sundsvall.supportmanagement.integration.db.model.RevisionEntity;

@CircuitBreaker(name = "revisionRepository")
public interface RevisionRepository extends JpaRepository<RevisionEntity, String> {

	/**
	 * Find the revision matching provided entityId and version.
	 *
	 * @param  entityId the id of the errand or note to fetch the revision of.
	 * @param  version  the version to fetch.
	 * @return          an optional entity that matches the provided parameters.
	 */
	Optional<RevisionEntity> findByNamespaceAndMunicipalityIdAndEntityIdAndVersion(String namespace, String municipalityId, String entityId, int version);

	/**
	 * Find the last revision by entityId.
	 *
	 * @param  entityId the id of the errand or note to find the last revision of.
	 * @return          an optional entity that matches the provided parameters (i.e. last created revision for an entity).
	 */
	Optional<RevisionEntity> findFirstByNamespaceAndMunicipalityIdAndEntityIdOrderByVersionDesc(String namespace, String municipalityId, String entityId);

	/**
	 * Find all revisions of an errand or a note, oldest first.
	 *
	 * @param  entityId the id of the errand or note to find all revisions of.
	 * @return          a list of RevisionEntity objects.
	 */
	List<RevisionEntity> findAllByNamespaceAndMunicipalityIdAndEntityIdOrderByVersion(String namespace, String municipalityId, String entityId);

	/**
	 * Find the ids of every revision of an errand or a note.
	 * <p>
	 * Only the ids are read, not the full serialized snapshot that every revision holds.
	 *
	 * @param  namespace      namespace of the errand or note.
	 * @param  municipalityId id of the municipality of the errand or note.
	 * @param  entityId       id of the errand or note.
	 * @return                the ids of every revision of the errand or note.
	 */
	List<IdProjection> findIdsByNamespaceAndMunicipalityIdAndEntityId(String namespace, String municipalityId, String entityId);

	/**
	 * Find the ids of every revision of the given entities, such as the notes of an errand.
	 * <p>
	 * Only the ids are read, not the serialized snapshots.
	 *
	 * @param  namespace      namespace of the entities.
	 * @param  municipalityId id of the municipality of the entities.
	 * @param  entityIds      ids of the entities.
	 * @return                the ids of every revision of the entities.
	 */
	List<IdProjection> findIdsByNamespaceAndMunicipalityIdAndEntityIdIn(String namespace, String municipalityId, Collection<String> entityIds);
}
