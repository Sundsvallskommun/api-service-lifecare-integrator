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

class ReminderOptionsTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(ReminderOptions.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var priorities = List.of(ReminderChoice.create());
		final var statuses = List.of(ReminderChoice.create());
		final var defaultPriority = 1;
		final var defaultStatus = 1;

		// Act
		final var result = ReminderOptions.create()
			.withPriorities(priorities)
			.withStatuses(statuses)
			.withDefaultPriority(defaultPriority)
			.withDefaultStatus(defaultStatus);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getPriorities()).isEqualTo(priorities);
		assertThat(result.getStatuses()).isEqualTo(statuses);
		assertThat(result.getDefaultPriority()).isEqualTo(defaultPriority);
		assertThat(result.getDefaultStatus()).isEqualTo(defaultStatus);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(ReminderOptions.create()).hasAllNullFieldsOrProperties();
	}
}
