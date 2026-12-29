package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationExpense;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationIncome;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;

import static java.math.BigDecimal.ZERO;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.withMarkings;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.expensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.incomesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isIncluded;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.listOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.specialExpensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.toLifecareAmount;

/**
 * Fills Lifecare's blank calculation from the request: the norm, the period, who is included, and every income,
 * expense and special expense. Lifecare places the members on the norm and counts the rest itself.
 */
final class CalculationDraftFill {

	static final String NO_ONE_INCLUDED = "No member of the household is included in the calculation";
	static final String NOT_IN_HOUSEHOLD = "The household Lifecare proposes has no member with partyId: %s";
	static final String UNKNOWN_TYPES = "Lifecare offers no norm, income or expense type named: %s";

	private static final int LIFECARE_NOTE_MAX_LENGTH = 80;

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
	 * @param  base       Lifecare's blank calculation
	 * @param  request    the request
	 * @param  persons    the request's members with their personnummer
	 * @param  catalogues the norms, incomeTypes, expenseTypes and specialExpenseTypes
	 * @param  today      the calculation date
	 * @return            the filled calculation
	 */
	static LifecareCalculation applyDraft(final LifecareCalculation base, final CreateNormCalculationRequest request, final List<DraftPerson> persons,
		final LifecareCalculationForEdit catalogues, final LocalDate today) {

		final var members = new ArrayList<>(personsOf(base));
		final var matched = new ArrayList<DraftPerson>();
		for (var index = 0; index < members.size(); index++) {
			final var member = members.get(index);
			final var person = findDraftPerson(member, index, persons, members);
			if (person.isPresent()) {
				matched.add(person.get());
				members.set(index, member.withIncluded(isAskedToInclude(person.get().member())));
			}
		}
		final var strangers = persons.stream().filter(person -> !matched.contains(person)).map(person -> person.member().getPartyId()).distinct().toList();
		if (!strangers.isEmpty()) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NOT_IN_HOUSEHOLD.formatted(String.join(", ", strangers)));
		}
		if (members.stream().noneMatch(CalculationPlacement::isIncluded)) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, NO_ONE_INCLUDED);
		}

		final var unknown = new ArrayList<String>();
		var calculation = base;
		final var normName = Optional.ofNullable(request.getNormName()).filter(StringUtils::hasText);
		if (normName.isPresent()) {
			final var norm = listOf(catalogues.norms()).stream().filter(candidate -> sameName(candidate.name(), normName.get())).findFirst();
			if (norm.isPresent()) {
				calculation = calculation.withNorm(norm.get().normId(), norm.get().name());
			} else {
				unknown.add(normName.get());
			}
		}
		calculation = calculation.withPeriod(today.toString(), request.getFromDate().toString(), request.getToDate().toString())
			.withPersons(members)
			.withIncomes(fillIncomes(incomesOf(base), request.getIncomes(), listOf(catalogues.incomeTypes()), base.calculationId(), unknown))
			.withExpenses(fillExpenses(expensesOf(base), request.getExpenses(), listOf(catalogues.expenseTypes()), unknown),
				fillExpenses(specialExpensesOf(base), request.getSpecialExpenses(), listOf(catalogues.specialExpenseTypes()), unknown))
			.withHouseholdSize(base.householdSize(), Boolean.TRUE.equals(request.getCustomHouseholdSize()));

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
	 * @param  calculation the filled calculation
	 * @param  persons     the request's members with their personnummer
	 * @param  previous    the previous calculation (GetCalculation), if there is one
	 * @return             the calculation
	 */
	static LifecareCalculation withDays(final LifecareCalculation calculation, final List<DraftPerson> persons, final Optional<LifecareCalculation> previous) {
		final var previousMembers = previous.map(CalculationPlacement::personsOf).orElse(List.of()).stream().filter(CalculationPlacement::isIncluded).toList();
		final var periodDays = ChronoUnit.DAYS.between(LocalDate.parse(calculation.startDate()), LocalDate.parse(calculation.endDate())) + 1;
		final var members = personsOf(calculation);
		return calculation.withPersons(IntStream.range(0, members.size()).mapToObj(index -> {
			final var member = members.get(index);
			if (!isIncluded(member)) {
				return member;
			}
			return findDraftPerson(member, index, persons, members).map(person -> person.member().getDays())
				.or(() -> findPreviousDays(member, previousMembers, periodDays))
				.map(member::withDeviationDays)
				.orElse(member);
		}).toList());
	}

	private static Optional<Integer> findPreviousDays(final LifecareCalculationPerson member, final List<LifecareCalculationPerson> previousMembers, final long periodDays) {
		final var key = identityKey(member.personId());
		if (key.isEmpty()) {
			return Optional.empty();
		}
		return previousMembers.stream()
			.filter(previous -> key.equals(identityKey(previous.personId())))
			.findFirst()
			.map(LifecareCalculationPerson::deviationDays)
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
	private static Optional<DraftPerson> findDraftPerson(final LifecareCalculationPerson member, final int index, final List<DraftPerson> persons,
		final List<LifecareCalculationPerson> members) {
		final var byNumber = persons.stream().filter(person -> isPerson(member, person)).findFirst();
		if (byNumber.isPresent() || index != 0) {
			return byNumber;
		}
		return persons.stream()
			.filter(person -> Boolean.TRUE.equals(person.member().getApplicant()))
			.filter(applicant -> members.stream().noneMatch(other -> isPerson(other, applicant)))
			.findFirst();
	}

	private static boolean isPerson(final LifecareCalculationPerson member, final DraftPerson person) {
		return StringUtils.hasLength(person.personalNumber()) && identityKey(person.personalNumber()).equals(identityKey(member.personId()));
	}

	private static boolean isAskedToInclude(final NormCalculationMemberRequest member) {
		return !Boolean.FALSE.equals(member.getIncluded());
	}

	private static List<LifecareCalculationIncome> fillIncomes(final List<LifecareCalculationIncome> base, final List<NormCalculationIncomeRequest> incomes,
		final List<LifecareCalculationType> types, final Integer calculationId, final List<String> unknown) {
		// Every row starts from nothing: a row the request lacks goes to 0, and Lifecare drops it.
		final var rows = new ArrayList<>(base.stream().map(row -> row.withAmounts(ZERO, ZERO)).toList());
		final var provenance = new LinkedHashMap<Integer, List<NormCalculationIncomeRequest>>();
		for (final var income : Optional.ofNullable(incomes).orElse(List.of())) {
			final var applicant = toAmount(income.getAmountApplicant());
			final var coApplicant = toAmount(income.getAmountCoApplicant());
			if (applicant.signum() != 0 || coApplicant.signum() != 0) {
				final var type = findActiveType(types, income.getTypeName());
				if (type.isPresent()) {
					final var index = findOrAddRow(rows, row -> Objects.equals(row.incomeCode(), type.get().id()), () -> toNewIncomeRow(calculationId, type.get()));
					final var row = rows.get(index);
					rows.set(index, row.withAmounts(toLifecareAmount(toAmount(row.amountApplicant()).add(applicant)),
						toLifecareAmount(toAmount(row.amountCoApplicant()).add(coApplicant))));
					provenance.computeIfAbsent(index, _ -> new ArrayList<>()).add(income);
				} else {
					unknown.add(income.getTypeName());
				}
			}
		}
		provenance.forEach((index, rowIncomes) -> rows.set(index, withProvenance(rows.get(index), rowIncomes)));
		return rows;
	}

	/** Several request rows of one type share a Lifecare row: their notes are joined and the latest date wins. */
	private static LifecareCalculationIncome withProvenance(final LifecareCalculationIncome row, final List<NormCalculationIncomeRequest> incomes) {
		return row.withNoteAndDates(toJoinedNote(incomes.stream().map(NormCalculationIncomeRequest::getNote).toList()),
			toLatestDay(incomes, NormCalculationIncomeRequest::getAmountApplicant, NormCalculationIncomeRequest::getApplicantDate),
			toLatestDay(incomes, NormCalculationIncomeRequest::getAmountCoApplicant, NormCalculationIncomeRequest::getCoApplicantDate));
	}

	/** The latest date among the rows with an amount on that side, as Lifecare's day; "" when none. */
	private static String toLatestDay(final List<NormCalculationIncomeRequest> incomes, final Function<NormCalculationIncomeRequest, BigDecimal> amountOf,
		final Function<NormCalculationIncomeRequest, LocalDate> dateOf) {
		return incomes.stream()
			.filter(income -> toAmount(amountOf.apply(income)).signum() != 0)
			.map(dateOf)
			.filter(Objects::nonNull)
			.max(Comparator.naturalOrder())
			.map(LocalDate::toString)
			.orElse("");
	}

	/** A new income row of the type, the way Lifecare's web app adds one. */
	static LifecareCalculationIncome toNewIncomeRow(final Integer calculationId, final LifecareCalculationType type) {
		final var fields = new LinkedHashMap<String, Object>();
		fields.put("applicantNote", null);
		return new LifecareCalculationIncome(calculationId, 0, type.text(), ZERO, "", ZERO, "", ZERO, ZERO, type.id(), withMarkings(fields, true));
	}

	private static List<LifecareCalculationExpense> fillExpenses(final List<LifecareCalculationExpense> base, final List<NormCalculationExpenseRequest> requested,
		final List<LifecareCalculationType> types, final List<String> unknown) {
		final var rows = new ArrayList<>(base.stream().map(row -> row.withEntries(ZERO, ZERO, null)).toList());
		final var notes = new LinkedHashMap<Integer, List<String>>();
		for (final var expense : Optional.ofNullable(requested).orElse(List.of())) {
			final var approved = toAmount(expense.getApprovedAmount());
			final var applied = Optional.ofNullable(expense.getAppliedAmount()).orElse(approved);
			// An expense applied for and refused is kept; Lifecare drops a row only when both amounts are 0.
			if (applied.signum() != 0 || approved.signum() != 0) {
				final var type = findActiveType(types, expense.getTypeName());
				if (type.isPresent()) {
					final var index = findOrAddRow(rows, row -> Objects.equals(row.expenseCode(), type.get().id()), () -> toNewExpenseRow(type.get()));
					final var row = rows.get(index);
					rows.set(index, row.withEntries(toLifecareAmount(toAmount(row.appliedAmount()).add(applied)), toLifecareAmount(toAmount(row.approvedAmount()).add(approved)),
						row.note()));
					notes.computeIfAbsent(index, _ -> new ArrayList<>()).add(expense.getNote());
				} else {
					unknown.add(expense.getTypeName());
				}
			}
		}
		notes.forEach((index, rowNotes) -> {
			final var row = rows.get(index);
			rows.set(index, row.withEntries(row.appliedAmount(), row.approvedAmount(), toJoinedNote(rowNotes)));
		});
		return rows;
	}

	/** The place of the first row that matches, after adding a new one when none does. */
	private static <T> int findOrAddRow(final List<T> rows, final Predicate<T> match, final Supplier<T> newRow) {
		final var index = IntStream.range(0, rows.size()).filter(candidate -> match.test(rows.get(candidate))).findFirst();
		if (index.isPresent()) {
			return index.getAsInt();
		}
		rows.add(newRow.get());
		return rows.size() - 1;
	}

	/** FamilyCare refuses the whole calculation when a row's note exceeds 80 characters. */
	static String toLifecareNote(final String note) {
		if ((note == null) || (note.length() <= LIFECARE_NOTE_MAX_LENGTH)) {
			return note;
		}
		return note.substring(0, LIFECARE_NOTE_MAX_LENGTH);
	}

	/** A new expense or special expense row of the type, the way Lifecare's web app adds one. */
	static LifecareCalculationExpense toNewExpenseRow(final LifecareCalculationType type) {
		final var fields = new LinkedHashMap<String, Object>();
		fields.put("note", null);
		final var markings = withMarkings(fields, false);
		markings.put("markForCopy", false);
		markings.put("showMarkForCopy", false);
		return new LifecareCalculationExpense(type.id(), type.text(), ZERO, ZERO, markings);
	}

	private static BigDecimal toAmount(final BigDecimal value) {
		return Optional.ofNullable(value).orElse(ZERO);
	}

	/** A type of the catalogue by name; a type Lifecare no longer offers is not one. */
	private static Optional<LifecareCalculationType> findActiveType(final List<LifecareCalculationType> types, final String name) {
		return types.stream().filter(candidate -> Boolean.TRUE.equals(candidate.isActive()) && sameName(candidate.text(), name)).findFirst();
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
