package se.sundsvall.lifecareintegrator.service.mapper;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;

class AccessLogMapperTest {

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";

	@Test
	void toAccessLogEntity() {
		final var object = new AccessedObject(FAMILY_CARE, SERVICE, "42", PARTY_ID, "42", HOUSEHOLD);
		final var sentBy = Identifier.create().withValue("joe01doe").withTypeString("adAccount");

		final var result = AccessLogMapper.toAccessLogEntity("2281", READ, object, "caremanagement", sentBy, "ERRAND-42");

		assertThat(result).usingRecursiveComparison().isEqualTo(AccessLogEntity.create()
			.withMunicipalityId("2281")
			.withAction(READ)
			.withSource(FAMILY_CARE)
			.withObjectType(SERVICE)
			.withObjectId("42")
			.withPartyId(PARTY_ID)
			.withServiceId("42")
			.withView(HOUSEHOLD)
			.withClientId("caremanagement")
			.withSentBy("joe01doe")
			.withSentByType("adAccount")
			.withReference("ERRAND-42"));
	}

	@Test
	void toPagedAccessLogResponse() {
		final var created = OffsetDateTime.now();
		final var entity = AccessLogEntity.create()
			.withCreated(created)
			.withAction(READ)
			.withSource(FAMILY_CARE)
			.withObjectType(SERVICE)
			.withObjectId("42")
			.withServiceId("42")
			.withView(HOUSEHOLD)
			.withClientId("caremanagement")
			.withSentBy("joe01doe")
			.withSentByType("adAccount");

		final var result = AccessLogMapper.toPagedAccessLogResponse(new PageImpl<>(List.of(entity), PageRequest.of(0, 15), 16));

		assertThat(result.accessLogEntries()).singleElement().satisfies(entry -> {
			assertThat(entry.getCreated()).isEqualTo(created);
			assertThat(entry.getAction()).isEqualTo("READ");
			assertThat(entry.getSource()).isEqualTo("FAMILY_CARE");
			assertThat(entry.getObjectType()).isEqualTo("SERVICE");
			assertThat(entry.getObjectId()).isEqualTo("42");
			assertThat(entry.getPartyId()).isNull();
			assertThat(entry.getServiceId()).isEqualTo("42");
			assertThat(entry.getView()).isEqualTo("HOUSEHOLD");
			assertThat(entry.getClientId()).isEqualTo("caremanagement");
			assertThat(entry.getUser()).isEqualTo("joe01doe");
			assertThat(entry.getUserType()).isEqualTo("adAccount");
			assertThat(entry.getReference()).isNull();
		});
		assertThat(result.metaData().getPage()).isEqualTo(1);
		assertThat(result.metaData().getLimit()).isEqualTo(15);
		assertThat(result.metaData().getCount()).isEqualTo(1);
		assertThat(result.metaData().getTotalPages()).isEqualTo(2);
		assertThat(result.metaData().getTotalRecords()).isEqualTo(16);
	}

	@Test
	void toPagedAccessLogResponseWithoutView() {
		final var entity = AccessLogEntity.create().withAction(READ).withSource(FAMILY_CARE).withObjectType(SERVICE);

		final var result = AccessLogMapper.toPagedAccessLogResponse(new PageImpl<>(List.of(entity)));

		assertThat(result.accessLogEntries().getFirst().getView()).isNull();
	}

	@Test
	void toPagedAccessLogResponseWithoutReferences() {
		final var entity = AccessLogEntity.create().withAction(READ).withSource(FAMILY_CARE).withObjectType(SERVICE).withReference("ERRAND-42");

		final var result = AccessLogMapper.toPagedAccessLogResponseWithoutReferences(new PageImpl<>(List.of(entity)));

		assertThat(result.accessLogEntries()).singleElement().satisfies(entry -> {
			assertThat(entry.getObjectType()).isEqualTo("SERVICE");
			assertThat(entry.getReference()).isNull();
		});
		assertThat(result.metaData().getCount()).isEqualTo(1);
	}
}
