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

class PaymentOptionsTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(PaymentOptions.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var paymentMethods = List.of(PaymentMethod.create());
		final var payees = List.of(Payee.create());
		final var postings = List.of(PaymentPosting.create());
		final var balances = List.of(PaymentBalance.create());
		final var concernMonths = List.of(PaymentConcernMonth.create());
		final var proposal = PaymentProposal.create();

		// Act
		final var result = PaymentOptions.create()
			.withPaymentMethods(paymentMethods)
			.withPayees(payees)
			.withPostings(postings)
			.withBalances(balances)
			.withConcernMonths(concernMonths)
			.withProposal(proposal);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPaymentMethods()).isEqualTo(paymentMethods);
		assertThat(result.getPayees()).isEqualTo(payees);
		assertThat(result.getPostings()).isEqualTo(postings);
		assertThat(result.getBalances()).isEqualTo(balances);
		assertThat(result.getConcernMonths()).isEqualTo(concernMonths);
		assertThat(result.getProposal()).isEqualTo(proposal);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(PaymentOptions.create()).hasAllNullFieldsOrProperties();
	}
}
