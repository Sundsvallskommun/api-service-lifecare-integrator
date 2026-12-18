package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpense;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncome;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationSummary;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.INCOMES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.PERSONS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.SPECIAL_EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.decimal;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integerOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.notZero;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.number;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.text;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.textOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.truthy;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.PERSON_ID;

/**
 * A calculation as Lifecare answers it, as the typed view. Members go with their party id, never their personnummer,
 * and only the rows Lifecare keeps are shown.
 */
final class NormCalculationViewMapper {

	private static final String APPLIED_AMOUNT = "appliedAmount";
	private static final String APPROVED_AMOUNT = "approvedAmount";
	private static final Pattern ISO_DAY = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}");

	private NormCalculationViewMapper() {}

	/** The personnummer of the calculation's members, for the party id lookup. */
	static List<String> toPersonNumbers(final JsonNode calculation) {
		return objects(calculation, PERSONS).stream().map(person -> text(person, PERSON_ID)).filter(Objects::nonNull).distinct().toList();
	}

	static NormCalculation toNormCalculation(final JsonNode calculation, final Map<String, String> partyIdsByPersonNumber) {
		return NormCalculation.create()
			.withCalculationId(integerOrNull(calculation, "calculationId"))
			.withServiceId(integerOrNull(calculation, "serviceId"))
			.withNormName(text(calculation, "normText"))
			.withDate(toDate(text(calculation, "date")))
			.withStartDate(toDate(text(calculation, "startDate")))
			.withEndDate(toDate(text(calculation, "endDate")))
			.withFinalized(truthy(calculation, "isFinalized"))
			.withUpdated(textOrNull(calculation, "updateTimestamp"))
			.withCustomHouseholdSize(truthy(calculation, "hasCustomHouseholdSize"))
			.withHouseholdSize(integerOrNull(calculation, "householdSize"))
			.withSummary(toSummary(calculation.path("calculationSummary")))
			.withMembers(objects(calculation, PERSONS).stream().map(person -> toMember(person, partyIdsByPersonNumber)).toList())
			.withIncomes(objects(calculation, INCOMES).stream().filter(NormCalculationViewMapper::keepsIncome).map(NormCalculationViewMapper::toIncome).toList())
			.withExpenses(toExpenses(objects(calculation, EXPENSES)))
			.withSpecialExpenses(toExpenses(objects(calculation, SPECIAL_EXPENSES)));
	}

	/** Lifecare signs what reduces the result negative; the view carries those as amounts. */
	private static NormCalculationSummary toSummary(final JsonNode summary) {
		if (!summary.isObject()) {
			return null;
		}
		return NormCalculationSummary.create()
			.withIncome(decimal(summary, "income").orElse(null))
			.withJobStimulus(decimal(summary, "jobStimulus").orElse(null))
			.withJobStimulusDeduction(decimal(summary, "jobStimulusDeduction").orElse(null))
			.withNorm(decimal(summary, "norm").map(BigDecimal::negate).orElse(null))
			.withFamilyCost(decimal(summary, "familyCost").orElse(null))
			.withCommonHouseholdCost(decimal(summary, "commonHouseholdCost").orElse(null))
			.withExpenses(decimal(summary, "expences").map(BigDecimal::negate).orElse(null))
			.withSum(decimal(summary, "sum").orElse(null))
			.withSpecialExpenses(decimal(summary, "specialPurpose").orElse(null))
			.withResult(decimal(summary, "balance").orElse(null));
	}

	private static NormCalculationMember toMember(final ObjectNode person, final Map<String, String> partyIdsByPersonNumber) {
		return NormCalculationMember.create()
			.withPartyId(Optional.ofNullable(text(person, PERSON_ID)).map(partyIdsByPersonNumber::get).orElse(null))
			.withIncluded(truthy(person, "included"))
			.withDays(integerOrNull(person, "deviationDays"))
			.withNormRowName(textOrNull(person, "normRow"))
			.withAmount(decimal(person, "amount").orElse(null));
	}

	/** The amounts as entered are the gross where Lifecare keeps one; the counted amounts are what jobbstimulans leaves. */
	private static NormCalculationIncome toIncome(final ObjectNode row) {
		return NormCalculationIncome.create()
			.withTypeName(text(row, "incomeType"))
			.withAmountApplicant(toEnteredAmount(row, AMOUNT_APPLICANT, GROSS_AMOUNT_APPLICANT))
			.withAmountCoApplicant(toEnteredAmount(row, AMOUNT_CO_APPLICANT, GROSS_AMOUNT_CO_APPLICANT))
			.withCountedApplicant(decimal(row, AMOUNT_APPLICANT).orElse(null))
			.withCountedCoApplicant(decimal(row, AMOUNT_CO_APPLICANT).orElse(null))
			.withApplicantDate(toDate(text(row, "applicantSearchDate")))
			.withCoApplicantDate(toDate(text(row, "coApplicantSearchDate")))
			.withNote(textOrNull(row, "applicantNote"));
	}

	private static BigDecimal toEnteredAmount(final ObjectNode row, final String amountField, final String grossField) {
		if (number(row, grossField) > 0) {
			return decimal(row, grossField).orElse(null);
		}
		return decimal(row, amountField).orElse(null);
	}

	/** Whether Lifecare keeps the income: one with every amount 0 it drops. */
	private static boolean keepsIncome(final JsonNode row) {
		return notZero(row, AMOUNT_APPLICANT) || notZero(row, AMOUNT_CO_APPLICANT);
	}

	/** Whether Lifecare keeps the expense: one with every amount 0 it drops. */
	private static boolean keepsExpense(final JsonNode row) {
		return notZero(row, APPLIED_AMOUNT) || notZero(row, APPROVED_AMOUNT);
	}

	private static List<NormCalculationExpense> toExpenses(final List<ObjectNode> rows) {
		return rows.stream()
			.filter(NormCalculationViewMapper::keepsExpense)
			.map(row -> NormCalculationExpense.create()
				.withTypeName(text(row, "expenseType"))
				.withAppliedAmount(decimal(row, APPLIED_AMOUNT).orElse(null))
				.withApprovedAmount(decimal(row, APPROVED_AMOUNT).orElse(null))
				.withNote(textOrNull(row, "note")))
			.toList();
	}

	private static LocalDate toDate(final String value) {
		return Optional.ofNullable(value)
			.filter(day -> ISO_DAY.matcher(day).find())
			.map(day -> LocalDate.parse(day.substring(0, 10)))
			.orElse(null);
	}
}
