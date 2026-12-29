package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogue;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogueEntry;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpense;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncome;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationSummary;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.INCOMES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.PERSONS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.SPECIAL_EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.INCOME_CODE;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ROW_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.PERSON_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.enteredAmount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.typeOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.EXPENSE_PREFIX;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.SPECIAL_EXPENSE_PREFIX;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.expenseRowIds;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.keepsExpense;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.memberRowId;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.decimal;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.elements;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.idOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.integer;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.integerOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.isTrue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.text;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.textOrEmpty;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.textOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.truthy;

/**
 * A calculation as Lifecare answers it, as the typed view. Members go with their party id, never their personnummer,
 * and only the rows Lifecare keeps are shown, with the row ids a change names.
 */
final class NormCalculationViewMapper {

	static final String ROLE_APPLICANT = "applicant";
	static final String ROLE_CO_APPLICANT = "coApplicant";
	static final String ROLE_VISITATION_CHILD = "visitationChild";
	static final String ROLE_CHILD = "child";

	private static final String APPLIED_AMOUNT = "appliedAmount";
	private static final String APPROVED_AMOUNT = "approvedAmount";
	private static final String START_DATE = "startDate";
	private static final String HAS_APPLICANT_JOB_STIMULI = "hasApplicantJobStimuli";
	private static final String HAS_CO_APPLICANT_JOB_STIMULI = "hasCoApplicantJobStimuli";
	private static final int RELATION_TYPE_COUPLE = 1;
	private static final int ADULT_AGE = 18;
	private static final Pattern ISO_DAY = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}");
	private static final Pattern NAME_WITH_AMOUNT = Pattern.compile("\\d+[.,]\\d{2}$");

	private NormCalculationViewMapper() {}

	/** The personnummer of the calculation's members, for the party id lookup. */
	static List<String> toPersonNumbers(final JsonNode calculation) {
		return objects(calculation, PERSONS).stream().map(person -> text(person, PERSON_ID)).filter(Objects::nonNull).distinct().toList();
	}

	/**
	 * The calculation as the view.
	 *
	 * @param  calculation            the calculation as Lifecare answers it
	 * @param  incomeTypes            Lifecare's income type catalogue, which says what jobbstimulans applies to
	 * @param  partyIdsByPersonNumber the members' party ids
	 * @return                        the view
	 */
	static NormCalculation toNormCalculation(final JsonNode calculation, final JsonNode incomeTypes, final Map<String, String> partyIdsByPersonNumber) {
		final var persons = objects(calculation, PERSONS);
		final var periodStart = toDate(text(calculation, START_DATE));
		return NormCalculation.create()
			.withCalculationId(integerOrNull(calculation, "calculationId"))
			.withServiceId(integerOrNull(calculation, "serviceId"))
			.withNormId(integerOrNull(calculation, "normId"))
			.withNormName(text(calculation, "normText"))
			.withDate(toDate(text(calculation, "date")))
			.withStartDate(toDate(text(calculation, START_DATE)))
			.withEndDate(toDate(text(calculation, "endDate")))
			.withFinalized(truthy(calculation, "isFinalized"))
			.withUpdated(textOrNull(calculation, "updateTimestamp"))
			.withCustomHouseholdSize(truthy(calculation, "hasCustomHouseholdSize"))
			.withHouseholdSize(integerOrNull(calculation, "householdSize"))
			.withApplicantJobStimulus(isTrue(calculation, HAS_APPLICANT_JOB_STIMULI))
			.withCoApplicantJobStimulus(isTrue(calculation, HAS_CO_APPLICANT_JOB_STIMULI))
			.withAmountForHouseholdSize(decimal(calculation, "amountForHouseholdSize").orElse(null))
			.withCommonHouseholdCost(decimal(calculation, "commonHouseholdCost").orElse(null))
			.withIncomeSum(decimal(calculation, "sumInk").orElse(null))
			.withExpenseSum(decimal(calculation, "sumUtg").orElse(null))
			.withSpecialExpenseSum(decimal(calculation, "sumSpec").orElse(null))
			.withSummary(toSummary(calculation.path("calculationSummary")))
			.withMembers(IntStream.range(0, persons.size()).mapToObj(index -> toMember(persons.get(index), index, periodStart, partyIdsByPersonNumber)).toList())
			.withIncomes(objects(calculation, INCOMES).stream().filter(CalculationRowChanges::keepsIncome).map(row -> toIncome(row, calculation, incomeTypes)).toList())
			.withExpenses(toExpenses(objects(calculation, EXPENSES), EXPENSE_PREFIX))
			.withSpecialExpenses(toExpenses(objects(calculation, SPECIAL_EXPENSES), SPECIAL_EXPENSE_PREFIX));
	}

	/**
	 * What a calculation may name, from GetCalculationForEdit's or GetProposalService's answer: the norms, the
	 * calculation's norm rows and the types. A proposal has no norm rows.
	 *
	 * @param  answer GetCalculationForEdit's or GetProposalService's answer
	 * @return        the catalogue
	 */
	static NormCalculationCatalogue toCatalogue(final JsonNode answer) {
		return NormCalculationCatalogue.create()
			.withNorms(elements(answer.path("norms")).stream().map(norm -> toEntry(norm, "normId", text(norm, "name"))).toList())
			.withNormRows(objects(answer.path("calculation").path("norm"), "rows").stream().map(row -> toEntry(row, "rowId", toNormRowLabel(row))).toList())
			.withIncomeTypes(toEntries(answer.path("incomeTypes")))
			.withExpenseTypes(toEntries(answer.path("expenseTypes")))
			.withSpecialExpenseTypes(toEntries(answer.path("specialExpenseTypes")));
	}

	static List<LatestNormCalculation> toLatestNormCalculations(final List<LifecareListedCalculation> listed) {
		return listed.stream()
			.map(calculation -> LatestNormCalculation.create()
				.withCalculationId(calculation.calculationId())
				.withFinalized(Boolean.TRUE.equals(calculation.isFinalized())))
			.toList();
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

	private static NormCalculationMember toMember(final ObjectNode person, final int index, final LocalDate periodStart, final Map<String, String> partyIdsByPersonNumber) {
		return NormCalculationMember.create()
			.withRowId(memberRowId(person, index))
			.withPartyId(Optional.ofNullable(text(person, PERSON_ID)).map(partyIdsByPersonNumber::get).orElse(null))
			.withName(textOrNull(person, "name"))
			.withRole(toRole(person, index, periodStart))
			.withIncluded(truthy(person, "included"))
			.withDays(integerOrNull(person, "deviationDays"))
			.withNormRowId(Optional.ofNullable(integerOrNull(person, NORM_ROW_ID)).filter(id -> id > 0).orElse(null))
			.withNormRowName(textOrNull(person, "normRow"))
			.withAmount(decimal(person, "amount").orElse(null))
			.withDeviationFromDate(toDate(text(person, "deviationFromDate")))
			.withDeviationToDate(toDate(text(person, "deviationToDate")));
	}

	/**
	 * Lifecare has no roles on a calculation: the first member is the applicant, a member Lifecare has as half of the
	 * couple (relationType 1) the co-applicant, a bonus child a visitation child, and anyone else under 18 at the start of
	 * the period a child.
	 */
	private static String toRole(final JsonNode person, final int index, final LocalDate periodStart) {
		if (index == 0) {
			return ROLE_APPLICANT;
		}
		if (integer(person, "relationType") == RELATION_TYPE_COUPLE) {
			return ROLE_CO_APPLICANT;
		}
		if (isTrue(person, "isBonusChild")) {
			return ROLE_VISITATION_CHILD;
		}
		if (isMinorOn(toDate(text(person, "birthDate")), periodStart)) {
			return ROLE_CHILD;
		}
		return null;
	}

	private static boolean isMinorOn(final LocalDate birthDate, final LocalDate day) {
		return birthDate != null && day != null && birthDate.plusYears(ADULT_AGE).isAfter(day);
	}

	/**
	 * The amounts as entered are the gross on an income jobbstimulans applies to; the counted amounts are what
	 * jobbstimulans leaves.
	 */
	private static NormCalculationIncome toIncome(final ObjectNode row, final JsonNode calculation, final JsonNode incomeTypes) {
		final var jobStimulusType = typeOf(incomeTypes, row.path(INCOME_CODE)).filter(type -> truthy(type, "isJobStimulus")).isPresent();
		return NormCalculationIncome.create()
			.withRowId(idOf(row.path(INCOME_CODE)))
			.withTypeId(integerOrNull(row, INCOME_CODE))
			.withTypeName(text(row, "incomeType"))
			.withAmountApplicant(toAmount(enteredAmount(row, incomeTypes, AMOUNT_APPLICANT, GROSS_AMOUNT_APPLICANT)))
			.withAmountCoApplicant(toAmount(enteredAmount(row, incomeTypes, AMOUNT_CO_APPLICANT, GROSS_AMOUNT_CO_APPLICANT)))
			.withCountedApplicant(decimal(row, AMOUNT_APPLICANT).orElse(null))
			.withCountedCoApplicant(decimal(row, AMOUNT_CO_APPLICANT).orElse(null))
			.withApplicantJobStimulus(jobStimulusType && isTrue(calculation, HAS_APPLICANT_JOB_STIMULI))
			.withCoApplicantJobStimulus(jobStimulusType && isTrue(calculation, HAS_CO_APPLICANT_JOB_STIMULI))
			.withApplicantDate(toDate(text(row, "applicantSearchDate")))
			.withCoApplicantDate(toDate(text(row, "coApplicantSearchDate")))
			.withNote(textOrNull(row, "applicantNote"));
	}

	/** The rows Lifecare keeps, with ids counted over the whole list so a change finds them again. */
	private static List<NormCalculationExpense> toExpenses(final List<ObjectNode> rows, final String prefix) {
		final var ids = expenseRowIds(rows, prefix);
		return IntStream.range(0, rows.size())
			.filter(index -> keepsExpense(rows.get(index)))
			.mapToObj(index -> NormCalculationExpense.create()
				.withRowId(ids.get(index))
				.withTypeId(integerOrNull(rows.get(index), "expenseCode"))
				.withTypeName(text(rows.get(index), "expenseType"))
				.withAppliedAmount(decimal(rows.get(index), APPLIED_AMOUNT).orElse(null))
				.withApprovedAmount(decimal(rows.get(index), APPROVED_AMOUNT).orElse(null))
				.withNote(textOrNull(rows.get(index), "note")))
			.toList();
	}

	private static List<NormCalculationCatalogueEntry> toEntries(final JsonNode types) {
		return elements(types).stream().filter(type -> truthy(type, "isActive")).map(type -> toEntry(type, "id", text(type, "text"))).toList();
	}

	private static NormCalculationCatalogueEntry toEntry(final JsonNode node, final String idField, final String name) {
		return NormCalculationCatalogueEntry.create().withId(integerOrNull(node, idField)).withName(name);
	}

	/** A norm row the way Lifecare's list names it: its name and monthly amount, e.g. Make/maka/sambo 3550.00. */
	static String toNormRowLabel(final JsonNode row) {
		final var name = textOrEmpty(row, "name");
		final var monthly = row.path("monthlyAmount");
		if (monthly.isNumber() && !NAME_WITH_AMOUNT.matcher(name).find()) {
			return name + " " + String.format(Locale.ROOT, "%.2f", monthly.doubleValue());
		}
		return name;
	}

	private static BigDecimal toAmount(final JsonNode value) {
		if (value.isNumber()) {
			return value.decimalValue();
		}
		return null;
	}

	private static LocalDate toDate(final String value) {
		return Optional.ofNullable(value)
			.filter(day -> ISO_DAY.matcher(day).find())
			.map(day -> LocalDate.parse(day.substring(0, 10)))
			.orElse(null);
	}
}
