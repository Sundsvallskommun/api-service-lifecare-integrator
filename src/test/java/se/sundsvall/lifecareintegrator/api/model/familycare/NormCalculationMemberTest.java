package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class NormCalculationMemberTest {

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
		final var partyId = "value";
		final var included = true;
		final var days = 7;
		final var normRowName = "value";
		final var amount = BigDecimal.TEN;

		// Act
		final var result = NormCalculationMember.create()
			.withPartyId(partyId)
			.withIncluded(included)
			.withDays(days)
			.withNormRowName(normRowName)
			.withAmount(amount);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getIncluded()).isEqualTo(included);
		assertThat(result.getDays()).isEqualTo(days);
		assertThat(result.getNormRowName()).isEqualTo(normRowName);
		assertThat(result.getAmount()).isEqualTo(amount);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationMember.create()).hasAllNullFieldsOrProperties();
	}
}
