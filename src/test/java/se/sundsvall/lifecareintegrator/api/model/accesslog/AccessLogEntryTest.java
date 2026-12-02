package se.sundsvall.lifecareintegrator.api.model.accesslog;

import java.time.OffsetDateTime;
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

class AccessLogEntryTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> OffsetDateTime.now().plusDays(new Random().nextInt()), OffsetDateTime.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(AccessLogEntry.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var created = OffsetDateTime.now();

		// Act
		final var result = AccessLogEntry.create()
			.withCreated(created)
			.withAction("READ")
			.withSource("FAMILY_CARE")
			.withObjectType("SERVICE")
			.withObjectId("42")
			.withPartyId("81471222-5798-11e9-ae24-57fa13b361e1")
			.withServiceId("42")
			.withView("HOUSEHOLD")
			.withClientId("caremanagement")
			.withUser("joe01doe")
			.withUserType("adAccount")
			.withReference("ERRAND-42");

		// Assert
		assertThat(result.getCreated()).isEqualTo(created);
		assertThat(result.getAction()).isEqualTo("READ");
		assertThat(result.getSource()).isEqualTo("FAMILY_CARE");
		assertThat(result.getObjectType()).isEqualTo("SERVICE");
		assertThat(result.getObjectId()).isEqualTo("42");
		assertThat(result.getPartyId()).isEqualTo("81471222-5798-11e9-ae24-57fa13b361e1");
		assertThat(result.getServiceId()).isEqualTo("42");
		assertThat(result.getView()).isEqualTo("HOUSEHOLD");
		assertThat(result.getClientId()).isEqualTo("caremanagement");
		assertThat(result.getUser()).isEqualTo("joe01doe");
		assertThat(result.getUserType()).isEqualTo("adAccount");
		assertThat(result.getReference()).isEqualTo("ERRAND-42");
		assertThat(result).hasNoNullFieldsOrProperties();
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(AccessLogEntry.create()).hasAllNullFieldsOrProperties();
	}
}
