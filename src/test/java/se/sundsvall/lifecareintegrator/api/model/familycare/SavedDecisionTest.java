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

class SavedDecisionTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(SavedDecision.class, allOf(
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
		final var decisionTypeCode = 2;
		final var category = 3;
		final var date = "date";
		final var periodFrom = "periodFrom";
		final var periodTo = "periodTo";
		final var amount = BigDecimal.TEN;
		final var reasonCode = 4;
		final var reason = "reason";
		final var coApplicantReasonCode = 5;
		final var coApplicantReason = "coApplicantReason";
		final var message = "message";
		final var locked = true;

		// Act
		final var result = SavedDecision.create()
			.withId(id)
			.withDecisionTypeCode(decisionTypeCode)
			.withCategory(category)
			.withDate(date)
			.withPeriodFrom(periodFrom)
			.withPeriodTo(periodTo)
			.withAmount(amount)
			.withReasonCode(reasonCode)
			.withReason(reason)
			.withCoApplicantReasonCode(coApplicantReasonCode)
			.withCoApplicantReason(coApplicantReason)
			.withMessage(message)
			.withLocked(locked);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getDecisionTypeCode()).isEqualTo(decisionTypeCode);
		assertThat(result.getCategory()).isEqualTo(category);
		assertThat(result.getDate()).isEqualTo(date);
		assertThat(result.getPeriodFrom()).isEqualTo(periodFrom);
		assertThat(result.getPeriodTo()).isEqualTo(periodTo);
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getReasonCode()).isEqualTo(reasonCode);
		assertThat(result.getReason()).isEqualTo(reason);
		assertThat(result.getCoApplicantReasonCode()).isEqualTo(coApplicantReasonCode);
		assertThat(result.getCoApplicantReason()).isEqualTo(coApplicantReason);
		assertThat(result.getMessage()).isEqualTo(message);
		assertThat(result.getLocked()).isEqualTo(locked);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(SavedDecision.create()).hasAllNullFieldsOrProperties();
	}
}
