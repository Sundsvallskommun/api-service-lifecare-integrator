package se.sundsvall.lifecareintegrator.integration.db;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;

/**
 * Writing the log and reading it have a breaker each, so failing reads of the log never stop the Lifecare reads it
 * logs. A new read method needs {@code accessLogReadRepository}; one without it falls back to the write breaker.
 */
@CircuitBreaker(name = "accessLogRepository")
public interface AccessLogRepository extends JpaRepository<AccessLogEntity, String> {

	// Declared again here: a breaker on the interface reaches only the methods declared on it, not the inherited ones
	@Override
	@CircuitBreaker(name = "accessLogRepository")
	<S extends AccessLogEntity> S save(S entity);

	@Override
	@CircuitBreaker(name = "accessLogRepository")
	<S extends AccessLogEntity> List<S> saveAll(Iterable<S> entities);

	@CircuitBreaker(name = "accessLogReadRepository")
	Page<AccessLogEntity> findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(String municipalityId, AccessSource source, AccessObjectType objectType, String objectId, Pageable pageable);

	@CircuitBreaker(name = "accessLogReadRepository")
	Page<AccessLogEntity> findByMunicipalityIdAndReference(String municipalityId, String reference, Pageable pageable);

	@CircuitBreaker(name = "accessLogReadRepository")
	Page<AccessLogEntity> findByMunicipalityIdAndSentBy(String municipalityId, String sentBy, Pageable pageable);
}
