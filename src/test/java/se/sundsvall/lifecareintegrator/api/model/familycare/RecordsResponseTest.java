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

class RecordsResponseTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(RecordsResponse.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var journalNotes = List.of(RecordSummary.create());
		final var documents = List.of(RecordSummary.create());

		// Act
		final var result = RecordsResponse.create()
			.withJournalNotes(journalNotes)
			.withDocuments(documents);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getJournalNotes()).isEqualTo(journalNotes);
		assertThat(result.getDocuments()).isEqualTo(documents);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RecordsResponse.create()).hasAllNullFieldsOrProperties();
	}
}
