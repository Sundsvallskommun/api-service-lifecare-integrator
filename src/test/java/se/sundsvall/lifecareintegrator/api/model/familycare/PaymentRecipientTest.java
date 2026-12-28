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

class PaymentRecipientTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentRecipient.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var name = "value";
		final var careOf = "value";
		final var address = "value";
		final var zipCode = "value";
		final var city = "value";

		// Act
		final var result = PaymentRecipient.create()
			.withName(name)
			.withCareOf(careOf)
			.withAddress(address)
			.withZipCode(zipCode)
			.withCity(city);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getCareOf()).isEqualTo(careOf);
		assertThat(result.getAddress()).isEqualTo(address);
		assertThat(result.getZipCode()).isEqualTo(zipCode);
		assertThat(result.getCity()).isEqualTo(city);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentRecipient.create()).hasAllNullFieldsOrProperties();
	}
}
