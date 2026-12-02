package se.sundsvall.lifecareintegrator.integration.db;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace.NONE;
import static org.springframework.data.domain.Sort.Direction.DESC;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@ActiveProfiles("junit")
class AccessLogRepositoryTest {

	private static final PageRequest NEWEST_FIRST = PageRequest.of(0, 10, DESC, "created");

	@Autowired
	private AccessLogRepository repository;

	@BeforeEach
	void setup() {
		repository.deleteAll();
		repository.saveAllAndFlush(List.of(
			createEntity("2281", DECISION, "42", "joe01doe", "ERRAND-1"),
			createEntity("2281", DECISION, "42", "ann02doe", "errand-1"),
			createEntity("2281", PERSON, "42", "JOE01DOE", null),
			createEntity("2262", DECISION, "42", "joe01doe", "ERRAND-1")));
	}

	@Test
	void findByObjectStaysWithinTheMunicipalityAndType() {
		final var result = repository.findByMunicipalityIdAndSourceAndObjectTypeAndObjectId("2281", FAMILY_CARE, DECISION, "42", NEWEST_FIRST);

		assertThat(result.getContent()).extracting(AccessLogEntity::getSentBy).containsExactlyInAnyOrder("joe01doe", "ann02doe");
	}

	@Test
	void findByReferenceMatchesTheExactReference() {
		final var result = repository.findByMunicipalityIdAndReference("2281", "ERRAND-1", NEWEST_FIRST);

		assertThat(result.getContent()).extracting(AccessLogEntity::getSentBy).containsExactly("joe01doe");
	}

	@Test
	void findByUserIgnoresCase() {
		final var result = repository.findByMunicipalityIdAndSentBy("2281", "Joe01Doe", NEWEST_FIRST);

		assertThat(result.getContent()).extracting(AccessLogEntity::getObjectType).containsExactlyInAnyOrder(DECISION, PERSON);
	}

	@Test
	void saveSetsIdAndCreated() {
		assertThat(repository.findAll()).allSatisfy(entity -> {
			assertThat(entity.getId()).isNotBlank();
			assertThat(entity.getCreated()).isNotNull();
		});
	}

	private static AccessLogEntity createEntity(final String municipalityId, final AccessObjectType type, final String objectId, final String sentBy, final String reference) {
		return AccessLogEntity.create()
			.withMunicipalityId(municipalityId)
			.withAction(READ)
			.withSource(FAMILY_CARE)
			.withObjectType(type)
			.withObjectId(objectId)
			.withClientId("caremanagement")
			.withSentBy(sentBy)
			.withSentByType("adAccount")
			.withReference(reference);
	}
}
