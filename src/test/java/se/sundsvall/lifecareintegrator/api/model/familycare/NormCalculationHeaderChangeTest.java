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

class NormCalculationHeaderChangeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationHeaderChange.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var normId = 7;
		final var customHouseholdSize = true;
		final var householdSize = 7;

		// Act
		final var result = NormCalculationHeaderChange.create()
			.withNormId(normId)
			.withCustomHouseholdSize(customHouseholdSize)
			.withHouseholdSize(householdSize);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getNormId()).isEqualTo(normId);
		assertThat(result.getCustomHouseholdSize()).isEqualTo(customHouseholdSize);
		assertThat(result.getHouseholdSize()).isEqualTo(householdSize);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationHeaderChange.create()).hasAllNullFieldsOrProperties();
	}
}
