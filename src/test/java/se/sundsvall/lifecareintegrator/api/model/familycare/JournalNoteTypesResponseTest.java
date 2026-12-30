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

class JournalNoteTypesResponseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(JournalNoteTypesResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var noteTypes = List.of(JournalNoteType.create());

		// Act
		final var result = JournalNoteTypesResponse.create()
			.withNoteTypes(noteTypes);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getNoteTypes()).isEqualTo(noteTypes);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(JournalNoteTypesResponse.create()).hasAllNullFieldsOrProperties();
	}
}
