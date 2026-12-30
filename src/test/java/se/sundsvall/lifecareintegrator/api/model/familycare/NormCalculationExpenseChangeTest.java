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

class NormCalculationExpenseChangeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationExpenseChange.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var action = "value";
		final var rowId = "value";
		final var special = true;
		final var typeId = 7;
		final var appliedAmount = BigDecimal.TEN;
		final var approvedAmount = BigDecimal.TEN;
		final var note = "value";

		// Act
		final var result = NormCalculationExpenseChange.create()
			.withAction(action)
			.withRowId(rowId)
			.withSpecial(special)
			.withTypeId(typeId)
			.withAppliedAmount(appliedAmount)
			.withApprovedAmount(approvedAmount)
			.withNote(note);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getAction()).isEqualTo(action);
		assertThat(result.getRowId()).isEqualTo(rowId);
		assertThat(result.getSpecial()).isEqualTo(special);
		assertThat(result.getTypeId()).isEqualTo(typeId);
		assertThat(result.getAppliedAmount()).isEqualTo(appliedAmount);
		assertThat(result.getApprovedAmount()).isEqualTo(approvedAmount);
		assertThat(result.getNote()).isEqualTo(note);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationExpenseChange.create()).hasAllNullFieldsOrProperties();
	}
}
