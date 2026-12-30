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

class PayeeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(Payee.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var id = 1;
		final var label = "value";
		final var name = "value";
		final var paymentMethodCode = 1;
		final var paymentMethod = "value";
		final var clearing = "value";
		final var accountNumber = "value";
		final var streetAddress = "value";
		final var careOfAddress = "value";
		final var postalCode = "value";
		final var postalAddress = "value";

		// Act
		final var result = Payee.create()
			.withId(id)
			.withLabel(label)
			.withName(name)
			.withPaymentMethodCode(paymentMethodCode)
			.withPaymentMethod(paymentMethod)
			.withClearing(clearing)
			.withAccountNumber(accountNumber)
			.withStreetAddress(streetAddress)
			.withCareOfAddress(careOfAddress)
			.withPostalCode(postalCode)
			.withPostalAddress(postalAddress);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getLabel()).isEqualTo(label);
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getPaymentMethodCode()).isEqualTo(paymentMethodCode);
		assertThat(result.getPaymentMethod()).isEqualTo(paymentMethod);
		assertThat(result.getClearing()).isEqualTo(clearing);
		assertThat(result.getAccountNumber()).isEqualTo(accountNumber);
		assertThat(result.getStreetAddress()).isEqualTo(streetAddress);
		assertThat(result.getCareOfAddress()).isEqualTo(careOfAddress);
		assertThat(result.getPostalCode()).isEqualTo(postalCode);
		assertThat(result.getPostalAddress()).isEqualTo(postalAddress);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(Payee.create()).hasAllNullFieldsOrProperties();
	}
}
