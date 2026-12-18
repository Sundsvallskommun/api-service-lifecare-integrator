package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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

class NormCalculationTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculation.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var calculationId = 7;
		final var serviceId = 7;
		final var normId = 7;
		final var normName = "value";
		final var date = LocalDate.of(2026, 5, 1);
		final var startDate = LocalDate.of(2026, 5, 1);
		final var endDate = LocalDate.of(2026, 5, 1);
		final var finalized = true;
		final var updated = "value";
		final var customHouseholdSize = true;
		final var householdSize = 7;
		final var applicantJobStimulus = true;
		final var coApplicantJobStimulus = true;
		final var amountForHouseholdSize = BigDecimal.TEN;
		final var commonHouseholdCost = BigDecimal.valueOf(1015);
		final var incomeSum = BigDecimal.valueOf(5600);
		final var expenseSum = BigDecimal.valueOf(5000);
		final var specialExpenseSum = BigDecimal.valueOf(300);
		final var summary = NormCalculationSummary.create();
		final var members = List.of(NormCalculationMember.create());
		final var incomes = List.of(NormCalculationIncome.create());
		final var expenses = List.of(NormCalculationExpense.create());
		final var specialExpenses = List.of(NormCalculationExpense.create());
		final var catalogue = NormCalculationCatalogue.create();

		// Act
		final var result = NormCalculation.create()
			.withCalculationId(calculationId)
			.withServiceId(serviceId)
			.withNormId(normId)
			.withNormName(normName)
			.withDate(date)
			.withStartDate(startDate)
			.withEndDate(endDate)
			.withFinalized(finalized)
			.withUpdated(updated)
			.withCustomHouseholdSize(customHouseholdSize)
			.withHouseholdSize(householdSize)
			.withApplicantJobStimulus(applicantJobStimulus)
			.withCoApplicantJobStimulus(coApplicantJobStimulus)
			.withAmountForHouseholdSize(amountForHouseholdSize)
			.withCommonHouseholdCost(commonHouseholdCost)
			.withIncomeSum(incomeSum)
			.withExpenseSum(expenseSum)
			.withSpecialExpenseSum(specialExpenseSum)
			.withSummary(summary)
			.withMembers(members)
			.withIncomes(incomes)
			.withExpenses(expenses)
			.withSpecialExpenses(specialExpenses)
			.withCatalogue(catalogue);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getCalculationId()).isEqualTo(calculationId);
		assertThat(result.getServiceId()).isEqualTo(serviceId);
		assertThat(result.getNormId()).isEqualTo(normId);
		assertThat(result.getNormName()).isEqualTo(normName);
		assertThat(result.getDate()).isEqualTo(date);
		assertThat(result.getStartDate()).isEqualTo(startDate);
		assertThat(result.getEndDate()).isEqualTo(endDate);
		assertThat(result.getFinalized()).isEqualTo(finalized);
		assertThat(result.getUpdated()).isEqualTo(updated);
		assertThat(result.getCustomHouseholdSize()).isEqualTo(customHouseholdSize);
		assertThat(result.getHouseholdSize()).isEqualTo(householdSize);
		assertThat(result.getApplicantJobStimulus()).isEqualTo(applicantJobStimulus);
		assertThat(result.getCoApplicantJobStimulus()).isEqualTo(coApplicantJobStimulus);
		assertThat(result.getAmountForHouseholdSize()).isEqualTo(amountForHouseholdSize);
		assertThat(result.getCommonHouseholdCost()).isEqualTo(commonHouseholdCost);
		assertThat(result.getIncomeSum()).isEqualTo(incomeSum);
		assertThat(result.getExpenseSum()).isEqualTo(expenseSum);
		assertThat(result.getSpecialExpenseSum()).isEqualTo(specialExpenseSum);
		assertThat(result.getSummary()).isEqualTo(summary);
		assertThat(result.getMembers()).isEqualTo(members);
		assertThat(result.getIncomes()).isEqualTo(incomes);
		assertThat(result.getExpenses()).isEqualTo(expenses);
		assertThat(result.getSpecialExpenses()).isEqualTo(specialExpenses);
		assertThat(result.getCatalogue()).isEqualTo(catalogue);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculation.create()).hasAllNullFieldsOrProperties();
	}
}
