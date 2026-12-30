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

class PaymentConcernMonthTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentConcernMonth.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var month = "value";
		final var label = "value";

		// Act
		final var result = PaymentConcernMonth.create()
			.withMonth(month)
			.withLabel(label);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getMonth()).isEqualTo(month);
		assertThat(result.getLabel()).isEqualTo(label);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentConcernMonth.create()).hasAllNullFieldsOrProperties();
	}
}
