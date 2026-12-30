package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
import java.time.LocalDate;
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

class DecisionRequestTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(DecisionRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var decisionTypeCode = 1;
		final var date = LocalDate.now();
		final var periodFrom = LocalDate.now().minusDays(1);
		final var periodTo = LocalDate.now().plusDays(1);
		final var amount = BigDecimal.TEN;
		final var reasonCode = 2;
		final var coApplicantReasonCode = 3;
		final var message = "message";
		final var writeProtect = true;

		// Act
		final var result = DecisionRequest.create()
			.withDecisionTypeCode(decisionTypeCode)
			.withDate(date)
			.withPeriodFrom(periodFrom)
			.withPeriodTo(periodTo)
			.withAmount(amount)
			.withReasonCode(reasonCode)
			.withCoApplicantReasonCode(coApplicantReasonCode)
			.withMessage(message)
			.withWriteProtect(writeProtect);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getDecisionTypeCode()).isEqualTo(decisionTypeCode);
		assertThat(result.getDate()).isEqualTo(date);
		assertThat(result.getPeriodFrom()).isEqualTo(periodFrom);
		assertThat(result.getPeriodTo()).isEqualTo(periodTo);
		assertThat(result.getAmount()).isEqualTo(amount);
		assertThat(result.getReasonCode()).isEqualTo(reasonCode);
		assertThat(result.getCoApplicantReasonCode()).isEqualTo(coApplicantReasonCode);
		assertThat(result.getMessage()).isEqualTo(message);
		assertThat(result.getWriteProtect()).isEqualTo(writeProtect);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(DecisionRequest.create()).hasAllNullFieldsOrProperties();
	}
}
