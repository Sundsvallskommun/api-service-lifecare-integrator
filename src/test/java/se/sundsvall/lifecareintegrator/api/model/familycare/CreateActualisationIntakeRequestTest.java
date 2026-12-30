package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.time.LocalDate;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class CreateActualisationIntakeRequestTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(CreateActualisationIntakeRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var partyId = "81471222-5798-11e9-ae24-57fa13b361e1";
		final var date = LocalDate.of(2026, 5, 1);
		final var typeName = "EK Nyansökan Digital Ekonomiskt bistånd";
		final var reasonName = "Ekonomiskt bistånd";
		final var fromWhoName = "Den enskilde";
		final var organisationName = "Ekonomiskt bistånd";

		// Act
		final var result = CreateActualisationIntakeRequest.create()
			.withPartyId(partyId)
			.withDate(date)
			.withTypeName(typeName)
			.withReasonName(reasonName)
			.withFromWhoName(fromWhoName)
			.withOrganisationName(organisationName)
			.withLinkExistingCases(true);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getDate()).isEqualTo(date);
		assertThat(result.getTypeName()).isEqualTo(typeName);
		assertThat(result.getReasonName()).isEqualTo(reasonName);
		assertThat(result.getFromWhoName()).isEqualTo(fromWhoName);
		assertThat(result.getOrganisationName()).isEqualTo(organisationName);
		assertThat(result.getLinkExistingCases()).isTrue();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(CreateActualisationIntakeRequest.create()).hasAllNullFieldsOrProperties();
	}
}
