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

class NormCalculationSummaryTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationSummary.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var income = BigDecimal.TEN;
		final var jobStimulus = BigDecimal.TEN;
		final var jobStimulusDeduction = BigDecimal.TEN;
		final var norm = BigDecimal.TEN;
		final var familyCost = BigDecimal.TEN;
		final var commonHouseholdCost = BigDecimal.TEN;
		final var expenses = BigDecimal.TEN;
		final var sum = BigDecimal.TEN;
		final var specialExpenses = BigDecimal.TEN;
		final var balance = BigDecimal.TEN;

		// Act
		final var result = NormCalculationSummary.create()
			.withIncome(income)
			.withJobStimulus(jobStimulus)
			.withJobStimulusDeduction(jobStimulusDeduction)
			.withNorm(norm)
			.withFamilyCost(familyCost)
			.withCommonHouseholdCost(commonHouseholdCost)
			.withExpenses(expenses)
			.withSum(sum)
			.withSpecialExpenses(specialExpenses)
			.withResult(balance);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getIncome()).isEqualTo(income);
		assertThat(result.getJobStimulus()).isEqualTo(jobStimulus);
		assertThat(result.getJobStimulusDeduction()).isEqualTo(jobStimulusDeduction);
		assertThat(result.getNorm()).isEqualTo(norm);
		assertThat(result.getFamilyCost()).isEqualTo(familyCost);
		assertThat(result.getCommonHouseholdCost()).isEqualTo(commonHouseholdCost);
		assertThat(result.getExpenses()).isEqualTo(expenses);
		assertThat(result.getSum()).isEqualTo(sum);
		assertThat(result.getSpecialExpenses()).isEqualTo(specialExpenses);
		assertThat(result.getResult()).isEqualTo(balance);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationSummary.create()).hasAllNullFieldsOrProperties();
	}
}
