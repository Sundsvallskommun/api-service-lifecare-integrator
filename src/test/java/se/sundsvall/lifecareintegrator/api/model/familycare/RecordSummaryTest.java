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

class RecordSummaryTest {

	@Test
	void testBean() {
		MatcherAssert.assertThat(RecordSummary.class, allOf(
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
		final var dateTime = "value";
		final var type = "value";
		final var ownerType = "value";
		final var responsibleCaseworker = "value";
		final var modifiedBy = "value";
		final var locked = true;
		final var writeProtected = true;
		final var documentKind = "value";

		// Act
		final var result = RecordSummary.create()
			.withId(id)
			.withTitle(title)
			.withDateTime(dateTime)
			.withType(type)
			.withOwnerType(ownerType)
			.withResponsibleCaseworker(responsibleCaseworker)
			.withModifiedBy(modifiedBy)
			.withLocked(locked)
			.withWriteProtected(writeProtected)
			.withDocumentKind(documentKind);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getId()).isEqualTo(id);
		assertThat(result.getTitle()).isEqualTo(title);
		assertThat(result.getDateTime()).isEqualTo(dateTime);
		assertThat(result.getType()).isEqualTo(type);
		assertThat(result.getOwnerType()).isEqualTo(ownerType);
		assertThat(result.getResponsibleCaseworker()).isEqualTo(responsibleCaseworker);
		assertThat(result.getModifiedBy()).isEqualTo(modifiedBy);
		assertThat(result.getLocked()).isEqualTo(locked);
		assertThat(result.getWriteProtected()).isEqualTo(writeProtected);
		assertThat(result.getDocumentKind()).isEqualTo(documentKind);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(RecordSummary.create()).hasAllNullFieldsOrProperties();
	}
}
