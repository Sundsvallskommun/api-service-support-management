package se.sundsvall.supportmanagement.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import se.sundsvall.supportmanagement.integration.db.model.NoteCategoryEntity;

@Transactional
@CircuitBreaker(name = "noteCategoryRepository")
public interface NoteCategoryRepository extends JpaRepository<NoteCategoryEntity, String> {

	List<NoteCategoryEntity> findAllByNamespaceAndMunicipalityId(String namespace, String municipalityId, Sort sort);

	boolean existsByNamespaceAndMunicipalityIdAndName(String namespace, String municipalityId, String name);

	boolean existsByNamespaceAndMunicipalityIdAndNameAndIdNot(String namespace, String municipalityId, String name, String id);

	Optional<NoteCategoryEntity> findByIdAndNamespaceAndMunicipalityId(String id, String namespace, String municipalityId);
}
