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

class RegisteredPaymentTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(RegisteredPayment.class, allOf(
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
		final var payDate = "value";
		final var concernedMonth = "value";
		final var amount = BigDecimal.TEN;
		final var recipient = "value";
		final var paymentMethod = "value";
		final var cancelled = true;
		final var status = "value";

		// Act
		final var result = RegisteredPayment.create()
			.withId(id)
			.withPayDate(payDate)
			.withConcernedMonth(concernedMonth)
			.withAmount(amount)
			.withRecipient(recipient)
			.withPaymentMethod(paymentMethod)
			.withCancelled(cancelled)
			.withStatus(status);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getPayDate()).isEqualTo(payDate);
		assertThat(result.getConcernedMonth()).isEqualTo(concernedMonth);
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getRecipient()).isEqualTo(recipient);
		assertThat(result.getPaymentMethod()).isEqualTo(paymentMethod);
		assertThat(result.getCancelled()).isEqualTo(cancelled);
		assertThat(result.getStatus()).isEqualTo(status);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RegisteredPayment.create()).hasAllNullFieldsOrProperties();
	}
}
