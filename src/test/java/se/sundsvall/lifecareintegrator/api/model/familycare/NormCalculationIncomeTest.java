package se.sundsvall.lifecareintegrator.api.model.familycare;

import java.math.BigDecimal;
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

class NormCalculationIncomeTest {

	@BeforeAll
	static void setup() {
		registerValueGenerator(() -> LocalDate.now().plusDays(new Random().nextInt(1000)), LocalDate.class);
	}

	@Test
	void testBean() {
		MatcherAssert.assertThat(NormCalculationIncome.class, allOf(
			hasValidBeanConstructor(),
			hasValidGettersAndSetters(),
			hasValidBeanHashCode(),
			hasValidBeanEquals(),
			hasValidBeanToString()));
	}

	@Test
	void testBuilderMethods() {
		// Arrange
		final var rowId = "value";
		final var typeId = 7;
		final var typeName = "value";
		final var amountApplicant = BigDecimal.TEN;
		final var amountCoApplicant = BigDecimal.TEN;
		final var countedApplicant = BigDecimal.TEN;
		final var countedCoApplicant = BigDecimal.TEN;
		final var applicantJobStimulus = true;
		final var coApplicantJobStimulus = true;
		final var applicantDate = LocalDate.of(2026, 5, 1);
		final var coApplicantDate = LocalDate.of(2026, 5, 1);
		final var note = "value";

		// Act
		final var result = NormCalculationIncome.create()
			.withRowId(rowId)
			.withTypeId(typeId)
			.withTypeName(typeName)
			.withAmountApplicant(amountApplicant)
			.withAmountCoApplicant(amountCoApplicant)
			.withCountedApplicant(countedApplicant)
			.withCountedCoApplicant(countedCoApplicant)
			.withApplicantJobStimulus(applicantJobStimulus)
			.withCoApplicantJobStimulus(coApplicantJobStimulus)
			.withApplicantDate(applicantDate)
			.withCoApplicantDate(coApplicantDate)
			.withNote(note);

		// Assert
		assertThat(result).hasNoNullFieldsOrProperties();
		assertThat(result.getRowId()).isEqualTo(rowId);
		assertThat(result.getTypeId()).isEqualTo(typeId);
		assertThat(result.getTypeName()).isEqualTo(typeName);
		assertThat(result.getAmountApplicant()).isEqualTo(amountApplicant);
		assertThat(result.getAmountCoApplicant()).isEqualTo(amountCoApplicant);
		assertThat(result.getCountedApplicant()).isEqualTo(countedApplicant);
		assertThat(result.getCountedCoApplicant()).isEqualTo(countedCoApplicant);
		assertThat(result.getApplicantJobStimulus()).isEqualTo(applicantJobStimulus);
		assertThat(result.getCoApplicantJobStimulus()).isEqualTo(coApplicantJobStimulus);
		assertThat(result.getApplicantDate()).isEqualTo(applicantDate);
		assertThat(result.getCoApplicantDate()).isEqualTo(coApplicantDate);
		assertThat(result.getNote()).isEqualTo(note);
	}

	@Test
	void testNoDirtOnCreatedBean() {
		assertThat(NormCalculationIncome.create()).hasAllNullFieldsOrProperties();
	}
}
