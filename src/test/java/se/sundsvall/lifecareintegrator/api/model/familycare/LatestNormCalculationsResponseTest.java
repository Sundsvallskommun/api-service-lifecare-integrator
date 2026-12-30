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

class LatestNormCalculationsResponseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(LatestNormCalculationsResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var calculations = List.of(LatestNormCalculation.create());

		// Act
		final var result = LatestNormCalculationsResponse.create()
			.withCalculations(calculations);

		// Assert
		assertThat(result.getCalculations()).isEqualTo(calculations);
		assertThat(result).hasNoNullFieldsOrProperties();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(LatestNormCalculationsResponse.create()).hasAllNullFieldsOrProperties();
	}
}
