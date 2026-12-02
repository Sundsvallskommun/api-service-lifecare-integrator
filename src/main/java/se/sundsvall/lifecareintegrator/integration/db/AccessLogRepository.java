package se.sundsvall.lifecareintegrator.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;

@CircuitBreaker(name = "accessLogRepository")
public interface AccessLogRepository extends JpaRepository<AccessLogEntity, String> {

	Page<AccessLogEntity> findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(String municipalityId, AccessSource source, AccessObjectType objectType, String objectId, Pageable pageable);

	Page<AccessLogEntity> findByMunicipalityIdAndReference(String municipalityId, String reference, Pageable pageable);

	Page<AccessLogEntity> findByMunicipalityIdAndSentBy(String municipalityId, String sentBy, Pageable pageable);
}
