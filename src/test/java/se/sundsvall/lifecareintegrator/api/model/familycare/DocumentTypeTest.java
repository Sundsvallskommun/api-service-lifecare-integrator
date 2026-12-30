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

class DocumentTypeTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(DocumentType.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var code = 1;
		final var name = "value";
		final var canChangeOccurenceDate = true;
		final var protectedByDefault = true;

		// Act
		final var result = DocumentType.create()
			.withCode(code)
			.withName(name)
			.withCanChangeOccurenceDate(canChangeOccurenceDate)
			.withProtectedByDefault(protectedByDefault);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getCode()).isEqualTo(code);
		assertThat(result.getName()).isEqualTo(name);
		assertThat(result.getCanChangeOccurenceDate()).isEqualTo(canChangeOccurenceDate);
		assertThat(result.getProtectedByDefault()).isEqualTo(protectedByDefault);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(DocumentType.create()).hasAllNullFieldsOrProperties();
	}
}
