package se.sundsvall.lifecareintegrator.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.accesslog.PagedAccessLogResponse;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessAction;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;

import static org.springframework.data.domain.Sort.Direction.DESC;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessLogMapper.toAccessLogEntity;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessLogMapper.toPagedAccessLogResponse;

/**
 * Writes and reads the log of who accessed which Lifecare object. A read is not answered unless its rows are written;
 * a write stands even when its row cannot be written.
 */
@Service
public class AccessLogService {

	private static final Logger LOG = LoggerFactory.getLogger(AccessLogService.class);
	private static final String READ_NOT_LOGGED = "The access could not be logged, so the answer is withheld";

	private final AccessLogRepository repository;

	public AccessLogService(final AccessLogRepository repository) {
		this.repository = repository;
	}

	public void logReads(final String municipalityId, final List<AccessedObject> objects) {
		if (objects.isEmpty()) {
			return;
		}

		final var caller = Caller.current();
		final var entities = objects.stream()
			.map(object -> toAccessLogEntity(municipalityId, READ, object, caller))
			.toList();
		try {
			repository.saveAll(entities);
		} catch (final RuntimeException e) {
			LOG.error("Could not log {} reads by {} with reference {}", entities.size(), caller.clientId(), caller.reference(), e);
			throw Problem.valueOf(SERVICE_UNAVAILABLE, READ_NOT_LOGGED);
		}
	}

	public void logWrite(final String municipalityId, final AccessAction action, final AccessedObject object) {
		final var caller = Caller.current();
		try {
			repository.save(toAccessLogEntity(municipalityId, action, object, caller));
		} catch (final RuntimeException e) {
			LOG.error("Could not log {} of {} {} {} by {} with reference {}",
				action, object.source(), object.type(), object.objectId(), caller.clientId(), caller.reference(), e);
		}
	}

	public PagedAccessLogResponse getByObject(final String municipalityId, final String source, final String objectType, final String objectId, final int page, final int limit) {
		final var response = toPagedAccessLogResponse(repository.findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(
			municipalityId, AccessSource.valueOf(source), AccessObjectType.valueOf(objectType), objectId, toPageable(page, limit)));
		response.accessLogEntries().forEach(entry -> entry.setReference(null));
		return response;
	}

	public PagedAccessLogResponse getByReference(final String municipalityId, final String reference, final int page, final int limit) {
		return toPagedAccessLogResponse(repository.findByMunicipalityIdAndReference(municipalityId, reference, toPageable(page, limit)));
	}

	public PagedAccessLogResponse getByUser(final String municipalityId, final String user, final int page, final int limit) {
		return toPagedAccessLogResponse(repository.findByMunicipalityIdAndSentBy(municipalityId, user, toPageable(page, limit)));
	}

	private static Pageable toPageable(final int page, final int limit) {
		return PageRequest.of(page - 1, limit, DESC, "created");
	}
}
