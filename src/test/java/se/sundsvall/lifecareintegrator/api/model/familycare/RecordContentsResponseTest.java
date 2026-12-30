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

class RecordContentsResponseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(RecordContentsResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var contents = List.of(RecordBody.create());

		// Act
		final var result = RecordContentsResponse.create()
			.withContents(contents);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getContents()).isEqualTo(contents);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RecordContentsResponse.create()).hasAllNullFieldsOrProperties();
	}
}
