package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static java.math.BigDecimal.ZERO;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.INCOMES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.PERSONS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.SPECIAL_EXPENSES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.NODES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.array;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.decimal;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.elements;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.numberNode;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.same;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.text;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.truthy;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.DEVIATION_DAYS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.INCLUDED;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.PERSON_ID;

/**
 * Fills Lifecare's blank calculation from the request: the norm, the period, who is included, and every income,
 * expense and special expense. Lifecare places the members on the norm and counts the rest itself.
 */
final class CalculationDraftFill {

	static final String NO_ONE_INCLUDED = "No member of the household is included in the calculation";
	static final String NOT_IN_HOUSEHOLD = "The household Lifecare proposes has no member with partyId: %s";
	static final String UNKNOWN_TYPES = "Lifecare offers no norm, income or expense type named: %s";

	private static final String AMOUNT_APPLICANT = "amountApplicant";
	private static final String AMOUNT_CO_APPLICANT = "amountCoApplicant";
	private static final String APPLIED_AMOUNT = "appliedAmount";
	private static final String APPROVED_AMOUNT = "approvedAmount";
	private static final String NOTE = "note";
	private static final String APPLICANT_NOTE = "applicantNote";
	private static final String APPLICANT_SEARCH_DATE = "applicantSearchDate";
	private static final String CO_APPLICANT_SEARCH_DATE = "coApplicantSearchDate";
	private static final int LIFECARE_NOTE_MAX_LENGTH = 80;
	private static final String TEXT = "text";

	private CalculationDraftFill() {}

	/**
	 * A member of the request with its personnummer.
	 *
	 * @param member         the request's member
	 * @param personalNumber the personnummer, null when unknown
	 */
	record DraftPerson(NormCalculationMemberRequest member, String personalNumber) {}

	/**
	 * The calculation filled from the request.
	 *
	 * @param  base       Lifecare's blank calculation (not changed)
	 * @param  request    the request
	 * @param  persons    the request's members with their personnummer
	 * @param  catalogues the norms, incomeTypes, expenseTypes and specialExpenseTypes
	 * @param  today      the calculation date
	 * @return            the filled calculation, a new tree
	 */
	static ObjectNode applyDraft(final ObjectNode base, final CreateNormCalculationRequest request, final List<DraftPerson> persons, final JsonNode catalogues,
		final LocalDate today) {

		final var calculation = base.deepCopy();
		final var members = objects(calculation, PERSONS);
		final var matched = new ArrayList<DraftPerson>();
		for (var index = 0; index < members.size(); index++) {
			final var member = members.get(index);
			draftPersonFor(member, index, persons, members).ifPresent(person -> {
				matched.add(person);
				member.put(INCLUDED, isIncluded(person.member()));
			});
		}
		final var strangers = persons.stream().filter(person -> !matched.contains(person)).map(person -> person.member().getPartyId()).distinct().toList();
		if (!strangers.isEmpty()) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NOT_IN_HOUSEHOLD.formatted(String.join(", ", strangers)));
		}
		if (members.stream().noneMatch(member -> truthy(member, INCLUDED))) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NO_ONE_INCLUDED);
		}

		final var unknown = new ArrayList<String>();
		Optional.ofNullable(request.getNormName()).filter(StringUtils::hasText).ifPresent(normName -> elements(catalogues.path("norms")).stream()
			.filter(norm -> sameName(text(norm, "name"), normName))
			.findFirst()
			.ifPresentOrElse(norm -> {
				calculation.set("normId", norm.path("normId").deepCopy());
				calculation.set("normText", CalculationJson.orNull(norm.path("name")).deepCopy());
			}, () -> unknown.add(normName)));
		calculation.put("date", today.toString());
		calculation.put("startDate", request.getFromDate().toString());
		calculation.put("endDate", request.getToDate().toString());
		calculation.set(PERSONS, array(members));
		calculation.set(INCOMES, array(fillIncomes(objects(base, INCOMES), request.getIncomes(), catalogues.path("incomeTypes"), base.path("calculationId"), unknown)));
		calculation.set(EXPENSES, array(fillExpenses(objects(base, EXPENSES), request.getExpenses(), catalogues.path("expenseTypes"), unknown)));
		calculation.set(SPECIAL_EXPENSES, array(fillExpenses(objects(base, SPECIAL_EXPENSES), request.getSpecialExpenses(), catalogues.path("specialExpenseTypes"), unknown)));
		calculation.put("hasCustomHouseholdSize", Boolean.TRUE.equals(request.getCustomHouseholdSize()));

		if (!unknown.isEmpty()) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, UNKNOWN_TYPES.formatted(String.join(", ", new LinkedHashSet<>(unknown))));
		}
		return calculation;
	}

	/**
	 * The included members' days in the household. Lifecare's own new calculation starts without days; its "Kopiera
	 * beräkning" carries over those of the previous calculation, which is done here too. The request's days win; days
	 * that do not fit the new period are left out.
	 *
	 * @param  calculation the filled calculation, changed in place
	 * @param  persons     the request's members with their personnummer
	 * @param  previous    the previous calculation (GetCalculation), or a missing node when there is none
	 * @return             the calculation
	 */
	static ObjectNode withDays(final ObjectNode calculation, final List<DraftPerson> persons, final JsonNode previous) {
		final var previousMembers = objects(previous, PERSONS).stream().filter(member -> truthy(member, INCLUDED)).toList();
		final var periodDays = ChronoUnit.DAYS.between(LocalDate.parse(text(calculation, "startDate")), LocalDate.parse(text(calculation, "endDate"))) + 1;
		final var members = objects(calculation, PERSONS);
		for (var index = 0; index < members.size(); index++) {
			final var member = members.get(index);
			if (truthy(member, INCLUDED)) {
				draftPersonFor(member, index, persons, members).map(person -> person.member().getDays())
					.or(() -> previousDays(member, previousMembers, periodDays))
					.ifPresent(days -> member.put(DEVIATION_DAYS, days.intValue()));
			}
		}
		return calculation;
	}

	private static Optional<Integer> previousDays(final JsonNode member, final List<ObjectNode> previousMembers, final long periodDays) {
		final var key = identityKey(text(member, PERSON_ID));
		if (key.isEmpty()) {
			return Optional.empty();
		}
		return previousMembers.stream()
			.filter(previous -> key.equals(identityKey(text(previous, PERSON_ID))))
			.findFirst()
			.map(previous -> previous.path(DEVIATION_DAYS))
			.filter(JsonNode::isNumber)
			.map(JsonNode::intValue)
			.filter(days -> days > 0 && days <= periodDays);
	}

	/**
	 * A personnummer or reserve number reduced to what two spellings of it share: 19880209T050 and 880209-T050 both give
	 * 880209T050.
	 */
	static String identityKey(final String identity) {
		final var cleaned = Optional.ofNullable(identity).orElse("").replaceAll("[^0-9A-Za-z]", "");
		return cleaned.substring(Math.max(0, cleaned.length() - 10)).toUpperCase(Locale.ROOT);
	}

	/**
	 * The request's member a Lifecare member is: by personnummer, else, for Lifecare's first member, the applicant when no
	 * member has the applicant's personnummer.
	 */
	private static Optional<DraftPerson> draftPersonFor(final JsonNode member, final int index, final List<DraftPerson> persons, final List<ObjectNode> members) {
		final var byNumber = persons.stream().filter(person -> isPerson(member, person)).findFirst();
		if (byNumber.isPresent() || index != 0) {
			return byNumber;
		}
		return persons.stream()
			.filter(person -> Boolean.TRUE.equals(person.member().getApplicant()))
			.filter(applicant -> members.stream().noneMatch(other -> isPerson(other, applicant)))
			.findFirst();
	}

	private static boolean isPerson(final JsonNode member, final DraftPerson person) {
		return StringUtils.hasLength(person.personalNumber()) && identityKey(person.personalNumber()).equals(identityKey(text(member, PERSON_ID)));
	}

	private static boolean isIncluded(final NormCalculationMemberRequest member) {
		return !Boolean.FALSE.equals(member.getIncluded());
	}

	private static List<ObjectNode> fillIncomes(final List<ObjectNode> base, final List<NormCalculationIncomeRequest> incomes, final JsonNode types,
		final JsonNode calculationId, final List<String> unknown) {
		// Every row starts from nothing: a row the request lacks goes to 0, and Lifecare drops it.
		final var rows = new ArrayList<ObjectNode>();
		final var provenance = new IdentityHashMap<ObjectNode, List<NormCalculationIncomeRequest>>();
		base.forEach(row -> {
			final var copy = row.deepCopy();
			copy.put(AMOUNT_APPLICANT, 0);
			copy.put(AMOUNT_CO_APPLICANT, 0);
			rows.add(copy);
		});
		for (final var income : Optional.ofNullable(incomes).orElse(List.of())) {
			final var applicant = amount(income.getAmountApplicant());
			final var coApplicant = amount(income.getAmountCoApplicant());
			if (applicant.signum() != 0 || coApplicant.signum() != 0) {
				findActiveType(types, income.getTypeName()).ifPresentOrElse(type -> {
					final var code = type.path("id");
					final var row = rows.stream().filter(candidate -> same(candidate.path("incomeCode"), code)).findFirst().orElseGet(() -> {
						final var created = newIncomeRow(calculationId, type);
						rows.add(created);
						return created;
					});
					row.set(AMOUNT_APPLICANT, numberNode(decimal(row, AMOUNT_APPLICANT).orElse(ZERO).add(applicant)));
					row.set(AMOUNT_CO_APPLICANT, numberNode(decimal(row, AMOUNT_CO_APPLICANT).orElse(ZERO).add(coApplicant)));
					provenance.computeIfAbsent(row, _ -> new ArrayList<>()).add(income);
				}, () -> unknown.add(income.getTypeName()));
			}
		}
		provenance.forEach(CalculationDraftFill::applyProvenance);
		return rows;
	}

	/** Several request rows of one type share a Lifecare row: their notes are joined and the latest date wins. */
	private static void applyProvenance(final ObjectNode row, final List<NormCalculationIncomeRequest> incomes) {
		row.put(APPLICANT_NOTE, toJoinedNote(incomes.stream().map(NormCalculationIncomeRequest::getNote).toList()));
		row.put(APPLICANT_SEARCH_DATE, latestDay(incomes, NormCalculationIncomeRequest::getAmountApplicant, NormCalculationIncomeRequest::getApplicantDate));
		row.put(CO_APPLICANT_SEARCH_DATE, latestDay(incomes, NormCalculationIncomeRequest::getAmountCoApplicant, NormCalculationIncomeRequest::getCoApplicantDate));
	}

	/** The latest date among the rows with an amount on that side, as Lifecare's day; "" when none. */
	private static String latestDay(final List<NormCalculationIncomeRequest> incomes, final Function<NormCalculationIncomeRequest, BigDecimal> amountOf,
		final Function<NormCalculationIncomeRequest, LocalDate> dateOf) {
		return incomes.stream()
			.filter(income -> amount(amountOf.apply(income)).signum() != 0)
			.map(dateOf)
			.filter(Objects::nonNull)
			.max(Comparator.naturalOrder())
			.map(LocalDate::toString)
			.orElse("");
	}

	private static ObjectNode newIncomeRow(final JsonNode calculationId, final ObjectNode type) {
		final var row = NODES.objectNode();
		row.set("calculationId", CalculationJson.orNull(calculationId).deepCopy());
		row.put("serialNumber", 0);
		row.set("incomeType", type.path(TEXT).deepCopy());
		row.put(AMOUNT_APPLICANT, 0);
		row.put(APPLICANT_SEARCH_DATE, "");
		row.putNull(APPLICANT_NOTE);
		row.put(AMOUNT_CO_APPLICANT, 0);
		row.put(CO_APPLICANT_SEARCH_DATE, "");
		row.put("grossAmountApplicant", 0);
		row.put("grossAmountCoApplicant", 0);
		row.set("incomeCode", type.path("id").deepCopy());
		row.put("changeable", true);
		row.put("isValid", true);
		return row;
	}

	private static List<ObjectNode> fillExpenses(final List<ObjectNode> base, final List<NormCalculationExpenseRequest> requested, final JsonNode types,
		final List<String> unknown) {
		final var rows = new ArrayList<ObjectNode>();
		final var notes = new IdentityHashMap<ObjectNode, List<String>>();
		base.forEach(row -> {
			final var copy = row.deepCopy();
			copy.put(APPLIED_AMOUNT, 0);
			copy.put(APPROVED_AMOUNT, 0);
			copy.putNull(NOTE);
			rows.add(copy);
		});
		for (final var expense : Optional.ofNullable(requested).orElse(List.of())) {
			final var approved = amount(expense.getApprovedAmount());
			final var applied = Optional.ofNullable(expense.getAppliedAmount()).orElse(approved);
			// An expense applied for and refused is kept; Lifecare drops a row only when both amounts are 0.
			if (applied.signum() != 0 || approved.signum() != 0) {
				findActiveType(types, expense.getTypeName()).ifPresentOrElse(type -> {
					final var code = type.path("id");
					final var row = rows.stream().filter(candidate -> same(candidate.path("expenseCode"), code)).findFirst().orElseGet(() -> {
						final var created = newExpenseRow(type);
						rows.add(created);
						return created;
					});
					row.set(APPLIED_AMOUNT, numberNode(decimal(row, APPLIED_AMOUNT).orElse(ZERO).add(applied)));
					row.set(APPROVED_AMOUNT, numberNode(decimal(row, APPROVED_AMOUNT).orElse(ZERO).add(approved)));
					notes.computeIfAbsent(row, _ -> new ArrayList<>()).add(expense.getNote());
				}, () -> unknown.add(expense.getTypeName()));
			}
		}
		notes.forEach((row, rowNotes) -> row.put(NOTE, toJoinedNote(rowNotes)));
		return rows;
	}

	/** FamilyCare refuses the whole calculation when a row's note exceeds 80 characters. */
	static String toLifecareNote(final String note) {
		if ((note == null) || (note.length() <= LIFECARE_NOTE_MAX_LENGTH)) {
			return note;
		}
		return note.substring(0, LIFECARE_NOTE_MAX_LENGTH);
	}

	private static ObjectNode newExpenseRow(final ObjectNode type) {
		final var row = NODES.objectNode();
		row.set("expenseCode", type.path("id").deepCopy());
		row.set("expenseType", type.path(TEXT).deepCopy());
		row.put(APPLIED_AMOUNT, 0);
		row.put(APPROVED_AMOUNT, 0);
		row.putNull(NOTE);
		row.put("changeable", true);
		row.put("markForCopy", false);
		row.put("showMarkForCopy", false);
		return row;
	}

	private static BigDecimal amount(final BigDecimal value) {
		return Optional.ofNullable(value).orElse(ZERO);
	}

	/** A type of the catalogue by name; a type Lifecare no longer offers is not one. */
	private static Optional<ObjectNode> findActiveType(final JsonNode types, final String name) {
		return elements(types).stream().filter(candidate -> truthy(candidate, "isActive") && sameName(text(candidate, TEXT), name)).findFirst();
	}

	/** The notes of the request rows that share a Lifecare row, each once; null when there are none. */
	private static String toJoinedNote(final List<String> notes) {
		final var texts = notes.stream().filter(StringUtils::hasText).distinct().toList();
		if (texts.isEmpty()) {
			return null;
		}
		return toLifecareNote(String.join("; ", texts));
	}

	static boolean sameName(final String first, final String second) {
		return first != null && second != null && first.trim().toLowerCase(Locale.ROOT).equals(second.trim().toLowerCase(Locale.ROOT));
	}
}
