package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationHeaderChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberChange;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationExpense;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationIncome;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNormRow;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNormShared;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.withField;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.sameName;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.toNewExpenseRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.toNewIncomeRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.expensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.findNormRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.incomesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isIncluded;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isPlaced;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.listOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.members;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normRowName;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normSharedOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.specialExpensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.toLifecareAmount;

/**
 * The changes a client makes to a calculation saved in Lifecare, made on the calculation read for edit. Lifecare has no
 * row ids: an income is named by its type id, an expense by its list, type id and occurrence, a member by its
 * personKey. A removed row goes to 0, which Lifecare drops on save. Every method answers a changed copy of the
 * calculation it is handed.
 */
final class CalculationRowChanges {

	static final String ACTION_ADD = "add";
	static final String ACTION_CHANGE = "change";
	static final String ACTION_REMOVE = "remove";
	static final String EXPENSE_PREFIX = "E";
	static final String SPECIAL_EXPENSE_PREFIX = "S";
	static final String NO_SUCH_ROW = "The calculation has no row '%s'. Read it again";
	static final String NO_INCOME_TYPE = "Lifecare offers no income type named '%s'";
	static final String INCOME_PRESENT = "The calculation already has an income of type '%s'. Change that row instead";
	static final String NO_EXPENSE_TYPE = "Lifecare offers no expense type with id %s";
	static final String NO_NORM = "Lifecare offers no norm with id %s";
	static final String NO_NORM_ROW = "The calculation's norm has no norm row with id %s";
	static final String NO_HOUSEHOLD_SIZE = "Give the household's own size";
	static final String NO_ROW_ID = "Give the row to change or remove";
	static final String NO_TYPE = "Give the type to add";
	static final String UNKNOWN_ACTION = "Unknown action '%s'";

	private CalculationRowChanges() {}

	/**
	 * The shared cost a household size gives, and how the members' share of it is taken.
	 *
	 * @param normShared the norm's shared row for the size
	 * @param size       the household size
	 * @param members    the members included
	 */
	record SharedCost(LifecareNormShared normShared, int size, int members) {

		/**
		 * The members' share: the amount times the members over the household size (2 030 x 3/4 = 1 523).
		 *
		 * @param  amount what Lifecare counts for a household of the size
		 * @return        the share
		 */
		long share(final double amount) {
			return Math.round(amount * members / size);
		}
	}

	/** Whether Lifecare keeps the income: one with every amount 0 it drops. */
	static boolean keepsIncome(final LifecareCalculationIncome row) {
		return isNotZero(row.amountApplicant()) || isNotZero(row.amountCoApplicant());
	}

	/** Whether Lifecare keeps the expense: one with every amount 0 it drops. */
	static boolean keepsExpense(final LifecareCalculationExpense row) {
		return isNotZero(row.appliedAmount()) || isNotZero(row.approvedAmount());
	}

	/** Whether the amount is other than 0 or no amount at all (the JavaScript {@code !== 0}). */
	private static boolean isNotZero(final BigDecimal amount) {
		return amount == null || amount.signum() != 0;
	}

	/** An id as text, empty when there is none. */
	static String toRowId(final Integer id) {
		return Optional.ofNullable(id).map(String::valueOf).orElse("");
	}

	// ---- incomes ---------------------------------------------------------------------------------------------------

	static LifecareCalculation changeIncome(final LifecareCalculation calculation, final List<LifecareCalculationType> types, final NormCalculationIncomeChange change) {
		requireRowIdUnlessAdding(change.getAction(), change.getRowId());
		return switch (change.getAction()) {
			case ACTION_ADD -> addIncome(calculation, types, change);
			case ACTION_CHANGE -> withIncomeFields(calculation, change.getRowId(), change);
			case ACTION_REMOVE -> withIncomeFields(calculation, change.getRowId(), NormCalculationIncomeChange.create());
			default -> throw Problem.valueOf(BAD_REQUEST, UNKNOWN_ACTION.formatted(change.getAction()));
		};
	}

	/** Adds an income of a type from Lifecare's catalogue, by name. A type already on the calculation is refused. */
	private static LifecareCalculation addIncome(final LifecareCalculation calculation, final List<LifecareCalculationType> types, final NormCalculationIncomeChange change) {
		if (!StringUtils.hasText(change.getTypeName())) {
			throw Problem.valueOf(BAD_REQUEST, NO_TYPE);
		}
		final var type = types.stream()
			.filter(candidate -> Boolean.TRUE.equals(candidate.isActive()) && sameName(candidate.text(), change.getTypeName()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_INCOME_TYPE.formatted(change.getTypeName())));
		final var incomes = incomesOf(calculation);
		if (incomes.stream().anyMatch(row -> Objects.equals(row.incomeCode(), type.id()) && keepsIncome(row))) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, INCOME_PRESENT.formatted(type.text()));
		}
		final var rows = new ArrayList<>(incomes.stream().filter(row -> !Objects.equals(row.incomeCode(), type.id())).toList());
		rows.add(withIncomeFields(toNewIncomeRow(calculation.calculationId(), type), change));
		return calculation.withIncomes(rows);
	}

	/** Sets the fields on the income row; a change without fields takes the row to 0, which removes it. */
	private static LifecareCalculation withIncomeFields(final LifecareCalculation calculation, final String rowId, final NormCalculationIncomeChange change) {
		final var incomes = incomesOf(calculation);
		if (incomes.stream().noneMatch(row -> isIncome(row, rowId))) {
			throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(rowId));
		}
		return calculation.withIncomes(incomes.stream().map(row -> {
			if (isIncome(row, rowId)) {
				return withIncomeFields(row, change);
			}
			return row;
		}).toList());
	}

	private static boolean isIncome(final LifecareCalculationIncome row, final String rowId) {
		return toRowId(row.incomeCode()).equals(rowId);
	}

	/** Each side's amount goes as both counted and gross; jobbstimulans counts it down afterwards. */
	private static LifecareCalculationIncome withIncomeFields(final LifecareCalculationIncome row, final NormCalculationIncomeChange change) {
		final var applicant = toAmount(change.getAmountApplicant());
		final var coApplicant = toAmount(change.getAmountCoApplicant());
		return row.withAmounts(applicant, coApplicant)
			.withGrossAmounts(applicant, coApplicant)
			.withNoteAndDates(change.getNote(), toLifecareDay(change.getApplicantDate()), toLifecareDay(change.getCoApplicantDate()));
	}

	// ---- expenses --------------------------------------------------------------------------------------------------

	/** Each expense row's id: its list and type id, with the occurrence when the type repeats (E-3, E-3-2). */
	static List<String> expenseRowIds(final List<LifecareCalculationExpense> rows, final String prefix) {
		final var seen = new HashMap<String, Integer>();
		return rows.stream().map(row -> {
			final var code = toRowId(row.expenseCode());
			final var occurrence = seen.merge(code, 1, Integer::sum);
			final var id = prefix + "-" + code;
			if (occurrence == 1) {
				return id;
			}
			return id + "-" + occurrence;
		}).toList();
	}

	static LifecareCalculation changeExpense(final LifecareCalculation calculation, final LifecareCalculationForEdit forEdit, final NormCalculationExpenseChange change) {
		requireRowIdUnlessAdding(change.getAction(), change.getRowId());
		return switch (change.getAction()) {
			case ACTION_ADD -> addExpense(calculation, forEdit, change);
			case ACTION_CHANGE -> withExpenseFields(calculation, change.getRowId(), change);
			case ACTION_REMOVE -> withExpenseFields(calculation, change.getRowId(), NormCalculationExpenseChange.create().withAppliedAmount(BigDecimal.ZERO).withApprovedAmount(BigDecimal.ZERO));
			default -> throw Problem.valueOf(BAD_REQUEST, UNKNOWN_ACTION.formatted(change.getAction()));
		};
	}

	/** Adds an expense or a special expense of a type from Lifecare's catalogue, by id. */
	private static LifecareCalculation addExpense(final LifecareCalculation calculation, final LifecareCalculationForEdit forEdit, final NormCalculationExpenseChange change) {
		if (change.getTypeId() == null) {
			throw Problem.valueOf(BAD_REQUEST, NO_TYPE);
		}
		final var special = Boolean.TRUE.equals(change.getSpecial());
		final List<LifecareCalculationType> types;
		if (special) {
			types = listOf(forEdit.specialExpenseTypes());
		} else {
			types = listOf(forEdit.expenseTypes());
		}
		final var type = types.stream()
			.filter(candidate -> Boolean.TRUE.equals(candidate.isActive()) && Objects.equals(candidate.id(), change.getTypeId()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_EXPENSE_TYPE.formatted(change.getTypeId())));
		final var approved = Optional.ofNullable(change.getApprovedAmount()).or(() -> Optional.ofNullable(change.getAppliedAmount())).orElse(BigDecimal.ZERO);
		final var applied = Optional.ofNullable(change.getAppliedAmount()).orElse(approved);
		final var row = toNewExpenseRow(type).withEntries(toLifecareAmount(applied), toLifecareAmount(approved), change.getNote());
		if (special) {
			return calculation.withExpenses(calculation.calculationExpenses(), withRowAdded(specialExpensesOf(calculation), row));
		}
		return calculation.withExpenses(withRowAdded(expensesOf(calculation), row), calculation.calculationSpecialExpenses());
	}

	private static List<LifecareCalculationExpense> withRowAdded(final List<LifecareCalculationExpense> rows, final LifecareCalculationExpense row) {
		final var added = new ArrayList<>(rows);
		added.add(row);
		return added;
	}

	/** Sets the amounts and the note given on the expense row; what is not given stays as it is. */
	private static LifecareCalculation withExpenseFields(final LifecareCalculation calculation, final String rowId, final NormCalculationExpenseChange change) {
		final var prefix = Optional.ofNullable(rowId).map(id -> id.split("-", 2)[0]).orElse("");
		if (EXPENSE_PREFIX.equals(prefix)) {
			return calculation.withExpenses(withExpenseFields(expensesOf(calculation), prefix, rowId, change), calculation.calculationSpecialExpenses());
		}
		if (SPECIAL_EXPENSE_PREFIX.equals(prefix)) {
			return calculation.withExpenses(calculation.calculationExpenses(), withExpenseFields(specialExpensesOf(calculation), prefix, rowId, change));
		}
		throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(rowId));
	}

	private static List<LifecareCalculationExpense> withExpenseFields(final List<LifecareCalculationExpense> rows, final String prefix, final String rowId,
		final NormCalculationExpenseChange change) {
		final var index = expenseRowIds(rows, prefix).indexOf(rowId);
		if (index < 0) {
			throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(rowId));
		}
		final var row = rows.get(index);
		final var changed = new ArrayList<>(rows);
		changed.set(index, row.withEntries(
			Optional.ofNullable(change.getAppliedAmount()).map(CalculationPlacement::toLifecareAmount).orElse(row.appliedAmount()),
			Optional.ofNullable(change.getApprovedAmount()).map(CalculationPlacement::toLifecareAmount).orElse(row.approvedAmount()),
			Optional.ofNullable(change.getNote()).orElse(row.note())));
		return changed;
	}

	// ---- members ---------------------------------------------------------------------------------------------------

	/** A member's id on the calculation: Lifecare's personKey, or its place for one not saved yet. */
	static String memberRowId(final LifecareCalculationPerson person, final int index) {
		if (Optional.ofNullable(person.personKey()).orElse(0) > 0) {
			return String.valueOf(person.personKey());
		}
		return "new-" + (index + 1);
	}

	/** Sets the member's days in the household and norm row. No days means the whole period. */
	static LifecareCalculation changeMember(final LifecareCalculation calculation, final NormCalculationMemberChange change) {
		final var persons = new ArrayList<>(personsOf(calculation));
		var index = 0;
		while (index < persons.size() && !memberRowId(persons.get(index), index).equals(change.getRowId())) {
			index++;
		}
		if (index == persons.size()) {
			throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(change.getRowId()));
		}
		Optional<LifecareNormRow> row = Optional.empty();
		if (change.getNormRowId() != null) {
			row = Optional.of(findNormRow(calculation, change.getNormRowId())
				.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_NORM_ROW.formatted(change.getNormRowId()))));
		}
		final var member = persons.get(index).withDeviationDays(change.getDays());
		persons.set(index, row
			.map(found -> member.withPlacement(found.rowId(), normRowName(Optional.ofNullable(found.name()).orElse("")), member.amount()))
			.orElse(member));
		return calculation.withPersons(persons);
	}

	/**
	 * Whether a member already on the calculation has other days or another norm row than before: Lifecare then counts its
	 * amount again. A member just taken in has the amount Lifecare placed it with.
	 */
	static boolean needsRecount(final LifecareCalculation before, final LifecareCalculationPerson member) {
		final var previous = personsOf(before).stream().filter(candidate -> Objects.equals(candidate.personId(), member.personId())).findFirst();
		return previous.isPresent()
			&& isIncluded(member)
			&& isPlaced(member)
			&& (!Objects.equals(previous.get().normRowId(), member.normRowId())
				|| !Objects.equals(previous.get().deviationDays(), member.deviationDays()));
	}

	// ---- header ----------------------------------------------------------------------------------------------------

	/**
	 * Changes the norm, and the household's own size or takes it off so the members count. A size given without the flag
	 * is an own size. An own size is saved for the household's coming calculations too, as Lifecare's web app does when its
	 * question about that is answered yes.
	 */
	static LifecareCalculation changeHeader(final LifecareCalculation calculation, final LifecareCalculationForEdit forEdit, final NormCalculationHeaderChange change) {
		var changed = calculation;
		if (change.getNormId() != null && !Objects.equals(calculation.normId(), change.getNormId())) {
			final var norm = listOf(forEdit.norms()).stream()
				.filter(candidate -> Objects.equals(candidate.normId(), change.getNormId()))
				.findFirst()
				.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_NORM.formatted(change.getNormId())));
			changed = changed.withNorm(norm.normId(), norm.name());
		}
		if (change.getCustomHouseholdSize() == null && change.getHouseholdSize() == null) {
			return changed;
		}
		final var custom = Optional.ofNullable(change.getCustomHouseholdSize()).orElseGet(() -> change.getHouseholdSize() != null);
		if (custom && change.getHouseholdSize() == null) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NO_HOUSEHOLD_SIZE);
		}
		if (custom) {
			changed = changed.withHouseholdSize(change.getHouseholdSize(), true);
		} else {
			changed = changed.withHouseholdSize(members(changed), false);
		}
		return changed.withOther(withField(changed.other(), "saveHouseholdSize", custom));
	}

	// ---- shared costs ----------------------------------------------------------------------------------------------

	/** Whether the norm, the household size or the members counted changed: the shared costs then change too. */
	static boolean householdSizeChanged(final LifecareCalculation before, final LifecareCalculation after) {
		return !Objects.equals(before.normId(), after.normId())
			|| sharedSize(before) != sharedSize(after)
			|| members(before) != members(after);
	}

	/** The norm's shared row for the household's size, and the members' share. Empty when the norm has no such row. */
	static Optional<SharedCost> sharedCostShare(final LifecareCalculation calculation) {
		final var size = sharedSize(calculation);
		final var members = members(calculation);
		if (size == 0) {
			return Optional.empty();
		}
		return normSharedOf(calculation).stream()
			.filter(row -> Objects.equals(row.noOfMembers(), size))
			.findFirst()
			.map(normShared -> new SharedCost(normShared, size, members));
	}

	/** The household size the shared costs are counted on: the own size when there is one, else the members. */
	private static int sharedSize(final LifecareCalculation calculation) {
		final var own = Optional.ofNullable(calculation.householdSize()).orElse(0);
		if (Boolean.TRUE.equals(calculation.hasCustomHouseholdSize()) && own > 0) {
			return own;
		}
		return members(calculation);
	}

	private static void requireRowIdUnlessAdding(final String action, final String rowId) {
		if (!ACTION_ADD.equals(action) && !StringUtils.hasText(rowId)) {
			throw Problem.valueOf(BAD_REQUEST, NO_ROW_ID);
		}
	}

	private static BigDecimal toAmount(final BigDecimal amount) {
		return toLifecareAmount(Optional.ofNullable(amount).orElse(BigDecimal.ZERO));
	}

	/** A date as Lifecare stores it; empty when there is none. */
	private static String toLifecareDay(final LocalDate date) {
		return Optional.ofNullable(date).map(LocalDate::toString).orElse("");
	}
}
