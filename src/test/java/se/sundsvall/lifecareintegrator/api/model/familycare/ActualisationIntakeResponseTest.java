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

class ActualisationIntakeResponseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(ActualisationIntakeResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var caseworker = Caseworker.create().withId("cw-1");

		// Act
		final var result = ActualisationIntakeResponse.create()
			.withActualisationId(98765)
			.withServiceId(12345)
			.withInvestigationId(23456)
			.withCaseworker(caseworker);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getActualisationId()).isEqualTo(98765);
		assertThat(result.getServiceId()).isEqualTo(12345);
		assertThat(result.getInvestigationId()).isEqualTo(23456);
		assertThat(result.getCaseworker()).isSameAs(caseworker);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(ActualisationIntakeResponse.create()).hasAllNullFieldsOrProperties();
	}
}
