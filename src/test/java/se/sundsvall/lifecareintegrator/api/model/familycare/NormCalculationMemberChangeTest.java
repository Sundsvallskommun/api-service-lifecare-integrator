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

class NormCalculationMemberChangeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationMemberChange.class, allOf(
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
		final var days = 7;
		final var normRowId = 7;

		// Act
		final var result = NormCalculationMemberChange.create()
			.withRowId(rowId)
			.withDays(days)
			.withNormRowId(normRowId);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getRowId()).isEqualTo(rowId);
		assertThat(result.getDays()).isEqualTo(days);
		assertThat(result.getNormRowId()).isEqualTo(normRowId);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationMemberChange.create()).hasAllNullFieldsOrProperties();
	}
}
