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

class PaymentPostingTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentPosting.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var purpose = 1;
		final var text = "value";

		// Act
		final var result = PaymentPosting.create()
			.withPurpose(purpose)
			.withText(text);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPurpose()).isEqualTo(purpose);
		assertThat(result.getText()).isEqualTo(text);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentPosting.create()).hasAllNullFieldsOrProperties();
	}
}
