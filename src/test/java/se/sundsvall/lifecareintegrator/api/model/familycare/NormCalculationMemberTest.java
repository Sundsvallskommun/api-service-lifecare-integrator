package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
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

class NormCalculationMemberTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationMember.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var rowId = "value";
		final var partyId = "value";
		final var name = "value";
		final var role = "value";
		final var included = true;
		final var days = 7;
		final var normRowId = 7;
		final var normRowName = "value";
		final var amount = BigDecimal.TEN;
		final var deviationFromDate = LocalDate.of(2026, 5, 1);
		final var deviationToDate = LocalDate.of(2026, 5, 1);

		// Act
		final var result = NormCalculationMember.create()
			.withRowId(rowId)
			.withPartyId(partyId)
			.withName(name)
			.withRole(role)
			.withIncluded(included)
			.withDays(days)
			.withNormRowId(normRowId)
			.withNormRowName(normRowName)
			.withAmount(amount)
			.withDeviationFromDate(deviationFromDate)
			.withDeviationToDate(deviationToDate);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getRowId()).isEqualTo(rowId);
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getRole()).isEqualTo(role);
		assertThat(result.getIncluded()).isEqualTo(included);
		assertThat(result.getDays()).isEqualTo(days);
		assertThat(result.getNormRowId()).isEqualTo(normRowId);
		assertThat(result.getNormRowName()).isEqualTo(normRowName);
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getDeviationFromDate()).isEqualTo(deviationFromDate);
		assertThat(result.getDeviationToDate()).isEqualTo(deviationToDate);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationMember.create()).hasAllNullFieldsOrProperties();
	}
}
