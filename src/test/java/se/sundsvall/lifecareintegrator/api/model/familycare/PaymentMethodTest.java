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

class PaymentMethodTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentMethod.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var code = 1;
		final var name = "value";
		final var localNumberEnabled = true;
		final var localNumberMandatory = true;

		// Act
		final var result = PaymentMethod.create()
			.withCode(code)
			.withName(name)
			.withLocalNumberEnabled(localNumberEnabled)
			.withLocalNumberMandatory(localNumberMandatory);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getCode()).isEqualTo(code);
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getLocalNumberEnabled()).isEqualTo(localNumberEnabled);
		assertThat(result.getLocalNumberMandatory()).isEqualTo(localNumberMandatory);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentMethod.create()).hasAllNullFieldsOrProperties();
	}
}
