package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationHeaderChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberChange;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.INCOMES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.PERSONS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.SPECIAL_EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.sameName;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.NODES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.array;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.elements;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.find;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.hasNumber;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.idOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integer;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integerOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.notZero;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.numberNode;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.orNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.same;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.text;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.truthy;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.DEVIATION_DAYS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.GROSS_AMOUNT_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.HAS_CUSTOM_HOUSEHOLD_SIZE;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.HOUSEHOLD_SIZE;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.INCLUDED;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.INCOME_CODE;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ROW;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ROW_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.PERSON_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.ROW_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.members;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normRowName;

/**
 * The changes a client makes to a calculation saved in Lifecare, made on the tree read for edit. Lifecare has no row
 * ids: an income is named by its type id, an expense by its list, type id and occurrence, a member by its personKey. A
 * removed row goes to 0, which Lifecare drops on save. Every method changes the calculation it is handed.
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

	private static final String APPLIED_AMOUNT = "appliedAmount";
	private static final String APPROVED_AMOUNT = "approvedAmount";
	private static final String EXPENSE_CODE = "expenseCode";
	private static final String NOTE = "note";
	private static final String TEXT = "text";
	private static final String IS_ACTIVE = "isActive";

	private CalculationRowChanges() {}

	/**
	 * The shared cost a household size gives, and how the members' share of it is taken.
	 *
	 * @param normShared the norm's shared row for the size
	 * @param size       the household size
	 * @param members    the members included
	 */
	record SharedCost(JsonNode normShared, int size, int members) {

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
	static boolean keepsIncome(final JsonNode row) {
		return notZero(row, AMOUNT_APPLICANT) || notZero(row, AMOUNT_CO_APPLICANT);
	}

	/** Whether Lifecare keeps the expense: one with every amount 0 it drops. */
	static boolean keepsExpense(final JsonNode row) {
		return notZero(row, APPLIED_AMOUNT) || notZero(row, APPROVED_AMOUNT);
	}

	// ---- incomes ---------------------------------------------------------------------------------------------------

	static ObjectNode changeIncome(final ObjectNode calculation, final JsonNode types, final NormCalculationIncomeChange change) {
		requireRowIdUnlessAdding(change.getAction(), change.getRowId());
		return switch (change.getAction()) {
			case ACTION_ADD -> addIncome(calculation, types, change);
			case ACTION_CHANGE -> withIncomeFields(calculation, change.getRowId(), change);
			case ACTION_REMOVE -> withIncomeFields(calculation, change.getRowId(), NormCalculationIncomeChange.create());
			default -> throw Problem.valueOf(BAD_REQUEST, UNKNOWN_ACTION.formatted(change.getAction()));
		};
	}

	/** Adds an income of a type from Lifecare's catalogue, by name. A type already on the calculation is refused. */
	private static ObjectNode addIncome(final ObjectNode calculation, final JsonNode types, final NormCalculationIncomeChange change) {
		if (!StringUtils.hasText(change.getTypeName())) {
			throw Problem.valueOf(BAD_REQUEST, NO_TYPE);
		}
		final var type = elements(types).stream()
			.filter(candidate -> truthy(candidate, IS_ACTIVE) && sameName(text(candidate, TEXT), change.getTypeName()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_INCOME_TYPE.formatted(change.getTypeName())));
		final var code = type.path("id");
		final var incomes = objects(calculation, INCOMES);
		if (incomes.stream().anyMatch(row -> same(row.path(INCOME_CODE), code) && keepsIncome(row))) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, INCOME_PRESENT.formatted(text(type, TEXT)));
		}
		final var rows = new ArrayList<>(incomes.stream().filter(row -> !same(row.path(INCOME_CODE), code)).toList());
		final var row = NODES.objectNode();
		row.set("calculationId", orNull(calculation.path("calculationId")).deepCopy());
		row.put("serialNumber", 0);
		row.set("incomeType", type.path(TEXT).deepCopy());
		row.put(AMOUNT_APPLICANT, 0);
		row.put("applicantSearchDate", "");
		row.putNull("applicantNote");
		row.put(AMOUNT_CO_APPLICANT, 0);
		row.put("coApplicantSearchDate", "");
		row.put(GROSS_AMOUNT_APPLICANT, 0);
		row.put(GROSS_AMOUNT_CO_APPLICANT, 0);
		row.set(INCOME_CODE, code.deepCopy());
		row.put("changeable", true);
		row.put("isValid", true);
		applyIncomeFields(row, change);
		rows.add(row);
		calculation.set(INCOMES, array(rows));
		return calculation;
	}

	/** Sets the fields on the income row; a change without fields takes the row to 0, which removes it. */
	private static ObjectNode withIncomeFields(final ObjectNode calculation, final String rowId, final NormCalculationIncomeChange change) {
		final var rows = objects(calculation, INCOMES).stream().filter(row -> idOf(row.path(INCOME_CODE)).equals(rowId)).toList();
		if (rows.isEmpty()) {
			throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(rowId));
		}
		rows.forEach(row -> applyIncomeFields(row, change));
		return calculation;
	}

	/** Each side's amount goes as both counted and gross; jobbstimulans counts it down afterwards. */
	private static void applyIncomeFields(final ObjectNode row, final NormCalculationIncomeChange change) {
		row.set(AMOUNT_APPLICANT, amountNode(change.getAmountApplicant()));
		row.set(GROSS_AMOUNT_APPLICANT, amountNode(change.getAmountApplicant()));
		row.put("applicantSearchDate", lifecareDay(change.getApplicantDate()));
		row.set(AMOUNT_CO_APPLICANT, amountNode(change.getAmountCoApplicant()));
		row.set(GROSS_AMOUNT_CO_APPLICANT, amountNode(change.getAmountCoApplicant()));
		row.put("coApplicantSearchDate", lifecareDay(change.getCoApplicantDate()));
		row.put("applicantNote", change.getNote());
	}

	// ---- expenses --------------------------------------------------------------------------------------------------

	/** Each expense row's id: its list and type id, with the occurrence when the type repeats (E-3, E-3-2). */
	static List<String> expenseRowIds(final List<ObjectNode> rows, final String prefix) {
		final var seen = new HashMap<String, Integer>();
		return rows.stream().map(row -> {
			final var code = idOf(row.path(EXPENSE_CODE));
			final var occurrence = seen.merge(code, 1, Integer::sum);
			final var id = prefix + "-" + code;
			if (occurrence == 1) {
				return id;
			}
			return id + "-" + occurrence;
		}).toList();
	}

	static ObjectNode changeExpense(final ObjectNode calculation, final JsonNode forEdit, final NormCalculationExpenseChange change) {
		requireRowIdUnlessAdding(change.getAction(), change.getRowId());
		return switch (change.getAction()) {
			case ACTION_ADD -> addExpense(calculation, forEdit, change);
			case ACTION_CHANGE -> withExpenseFields(calculation, change.getRowId(), change);
			case ACTION_REMOVE -> withExpenseFields(calculation, change.getRowId(), NormCalculationExpenseChange.create().withAppliedAmount(BigDecimal.ZERO).withApprovedAmount(BigDecimal.ZERO));
			default -> throw Problem.valueOf(BAD_REQUEST, UNKNOWN_ACTION.formatted(change.getAction()));
		};
	}

	/** Adds an expense or a special expense of a type from Lifecare's catalogue, by id. */
	private static ObjectNode addExpense(final ObjectNode calculation, final JsonNode forEdit, final NormCalculationExpenseChange change) {
		if (change.getTypeId() == null) {
			throw Problem.valueOf(BAD_REQUEST, NO_TYPE);
		}
		final var special = Boolean.TRUE.equals(change.getSpecial());
		final JsonNode types;
		final String list;
		if (special) {
			types = forEdit.path("specialExpenseTypes");
			list = SPECIAL_EXPENSES;
		} else {
			types = forEdit.path("expenseTypes");
			list = EXPENSES;
		}
		final var type = elements(types).stream()
			.filter(candidate -> truthy(candidate, IS_ACTIVE) && hasNumber(candidate, "id", change.getTypeId()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_EXPENSE_TYPE.formatted(change.getTypeId())));
		final var approved = Optional.ofNullable(change.getApprovedAmount()).or(() -> Optional.ofNullable(change.getAppliedAmount())).orElse(BigDecimal.ZERO);
		final var rows = new ArrayList<>(objects(calculation, list));
		final var row = NODES.objectNode();
		row.set(EXPENSE_CODE, type.path("id").deepCopy());
		row.set("expenseType", type.path(TEXT).deepCopy());
		row.set(APPLIED_AMOUNT, numberNode(Optional.ofNullable(change.getAppliedAmount()).orElse(approved)));
		row.set(APPROVED_AMOUNT, numberNode(approved));
		row.put(NOTE, change.getNote());
		row.put("changeable", true);
		row.put("markForCopy", false);
		row.put("showMarkForCopy", false);
		rows.add(row);
		calculation.set(list, array(rows));
		return calculation;
	}

	/** Sets the amounts and the note given on the expense row; what is not given stays as it is. */
	private static ObjectNode withExpenseFields(final ObjectNode calculation, final String rowId, final NormCalculationExpenseChange change) {
		final var row = findExpenseRow(calculation, rowId).orElseThrow(() -> Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(rowId)));
		if (change.getAppliedAmount() != null) {
			row.set(APPLIED_AMOUNT, numberNode(change.getAppliedAmount()));
		}
		if (change.getApprovedAmount() != null) {
			row.set(APPROVED_AMOUNT, numberNode(change.getApprovedAmount()));
		}
		if (change.getNote() != null) {
			row.put(NOTE, change.getNote());
		}
		return calculation;
	}

	private static Optional<ObjectNode> findExpenseRow(final ObjectNode calculation, final String rowId) {
		final var prefix = Optional.ofNullable(rowId).map(id -> id.split("-", 2)[0]).orElse("");
		final List<ObjectNode> rows;
		if (EXPENSE_PREFIX.equals(prefix)) {
			rows = objects(calculation, EXPENSES);
		} else if (SPECIAL_EXPENSE_PREFIX.equals(prefix)) {
			rows = objects(calculation, SPECIAL_EXPENSES);
		} else {
			return Optional.empty();
		}
		final var index = expenseRowIds(rows, prefix).indexOf(rowId);
		if (index < 0) {
			return Optional.empty();
		}
		return Optional.of(rows.get(index));
	}

	// ---- members ---------------------------------------------------------------------------------------------------

	/** A member's id on the calculation: Lifecare's personKey, or its place for one not saved yet. */
	static String memberRowId(final JsonNode person, final int index) {
		if (integer(person, "personKey") > 0) {
			return idOf(person.path("personKey"));
		}
		return "new-" + (index + 1);
	}

	/** Sets the member's days in the household and norm row. No days means the whole period. */
	static ObjectNode changeMember(final ObjectNode calculation, final NormCalculationMemberChange change) {
		final var persons = objects(calculation, PERSONS);
		ObjectNode member = null;
		for (var index = 0; index < persons.size() && member == null; index++) {
			if (memberRowId(persons.get(index), index).equals(change.getRowId())) {
				member = persons.get(index);
			}
		}
		if (member == null) {
			throw Problem.valueOf(NOT_FOUND, NO_SUCH_ROW.formatted(change.getRowId()));
		}
		Optional<ObjectNode> row = Optional.empty();
		if (change.getNormRowId() != null) {
			row = Optional.of(normRow(calculation, NODES.numberNode(change.getNormRowId()))
				.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_NORM_ROW.formatted(change.getNormRowId()))));
		}
		if (change.getDays() == null) {
			member.putNull(DEVIATION_DAYS);
		} else {
			member.put(DEVIATION_DAYS, change.getDays());
		}
		final var target = member;
		row.ifPresent(found -> {
			target.set(NORM_ROW_ID, found.path(ROW_ID).deepCopy());
			target.put(NORM_ROW, normRowName(Optional.ofNullable(text(found, "name")).orElse("")));
		});
		return calculation;
	}

	/**
	 * Whether a member already on the calculation has other days or another norm row than before: Lifecare then counts its
	 * amount again. A member just taken in has the amount Lifecare placed it with.
	 */
	static boolean needsRecount(final JsonNode before, final JsonNode member) {
		final var previous = find(before, PERSONS, candidate -> same(candidate.path(PERSON_ID), member.path(PERSON_ID)));
		return previous.isPresent()
			&& truthy(member, INCLUDED)
			&& integer(member, NORM_ROW_ID) > 0
			&& (!same(previous.get().path(NORM_ROW_ID), member.path(NORM_ROW_ID))
				|| !same(orNull(previous.get().path(DEVIATION_DAYS)), orNull(member.path(DEVIATION_DAYS))));
	}

	// ---- header ----------------------------------------------------------------------------------------------------

	/**
	 * Changes the norm, and the household's own size or takes it off so the members count. A size given without the flag
	 * is an own size. An own size is saved for the household's coming calculations too, as Lifecare's web app does when its
	 * question about that is answered yes.
	 */
	static ObjectNode changeHeader(final ObjectNode calculation, final JsonNode forEdit, final NormCalculationHeaderChange change) {
		if (change.getNormId() != null && !hasNumber(calculation, NORM_ID, change.getNormId())) {
			final var norm = elements(forEdit.path("norms")).stream()
				.filter(candidate -> hasNumber(candidate, NORM_ID, change.getNormId()))
				.findFirst()
				.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_NORM.formatted(change.getNormId())));
			calculation.set(NORM_ID, norm.path(NORM_ID).deepCopy());
			calculation.set("normText", orNull(norm.path("name")).deepCopy());
		}
		if (change.getCustomHouseholdSize() == null && change.getHouseholdSize() == null) {
			return calculation;
		}
		final var custom = Optional.ofNullable(change.getCustomHouseholdSize()).orElseGet(() -> change.getHouseholdSize() != null);
		if (custom && change.getHouseholdSize() == null) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NO_HOUSEHOLD_SIZE);
		}
		calculation.put(HAS_CUSTOM_HOUSEHOLD_SIZE, custom);
		if (custom) {
			calculation.put(HOUSEHOLD_SIZE, change.getHouseholdSize());
		} else {
			calculation.put(HOUSEHOLD_SIZE, members(calculation));
		}
		calculation.put("saveHouseholdSize", custom);
		return calculation;
	}

	// ---- shared costs ----------------------------------------------------------------------------------------------

	/** Whether the norm, the household size or the members counted changed: the shared costs then change too. */
	static boolean householdSizeChanged(final JsonNode before, final JsonNode after) {
		return !same(before.path(NORM_ID), after.path(NORM_ID))
			|| sharedSize(before) != sharedSize(after)
			|| members(before) != members(after);
	}

	/** The norm's shared row for the household's size, and the members' share. Empty when the norm has no such row. */
	static Optional<SharedCost> sharedCostShare(final JsonNode calculation) {
		final var size = sharedSize(calculation);
		final var members = members(calculation);
		if (size == 0) {
			return Optional.empty();
		}
		return find(calculation.path(NORM), "shared", row -> hasNumber(row, "noOfMembers", size))
			.map(normShared -> new SharedCost(normShared, size, members));
	}

	/** The household size the shared costs are counted on: the own size when there is one, else the members. */
	private static int sharedSize(final JsonNode calculation) {
		final var own = Optional.ofNullable(integerOrNull(calculation, HOUSEHOLD_SIZE)).orElse(0);
		if (truthy(calculation, HAS_CUSTOM_HOUSEHOLD_SIZE) && own > 0) {
			return own;
		}
		return members(calculation);
	}

	private static void requireRowIdUnlessAdding(final String action, final String rowId) {
		if (!ACTION_ADD.equals(action) && !StringUtils.hasText(rowId)) {
			throw Problem.valueOf(BAD_REQUEST, NO_ROW_ID);
		}
	}

	private static JsonNode amountNode(final BigDecimal amount) {
		return numberNode(Optional.ofNullable(amount).orElse(BigDecimal.ZERO));
	}

	/** A date as Lifecare stores it; empty when there is none. */
	private static String lifecareDay(final LocalDate date) {
		return Optional.ofNullable(date).map(LocalDate::toString).orElse("");
	}
}
