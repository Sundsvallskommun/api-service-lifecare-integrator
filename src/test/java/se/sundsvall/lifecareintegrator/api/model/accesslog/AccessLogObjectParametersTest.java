package se.sundsvall.lifecareintegrator.api.model.accesslog;

import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;

import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanConstructor;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanEquals;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanHashCode;
import static com.google.code.beanmatchers.BeanMatchers.hasValidBeanToString;
import static com.google.code.beanmatchers.BeanMatchers.hasValidGettersAndSetters;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.allOf;

class AccessLogObjectParametersTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(AccessLogObjectParameters.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		final var result = AccessLogObjectParameters.create()
			.withSource("FAMILY_CARE")
			.withType("DECISION")
			.withId("42")
			.withPage(3)
			.withLimit(25);

		assertThat(result.getSource()).isEqualTo("FAMILY_CARE");
		assertThat(result.getType()).isEqualTo("DECISION");
		assertThat(result.getId()).isEqualTo("42");
		assertThat(result.getPage()).isEqualTo(3);
		assertThat(result.getLimit()).isEqualTo(25);
		assertThat(result).hasNoNullFieldsOrProperties();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		final var result = AccessLogObjectParameters.create();

		assertThat(result).hasAllNullFieldsOrPropertiesExcept("page", "limit");
		assertThat(result.getPage()).isEqualTo(1);
		assertThat(result.getLimit()).isEqualTo(100);
	}
}
