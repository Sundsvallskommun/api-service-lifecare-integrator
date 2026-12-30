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

class DecisionTypeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(DecisionType.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var code = 1;
		final var name = "value";
		final var category = 2;

		// Act
		final var result = DecisionType.create()
			.withCode(code)
			.withName(name)
			.withCategory(category);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getCode()).isEqualTo(code);
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getCategory()).isEqualTo(category);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(DecisionType.create()).hasAllNullFieldsOrProperties();
	}
}
