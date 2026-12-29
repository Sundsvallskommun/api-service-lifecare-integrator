package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.Optional;
import org.springframework.data.domain.Page;
import se.sundsvall.dept44.models.api.paging.PagingMetaData;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogEntry;
import se.sundsvall.lifecareintegrator.api.model.accesslog.PagedAccessLogResponse;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessAction;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

public final class AccessLogMapper {

	private AccessLogMapper() {}

	public static AccessLogEntity toAccessLogEntity(final String municipalityId, final AccessAction action, final AccessedObject object,
		final String callingSystem, final Identifier sentBy, final String reference) {
		return AccessLogEntity.create()
			.withMunicipalityId(municipalityId)
			.withAction(action)
			.withSource(object.source())
			.withObjectType(object.type())
			.withObjectId(object.objectId())
			.withPartyId(object.partyId())
			.withServiceId(object.serviceId())
			.withView(object.view())
			.withClientId(callingSystem)
			.withSentBy(sentBy.getValue())
			.withSentByType(sentBy.getTypeString())
			.withReference(reference);
	}

	public static PagedAccessLogResponse toPagedAccessLogResponse(final Page<AccessLogEntity> page) {
		return new PagedAccessLogResponse(page.map(AccessLogMapper::toAccessLogEntry).getContent(), toPagingMetaData(page));
	}

	/** Reading by object leaves the references out, since they belong to the systems that sent them. */
	public static PagedAccessLogResponse toPagedAccessLogResponseWithoutReferences(final Page<AccessLogEntity> page) {
		return new PagedAccessLogResponse(page.map(entity -> toAccessLogEntry(entity).withReference(null)).getContent(), toPagingMetaData(page));
	}

	private static PagingMetaData toPagingMetaData(final Page<AccessLogEntity> page) {
		return PagingMetaData.create()
			.withPage(page.getNumber() + 1)
			.withLimit(page.getSize())
			.withCount(page.getNumberOfElements())
			.withTotalPages(page.getTotalPages())
			.withTotalRecords(page.getTotalElements());
	}

	static AccessLogEntry toAccessLogEntry(final AccessLogEntity entity) {
		return AccessLogEntry.create()
			.withCreated(entity.getCreated())
			.withAction(entity.getAction().name())
			.withSource(entity.getSource().name())
			.withObjectType(entity.getObjectType().name())
			.withObjectId(entity.getObjectId())
			.withPartyId(entity.getPartyId())
			.withServiceId(entity.getServiceId())
			.withView(Optional.ofNullable(entity.getView()).map(Enum::name).orElse(null))
			.withClientId(entity.getClientId())
			.withUser(entity.getSentBy())
			.withUserType(entity.getSentByType())
			.withReference(entity.getReference());
	}
}
