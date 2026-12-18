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

class NormCalculationExpenseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationExpense.class, allOf(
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
		final var typeId = 7;
		final var typeName = "value";
		final var appliedAmount = BigDecimal.TEN;
		final var approvedAmount = BigDecimal.TEN;
		final var note = "value";

		// Act
		final var result = NormCalculationExpense.create()
			.withRowId(rowId)
			.withTypeId(typeId)
			.withTypeName(typeName)
			.withAppliedAmount(appliedAmount)
			.withApprovedAmount(approvedAmount)
			.withNote(note);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getRowId()).isEqualTo(rowId);
		assertThat(result.getTypeId()).isEqualTo(typeId);
		assertThat(result.getTypeName()).isEqualTo(typeName);
		assertThat(result.getAppliedAmount()).isEqualTo(appliedAmount);
		assertThat(result.getApprovedAmount()).isEqualTo(approvedAmount);
		assertThat(result.getNote()).isEqualTo(note);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationExpense.create()).hasAllNullFieldsOrProperties();
	}
}
