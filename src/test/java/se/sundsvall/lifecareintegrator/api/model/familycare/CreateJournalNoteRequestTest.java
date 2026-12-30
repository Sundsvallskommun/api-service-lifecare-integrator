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

class CreateJournalNoteRequestTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(CreateJournalNoteRequest.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var noteTypeCode = 1;
		final var content = "value";
		final var title = "value";
		final var writeProtected = true;
		final var occurenceDate = LocalDate.now();
		final var occurenceTime = "value";

		// Act
		final var result = CreateJournalNoteRequest.create()
			.withNoteTypeCode(noteTypeCode)
			.withContent(content)
			.withTitle(title)
			.withWriteProtected(writeProtected)
			.withOccurenceDate(occurenceDate)
			.withOccurenceTime(occurenceTime);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getNoteTypeCode()).isEqualTo(noteTypeCode);
		assertThat(result.getContent()).isEqualTo(content);
		assertThat(result.getTitle()).isEqualTo(title);
		assertThat(result.getWriteProtected()).isEqualTo(writeProtected);
		assertThat(result.getOccurenceDate()).isEqualTo(occurenceDate);
		assertThat(result.getOccurenceTime()).isEqualTo(occurenceTime);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(CreateJournalNoteRequest.create()).hasAllNullFieldsOrProperties();
	}
}
