package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.Map;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSettersExcluding;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class LifecareModelsTest {

	@ParameterizedTest
	@ValueSource(classes = {
		LifecareBalance.class, LifecareCreatedDecision.class, LifecareCreatedPayment.class, LifecareDecision.class, LifecareDecisionMaker.class, LifecareDecisionPerson.class,
		LifecareDecisionProposal.class, LifecareDecisionReason.class, LifecareDecisionType.class, LifecareLatestPayment.class, LifecarePayee.class, LifecarePayment.class,
		LifecarePaymentConcernMonth.class, LifecarePaymentForCreate.class, LifecarePaymentMethod.class, LifecarePaymentPerson.class, LifecarePosting.class
	})
	void testBean(final Class<?> model) {
		MatcherAssert.assertThat(model, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSettersExcluding("otherFields")));
	}

	@Test
	void keepsTheFieldsItDoesNotTypeInOrderUntilRemoved() {
		final var posting = new LifecarePosting();

		posting.putOtherField("paymentId", 0);
		posting.putOtherField("account", "TEST UTB");
		posting.removeOtherField("paymentId");

		assertThat(posting.getOtherFields()).containsExactly(Map.entry("account", "TEST UTB"));
	}
}
