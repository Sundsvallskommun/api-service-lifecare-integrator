package se.sundsvall.lifecareintegrator.service;

import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import se.sundsvall.dept44.models.api.paging.AbstractParameterPagingBase;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogObjectParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogReferenceParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogUserParameters;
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
import static se.sundsvall.lifecareintegrator.service.mapper.AccessLogMapper.toPagedAccessLogResponseWithoutReferences;

/**
 * Writes and reads the log of who accessed which Lifecare object. A read is not answered unless its rows are written;
 * a write stands even when its row cannot be written.
 */
@Service
public class AccessLogService {

	public static final String REFERENCE_HEADER = "X-Reference";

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

		final var callingSystem = CallingSystem.get();
		final var reference = getReference();
		final var entities = objects.stream()
			.distinct()
			.filter(object -> hasId(READ, object, callingSystem, reference))
			.map(object -> toAccessLogEntity(municipalityId, READ, object, callingSystem, Identifier.get(), reference))
			.toList();
		if (entities.isEmpty()) {
			return;
		}
		try {
			repository.saveAll(entities);
		} catch (final RuntimeException e) {
			LOG.error("Could not log {} reads by {} with reference {}", entities.size(), toLogText(callingSystem), toLogText(reference), e);
			throw Problem.valueOf(SERVICE_UNAVAILABLE, READ_NOT_LOGGED);
		}
	}

	public void logWrite(final String municipalityId, final AccessAction action, final AccessedObject object) {
		final var callingSystem = CallingSystem.get();
		final var reference = getReference();
		if (!hasId(action, object, callingSystem, reference)) {
			return;
		}
		try {
			repository.save(toAccessLogEntity(municipalityId, action, object, callingSystem, Identifier.get(), reference));
		} catch (final RuntimeException e) {
			LOG.error("Could not log {} of {} {} {} by {} with reference {}",
				action, object.source(), object.type(), object.objectId(), toLogText(callingSystem), toLogText(reference), e);
		}
	}

	public PagedAccessLogResponse getByObject(final String municipalityId, final AccessLogObjectParameters parameters) {
		return toPagedAccessLogResponseWithoutReferences(repository.findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(
			municipalityId, AccessSource.valueOf(parameters.getSource()), AccessObjectType.valueOf(parameters.getType()), parameters.getId(), toPageable(parameters)));
	}

	public PagedAccessLogResponse getByReference(final String municipalityId, final AccessLogReferenceParameters parameters) {
		return toPagedAccessLogResponse(repository.findByMunicipalityIdAndReference(municipalityId, parameters.getReference(), toPageable(parameters)));
	}

	public PagedAccessLogResponse getByUser(final String municipalityId, final AccessLogUserParameters parameters) {
		return toPagedAccessLogResponse(repository.findByMunicipalityIdAndSentBy(municipalityId, parameters.getUser(), toPageable(parameters)));
	}

	private static Pageable toPageable(final AbstractParameterPagingBase parameters) {
		return PageRequest.of(parameters.getPage() - 1, parameters.getLimit(), Sort.by(DESC, "created").and(Sort.by(DESC, "id")));
	}

	/** An object Lifecare gave no id cannot be logged; the call stands and the gap goes to the application log. */
	private static boolean hasId(final AccessAction action, final AccessedObject object, final String callingSystem, final String reference) {
		if (object.objectId() != null) {
			return true;
		}
		LOG.error("Could not log {} of {} {} by {} with reference {}: Lifecare answered without an id",
			action, object.source(), object.type(), toLogText(callingSystem), toLogText(reference));
		return false;
	}

	/** A value from the request with its line breaks removed, so it cannot start a forged line in the log. */
	private static String toLogText(final String value) {
		return Optional.ofNullable(value).map(text -> text.replaceAll("[\r\n]", "")).orElse(null);
	}

	/** The client's own reference for the call, or {@code null} when it sent none. */
	private static String getReference() {
		return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest().getHeader(REFERENCE_HEADER);
	}
}
