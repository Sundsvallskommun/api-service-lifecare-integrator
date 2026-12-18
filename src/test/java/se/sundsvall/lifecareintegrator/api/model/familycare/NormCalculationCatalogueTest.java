package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.util.List;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class NormCalculationCatalogueTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationCatalogue.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var norms = List.of(NormCalculationCatalogueEntry.create());
		final var normRows = List.of(NormCalculationCatalogueEntry.create());
		final var incomeTypes = List.of(NormCalculationCatalogueEntry.create());
		final var expenseTypes = List.of(NormCalculationCatalogueEntry.create());
		final var specialExpenseTypes = List.of(NormCalculationCatalogueEntry.create());

		// Act
		final var result = NormCalculationCatalogue.create()
			.withNorms(norms)
			.withNormRows(normRows)
			.withIncomeTypes(incomeTypes)
			.withExpenseTypes(expenseTypes)
			.withSpecialExpenseTypes(specialExpenseTypes);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getNorms()).isEqualTo(norms);
		assertThat(result.getNormRows()).isEqualTo(normRows);
		assertThat(result.getIncomeTypes()).isEqualTo(incomeTypes);
		assertThat(result.getExpenseTypes()).isEqualTo(expenseTypes);
		assertThat(result.getSpecialExpenseTypes()).isEqualTo(specialExpenseTypes);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationCatalogue.create()).hasAllNullFieldsOrProperties();
	}
}
