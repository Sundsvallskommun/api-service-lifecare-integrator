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

class AccessLogUserParametersTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(AccessLogUserParameters.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		final var result = AccessLogUserParameters.create()
			.withUser("joe01doe")
			.withPage(3)
			.withLimit(25);

		assertThat(result.getUser()).isEqualTo("joe01doe");
		assertThat(result.getPage()).isEqualTo(3);
		assertThat(result.getLimit()).isEqualTo(25);
		assertThat(result).hasNoNullFieldsOrProperties();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		final var result = AccessLogUserParameters.create();

		assertThat(result).hasAllNullFieldsOrPropertiesExcept("page", "limit");
		assertThat(result.getPage()).isEqualTo(1);
		assertThat(result.getLimit()).isEqualTo(100);
	}
}
