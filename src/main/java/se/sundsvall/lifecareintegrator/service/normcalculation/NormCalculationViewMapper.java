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
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationExpense;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationIncome;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationSummary;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNormRow;

import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.enteredApplicantAmount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.enteredCoApplicantAmount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.expensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.findType;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.incomesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.listOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normRowsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.specialExpensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.EXPENSE_PREFIX;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.SPECIAL_EXPENSE_PREFIX;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.expenseRowIds;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.keepsExpense;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.memberRowId;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.toRowId;

/**
 * A calculation as Lifecare answers it, as the typed view. Members go with their party id, never their personnummer,
 * and only the rows Lifecare keeps are shown, with the row ids a change names.
 */
final class NormCalculationViewMapper {

	static final String ROLE_APPLICANT = "applicant";
	static final String ROLE_CO_APPLICANT = "coApplicant";
	static final String ROLE_VISITATION_CHILD = "visitationChild";
	static final String ROLE_CHILD = "child";

	private static final int RELATION_TYPE_COUPLE = 1;
	private static final int ADULT_AGE = 18;
	private static final Pattern ISO_DAY = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}");
	private static final Pattern NAME_WITH_AMOUNT = Pattern.compile("\\d+[.,]\\d{2}$");

	private NormCalculationViewMapper() {}

	/** The personnummer of the calculation's members, for the party id lookup. */
	static List<String> toPersonNumbers(final LifecareCalculation calculation) {
		return personsOf(calculation).stream().map(LifecareCalculationPerson::personId).filter(Objects::nonNull).distinct().toList();
	}

	/**
	 * The calculation as the view.
	 *
	 * @param  calculation            the calculation as Lifecare answers it
	 * @param  incomeTypes            Lifecare's income type catalogue, which says what jobbstimulans applies to
	 * @param  partyIdsByPersonNumber the members' party ids
	 * @return                        the view
	 */
	static NormCalculation toNormCalculation(final LifecareCalculation calculation, final List<LifecareCalculationType> incomeTypes,
		final Map<String, String> partyIdsByPersonNumber) {
		final var persons = personsOf(calculation);
		final var periodStart = toDate(calculation.startDate());
		return NormCalculation.create()
			.withCalculationId(calculation.calculationId())
			.withServiceId(calculation.serviceId())
			.withNormId(calculation.normId())
			.withNormName(calculation.normText())
			.withDate(toDate(calculation.date()))
			.withStartDate(toDate(calculation.startDate()))
			.withEndDate(toDate(calculation.endDate()))
			.withFinalized(Boolean.TRUE.equals(calculation.isFinalized()))
			.withUpdated(toTextOrNull(calculation.updateTimestamp()))
			.withCustomHouseholdSize(Boolean.TRUE.equals(calculation.hasCustomHouseholdSize()))
			.withHouseholdSize(calculation.householdSize())
			.withApplicantJobStimulus(Boolean.TRUE.equals(calculation.hasApplicantJobStimuli()))
			.withCoApplicantJobStimulus(Boolean.TRUE.equals(calculation.hasCoApplicantJobStimuli()))
			.withAmountForHouseholdSize(calculation.amountForHouseholdSize())
			.withCommonHouseholdCost(calculation.commonHouseholdCost())
			.withIncomeSum(calculation.sumInk())
			.withExpenseSum(calculation.sumUtg())
			.withSpecialExpenseSum(calculation.sumSpec())
			.withSummary(toSummary(calculation.calculationSummary()))
			.withMembers(IntStream.range(0, persons.size()).mapToObj(index -> toMember(persons.get(index), index, periodStart, partyIdsByPersonNumber)).toList())
			.withIncomes(incomesOf(calculation).stream().filter(CalculationRowChanges::keepsIncome).map(row -> toIncome(row, calculation, incomeTypes)).toList())
			.withExpenses(toExpenses(expensesOf(calculation), EXPENSE_PREFIX))
			.withSpecialExpenses(toExpenses(specialExpensesOf(calculation), SPECIAL_EXPENSE_PREFIX));
	}

	/**
	 * What a calculation may name, from GetCalculationForEdit's or GetProposalService's answer: the norms, the
	 * calculation's norm rows and the types. A proposal has no norm rows.
	 *
	 * @param  answer GetCalculationForEdit's or GetProposalService's answer
	 * @return        the catalogue
	 */
	static NormCalculationCatalogue toCatalogue(final LifecareCalculationForEdit answer) {
		return NormCalculationCatalogue.create()
			.withNorms(listOf(answer.norms()).stream().map(norm -> toEntry(norm.normId(), norm.name())).toList())
			.withNormRows(Optional.ofNullable(answer.calculation()).map(CalculationPlacement::normRowsOf).orElse(List.of()).stream()
				.map(row -> toEntry(row.rowId(), toNormRowLabel(row)))
				.toList())
			.withIncomeTypes(toEntries(answer.incomeTypes()))
			.withExpenseTypes(toEntries(answer.expenseTypes()))
			.withSpecialExpenseTypes(toEntries(answer.specialExpenseTypes()));
	}

	static List<LatestNormCalculation> toLatestNormCalculations(final List<LifecareListedCalculation> listed) {
		return listed.stream()
			.map(calculation -> LatestNormCalculation.create()
				.withCalculationId(calculation.calculationId())
				.withFinalized(Boolean.TRUE.equals(calculation.isFinalized())))
			.toList();
	}

	/** Lifecare signs what reduces the result negative; the view carries those as amounts. */
	private static NormCalculationSummary toSummary(final LifecareCalculationSummary summary) {
		if (summary == null) {
			return null;
		}
		return NormCalculationSummary.create()
			.withIncome(summary.income())
			.withJobStimulus(summary.jobStimulus())
			.withJobStimulusDeduction(summary.jobStimulusDeduction())
			.withNorm(Optional.ofNullable(summary.norm()).map(BigDecimal::negate).orElse(null))
			.withFamilyCost(summary.familyCost())
			.withCommonHouseholdCost(summary.commonHouseholdCost())
			.withExpenses(Optional.ofNullable(summary.expences()).map(BigDecimal::negate).orElse(null))
			.withSum(summary.sum())
			.withSpecialExpenses(summary.specialPurpose())
			.withResult(summary.balance());
	}

	private static NormCalculationMember toMember(final LifecareCalculationPerson person, final int index, final LocalDate periodStart,
		final Map<String, String> partyIdsByPersonNumber) {
		return NormCalculationMember.create()
			.withRowId(memberRowId(person, index))
			.withPartyId(Optional.ofNullable(person.personId()).map(partyIdsByPersonNumber::get).orElse(null))
			.withName(toTextOrNull(person.name()))
			.withRole(toRole(person, index, periodStart))
			.withIncluded(Boolean.TRUE.equals(person.included()))
			.withDays(person.deviationDays())
			.withNormRowId(Optional.ofNullable(person.normRowId()).filter(id -> id > 0).orElse(null))
			.withNormRowName(toTextOrNull(person.normRow()))
			.withAmount(person.amount())
			.withDeviationFromDate(toDate(person.deviationFromDate()))
			.withDeviationToDate(toDate(person.deviationToDate()));
	}

	/**
	 * Lifecare has no roles on a calculation: the first member is the applicant, a member Lifecare has as half of the
	 * couple (relationType 1) the co-applicant, a bonus child a visitation child, and anyone else under 18 at the start of
	 * the period a child.
	 */
	private static String toRole(final LifecareCalculationPerson person, final int index, final LocalDate periodStart) {
		if (index == 0) {
			return ROLE_APPLICANT;
		}
		if (Objects.equals(person.relationType(), RELATION_TYPE_COUPLE)) {
			return ROLE_CO_APPLICANT;
		}
		if (person.isBonusChild()) {
			return ROLE_VISITATION_CHILD;
		}
		if (isMinorOn(toDate(person.birthDate()), periodStart)) {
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
	private static NormCalculationIncome toIncome(final LifecareCalculationIncome row, final LifecareCalculation calculation, final List<LifecareCalculationType> incomeTypes) {
		final var jobStimulusType = findType(incomeTypes, row.incomeCode()).filter(CalculationPlacement::isJobStimulus).isPresent();
		return NormCalculationIncome.create()
			.withRowId(toRowId(row.incomeCode()))
			.withTypeId(row.incomeCode())
			.withTypeName(row.incomeType())
			.withAmountApplicant(enteredApplicantAmount(row, incomeTypes))
			.withAmountCoApplicant(enteredCoApplicantAmount(row, incomeTypes))
			.withCountedApplicant(row.amountApplicant())
			.withCountedCoApplicant(row.amountCoApplicant())
			.withApplicantJobStimulus(jobStimulusType && Boolean.TRUE.equals(calculation.hasApplicantJobStimuli()))
			.withCoApplicantJobStimulus(jobStimulusType && Boolean.TRUE.equals(calculation.hasCoApplicantJobStimuli()))
			.withApplicantDate(toDate(row.applicantSearchDate()))
			.withCoApplicantDate(toDate(row.coApplicantSearchDate()))
			.withNote(toTextOrNull(row.applicantNote()));
	}

	/** The rows Lifecare keeps, with ids counted over the whole list so a change finds them again. */
	private static List<NormCalculationExpense> toExpenses(final List<LifecareCalculationExpense> rows, final String prefix) {
		final var ids = expenseRowIds(rows, prefix);
		return IntStream.range(0, rows.size())
			.filter(index -> keepsExpense(rows.get(index)))
			.mapToObj(index -> NormCalculationExpense.create()
				.withRowId(ids.get(index))
				.withTypeId(rows.get(index).expenseCode())
				.withTypeName(rows.get(index).expenseType())
				.withAppliedAmount(rows.get(index).appliedAmount())
				.withApprovedAmount(rows.get(index).approvedAmount())
				.withNote(toTextOrNull(rows.get(index).note())))
			.toList();
	}

	private static List<NormCalculationCatalogueEntry> toEntries(final List<LifecareCalculationType> types) {
		return listOf(types).stream().filter(type -> Boolean.TRUE.equals(type.isActive())).map(type -> toEntry(type.id(), type.text())).toList();
	}

	private static NormCalculationCatalogueEntry toEntry(final Integer id, final String name) {
		return NormCalculationCatalogueEntry.create().withId(id).withName(name);
	}

	/** A norm row the way Lifecare's list names it: its name and monthly amount, e.g. Make/maka/sambo 3550.00. */
	static String toNormRowLabel(final LifecareNormRow row) {
		final var name = Optional.ofNullable(row.name()).orElse("");
		if (row.monthlyAmount() != null && !NAME_WITH_AMOUNT.matcher(name).find()) {
			return name + " " + String.format(Locale.ROOT, "%.2f", row.monthlyAmount().doubleValue());
		}
		return name;
	}

	/** A text Lifecare answers, null when it is empty. */
	private static String toTextOrNull(final String value) {
		return Optional.ofNullable(value).filter(text -> !text.isEmpty()).orElse(null);
	}

	private static LocalDate toDate(final String value) {
		return Optional.ofNullable(value)
			.filter(day -> ISO_DAY.matcher(day).find())
			.map(day -> LocalDate.parse(day.substring(0, 10)))
			.orElse(null);
	}
}
