package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static com.google.code.beanmatchers.BeanMatchers.registerValueGenerator;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class RegisterPaymentRequestTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(RegisterPaymentRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var amount = BigDecimal.TEN;
		final var applicationMonth = "value";
		final var paymentDate = LocalDate.now();
		final var paymentMethodCode = 1;
		final var payeeId = 1;
		final var recipient = PaymentRecipient.create();
		final var purpose = 1;
		final var localPaymentNumber = "value";
		final var invoiceNumber = "value";
		final var messageLines = List.of("value");

		// Act
		final var result = RegisterPaymentRequest.create()
			.withAmount(amount)
			.withApplicationMonth(applicationMonth)
			.withPaymentDate(paymentDate)
			.withPaymentMethodCode(paymentMethodCode)
			.withPayeeId(payeeId)
			.withRecipient(recipient)
			.withPurpose(purpose)
			.withLocalPaymentNumber(localPaymentNumber)
			.withInvoiceNumber(invoiceNumber)
			.withMessageLines(messageLines);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getApplicationMonth()).isEqualTo(applicationMonth);
		assertThat(result.getPaymentDate()).isEqualTo(paymentDate);
		assertThat(result.getPaymentMethodCode()).isEqualTo(paymentMethodCode);
		assertThat(result.getPayeeId()).isEqualTo(payeeId);
		assertThat(result.getRecipient()).isEqualTo(recipient);
		assertThat(result.getPurpose()).isEqualTo(purpose);
		assertThat(result.getLocalPaymentNumber()).isEqualTo(localPaymentNumber);
		assertThat(result.getInvoiceNumber()).isEqualTo(invoiceNumber);
		assertThat(result.getMessageLines()).isEqualTo(messageLines);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RegisterPaymentRequest.create()).hasAllNullFieldsOrProperties();
	}
}
