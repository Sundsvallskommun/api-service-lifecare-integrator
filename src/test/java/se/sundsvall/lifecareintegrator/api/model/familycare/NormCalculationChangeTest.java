package se.sundsvall.lifecareintegrator.api.model.familycare;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class NormCalculationChangeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationChange.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var header = NormCalculationHeaderChange.create();
		final var income = NormCalculationIncomeChange.create();
		final var expense = NormCalculationExpenseChange.create();
		final var member = NormCalculationMemberChange.create();
		final var finalize = true;

		// Act
		final var result = NormCalculationChange.create()
			.withHeader(header)
			.withIncome(income)
			.withExpense(expense)
			.withMember(member)
			.withFinalize(finalize);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getHeader()).isEqualTo(header);
		assertThat(result.getIncome()).isEqualTo(income);
		assertThat(result.getExpense()).isEqualTo(expense);
		assertThat(result.getMember()).isEqualTo(member);
		assertThat(result.getFinalize()).isEqualTo(finalize);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationChange.create()).hasAllNullFieldsOrProperties();
	}
}
