package se.sundsvall.lifecareintegrator.integration.db.model;

import java.time.OffsetDateTime;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static com.google.code.beanmatchers.BeanMatchers.registerValueGenerator;
import static java.time.temporal.ChronoUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.CoreMatchers.allOf;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;

class AccessLogEntityTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> OffsetDateTime.now().plusDays(new Random().nextInt()), OffsetDateTime.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(AccessLogEntity.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var id = "4c7d1f5e-0d4b-4f2e-9a49-1d1a2c3b4d5e";
		final var created = OffsetDateTime.now();
		final var municipalityId = "2281";
		final var objectId = "42";
		final var partyId = "81471222-5798-11e9-ae24-57fa13b361e1";
		final var serviceId = "42";
		final var clientId = "caremanagement";
		final var sentBy = "joe01doe";
		final var sentByType = "adAccount";
		final var reference = "ERRAND-42";

		// Act
		final var result = AccessLogEntity.create()
			.withId(id)
			.withCreated(created)
			.withMunicipalityId(municipalityId)
			.withAction(READ)
			.withSource(FAMILY_CARE)
			.withObjectType(SERVICE)
			.withObjectId(objectId)
			.withPartyId(partyId)
			.withServiceId(serviceId)
			.withView(HOUSEHOLD)
			.withClientId(clientId)
			.withSentBy(sentBy)
			.withSentByType(sentByType)
			.withReference(reference);

		// Assert
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getCreated()).isEqualTo(created);
		assertThat(result.getMunicipalityId()).isEqualTo(municipalityId);
		assertThat(result.getAction()).isEqualTo(READ);
		assertThat(result.getSource()).isEqualTo(FAMILY_CARE);
		assertThat(result.getObjectType()).isEqualTo(SERVICE);
		assertThat(result.getObjectId()).isEqualTo(objectId);
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getServiceId()).isEqualTo(serviceId);
		assertThat(result.getView()).isEqualTo(HOUSEHOLD);
		assertThat(result.getClientId()).isEqualTo(clientId);
		assertThat(result.getSentBy()).isEqualTo(sentBy);
		assertThat(result.getSentByType()).isEqualTo(sentByType);
		assertThat(result.getReference()).isEqualTo(reference);
		assertThat(result).hasNoNullFieldsOrProperties();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(AccessLogEntity.create()).hasAllNullFieldsOrProperties();
		assertThat(new AccessLogEntity()).hasAllNullFieldsOrProperties();
	}

	@Test
	void onCreateSetsCreated() {
		final var entity = AccessLogEntity.create();

		entity.onCreate();

		assertThat(entity.getCreated()).isCloseTo(OffsetDateTime.now(), within(5, SECONDS));
	}
}
