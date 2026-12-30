package se.sundsvall.lifecareintegrator.api.model.familycare;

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

class ReminderTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(Reminder.class, allOf(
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
		final var date = LocalDate.now();
		final var status = "value";
		final var statusCode = 1;
		final var priority = "value";
		final var priorityCode = 1;
		final var type = "value";
		final var objectType = "value";
		final var text = "value";
		final var caseworker = "value";
		final var caseworkerId = "value";

		// Act
		final var result = Reminder.create()
			.withId(id)
			.withDate(date)
			.withStatus(status)
			.withStatusCode(statusCode)
			.withPriority(priority)
			.withPriorityCode(priorityCode)
			.withType(type)
			.withObjectType(objectType)
			.withText(text)
			.withCaseworker(caseworker)
			.withCaseworkerId(caseworkerId);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getDate()).isEqualTo(date);
		assertThat(result.getStatus()).isEqualTo(status);
		assertThat(result.getStatusCode()).isEqualTo(statusCode);
		assertThat(result.getPriority()).isEqualTo(priority);
		assertThat(result.getPriorityCode()).isEqualTo(priorityCode);
		assertThat(result.getType()).isEqualTo(type);
		assertThat(result.getObjectType()).isEqualTo(objectType);
		assertThat(result.getText()).isEqualTo(text);
		assertThat(result.getCaseworker()).isEqualTo(caseworker);
		assertThat(result.getCaseworkerId()).isEqualTo(caseworkerId);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(Reminder.create()).hasAllNullFieldsOrProperties();
	}
}
