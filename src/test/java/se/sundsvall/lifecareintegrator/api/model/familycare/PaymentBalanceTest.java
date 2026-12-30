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

class PaymentBalanceTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentBalance.class, allOf(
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
		final var approvedAmount = BigDecimal.TEN;
		final var bookedAmount = BigDecimal.TEN;
		final var balanceAmount = BigDecimal.TEN;

		// Act
		final var result = PaymentBalance.create()
			.withName(name)
			.withApprovedAmount(approvedAmount)
			.withBookedAmount(bookedAmount)
			.withBalanceAmount(balanceAmount);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getApprovedAmount()).isEqualTo(approvedAmount);
		assertThat(result.getBookedAmount()).isEqualTo(bookedAmount);
		assertThat(result.getBalanceAmount()).isEqualTo(balanceAmount);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentBalance.create()).hasAllNullFieldsOrProperties();
	}
}
