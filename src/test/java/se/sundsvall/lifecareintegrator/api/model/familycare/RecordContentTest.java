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

class RecordContentTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(RecordContent.class, allOf(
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
		final var title = "value";
		final var content = "value";
		final var occurenceDate = "value";
		final var time = "value";
		final var editable = true;

		// Act
		final var result = RecordContent.create()
			.withId(id)
			.withTitle(title)
			.withContent(content)
			.withOccurenceDate(occurenceDate)
			.withTime(time)
			.withEditable(editable);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getTitle()).isEqualTo(title);
		assertThat(result.getContent()).isEqualTo(content);
		assertThat(result.getOccurenceDate()).isEqualTo(occurenceDate);
		assertThat(result.getTime()).isEqualTo(time);
		assertThat(result.getEditable()).isEqualTo(editable);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RecordContent.create()).hasAllNullFieldsOrProperties();
	}
}
