package se.sundsvall.lifecareintegrator.api.model.familycare;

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

class CreateNormCalculationRequestTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(CreateNormCalculationRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var normName = "value";
		final var fromDate = LocalDate.of(2026, 5, 1);
		final var toDate = LocalDate.of(2026, 5, 1);
		final var customHouseholdSize = true;
		final var householdSize = 7;
		final var members = List.of(NormCalculationMemberRequest.create());
		final var incomes = List.of(NormCalculationIncomeRequest.create());
		final var expenses = List.of(NormCalculationExpenseRequest.create());
		final var specialExpenses = List.of(NormCalculationExpenseRequest.create());
		final var finalize = true;

		// Act
		final var result = CreateNormCalculationRequest.create()
			.withNormName(normName)
			.withFromDate(fromDate)
			.withToDate(toDate)
			.withCustomHouseholdSize(customHouseholdSize)
			.withHouseholdSize(householdSize)
			.withMembers(members)
			.withIncomes(incomes)
			.withExpenses(expenses)
			.withSpecialExpenses(specialExpenses)
			.withFinalize(finalize);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getNormName()).isEqualTo(normName);
		assertThat(result.getFromDate()).isEqualTo(fromDate);
		assertThat(result.getToDate()).isEqualTo(toDate);
		assertThat(result.getCustomHouseholdSize()).isEqualTo(customHouseholdSize);
		assertThat(result.getHouseholdSize()).isEqualTo(householdSize);
		assertThat(result.getMembers()).isEqualTo(members);
		assertThat(result.getIncomes()).isEqualTo(incomes);
		assertThat(result.getExpenses()).isEqualTo(expenses);
		assertThat(result.getSpecialExpenses()).isEqualTo(specialExpenses);
		assertThat(result.getFinalize()).isEqualTo(finalize);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(CreateNormCalculationRequest.create()).hasAllNullFieldsOrProperties();
	}
}
