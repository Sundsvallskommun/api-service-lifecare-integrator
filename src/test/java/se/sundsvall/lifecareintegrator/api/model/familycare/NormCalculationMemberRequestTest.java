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

class NormCalculationMemberRequestTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationMemberRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var partyId = "value";
		final var applicant = true;
		final var included = true;
		final var days = 7;

		// Act
		final var result = NormCalculationMemberRequest.create()
			.withPartyId(partyId)
			.withApplicant(applicant)
			.withIncluded(included)
			.withDays(days);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPartyId()).isEqualTo(partyId);
		assertThat(result.getApplicant()).isEqualTo(applicant);
		assertThat(result.getIncluded()).isEqualTo(included);
		assertThat(result.getDays()).isEqualTo(days);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationMemberRequest.create()).hasAllNullFieldsOrProperties();
	}
}
