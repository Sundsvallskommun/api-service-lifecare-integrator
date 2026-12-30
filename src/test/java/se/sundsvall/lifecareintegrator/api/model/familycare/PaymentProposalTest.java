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

class PaymentProposalTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentProposal.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var paymentDate = "value";
		final var amount = BigDecimal.TEN;
		final var payeeId = 1;

		// Act
		final var result = PaymentProposal.create()
			.withPaymentDate(paymentDate)
			.withAmount(amount)
			.withPayeeId(payeeId);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPaymentDate()).isEqualTo(paymentDate);
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getPayeeId()).isEqualTo(payeeId);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentProposal.create()).hasAllNullFieldsOrProperties();
	}
}
