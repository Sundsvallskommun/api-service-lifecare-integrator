package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationExpense;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationIncome;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNorm;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNormRow;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNormShared;
import se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.HouseholdSize;

import static java.math.BigDecimal.ZERO;

/**
 * How the members sit on the norm and what that makes of the amounts: placement on normintervall, jobbstimulans on the
 * incomes, the household size and the gemensamma kostnader. Every method answers a changed copy of the beräkning it is
 * handed.
 */
final class CalculationPlacement {

	// Matched against the name's last word only, with matches(): anchored at both ends, so it runs in linear time.
	private static final Pattern AMOUNT_WORD = Pattern.compile("\\d++(?:[.,]\\d++)?");

	private CalculationPlacement() {}

	/**
	 * A normintervall's name as a member carries it: the row's name without its amount.
	 *
	 * @param  name the norm row's name, e.g. Ensamstående 3940.00
	 * @return      the name, e.g. Ensamstående
	 */
	static String normRowName(final String name) {
		final var trimmed = name.strip();
		var lastWordStart = trimmed.length();
		while (lastWordStart > 0 && !Character.isWhitespace(trimmed.charAt(lastWordStart - 1))) {
			lastWordStart--;
		}
		if (lastWordStart > 0 && AMOUNT_WORD.matcher(trimmed.substring(lastWordStart)).matches()) {
			return trimmed.substring(0, lastWordStart).strip();
		}
		return trimmed;
	}

	/** The norm row with the id on the beräkning's norm. */
	static Optional<LifecareNormRow> findNormRow(final LifecareCalculation calculation, final Integer rowId) {
		return normRowsOf(calculation).stream().filter(row -> Objects.equals(row.rowId(), rowId)).findFirst();
	}

	static List<LifecareNormRow> normRowsOf(final LifecareCalculation calculation) {
		return Optional.ofNullable(calculation.norm()).map(LifecareNorm::rows).orElse(List.of());
	}

	static List<LifecareNormShared> normSharedOf(final LifecareCalculation calculation) {
		return Optional.ofNullable(calculation.norm()).map(LifecareNorm::shared).orElse(List.of());
	}

	static List<LifecareCalculationPerson> personsOf(final LifecareCalculation calculation) {
		return listOf(calculation.calculationPersons());
	}

	static List<LifecareCalculationIncome> incomesOf(final LifecareCalculation calculation) {
		return listOf(calculation.calculationIncomes());
	}

	static List<LifecareCalculationExpense> expensesOf(final LifecareCalculation calculation) {
		return listOf(calculation.calculationExpenses());
	}

	static List<LifecareCalculationExpense> specialExpensesOf(final LifecareCalculation calculation) {
		return listOf(calculation.calculationSpecialExpenses());
	}

	/** The list Lifecare answered, empty when it answered none. */
	static <T> List<T> listOf(final List<T> list) {
		return Optional.ofNullable(list).orElse(List.of());
	}

	static boolean isIncluded(final LifecareCalculationPerson person) {
		return Boolean.TRUE.equals(person.included());
	}

	static boolean isPlaced(final LifecareCalculationPerson person) {
		return Optional.ofNullable(person.normRowId()).orElse(0) > 0;
	}

	/**
	 * The name of each placed member's normintervall, from the norm's rows. Lifecare's placement answers with the row but
	 * not its name, and the web app saves the name with the member.
	 */
	static LifecareCalculation withNormRowNames(final LifecareCalculation calculation) {
		return calculation.withPersons(personsOf(calculation).stream().map(member -> {
			if (isPlaced(member) && !StringUtils.hasLength(member.normRow())) {
				return findNormRow(calculation, member.normRowId())
					.map(row -> member.withPlacement(member.normRowId(), normRowName(Optional.ofNullable(row.name()).orElse("")), member.amount()))
					.orElse(member);
			}
			return member;
		}).toList());
	}

	/**
	 * The members on the norm: one already on a normintervall keeps it and its amount (it may have been picked by hand),
	 * and one not yet placed takes the row and amount Lifecare placed it on. On a new norm every member takes what
	 * Lifecare placed it on. Members left out are taken off the norm.
	 */
	static LifecareCalculation withPlacedPersons(final LifecareCalculation calculation, final List<LifecareCalculationPerson> placed, final boolean keepPlacements) {
		return calculation.withPersons(personsOf(calculation).stream().map(member -> {
			if (!isIncluded(member)) {
				return toUnplaced(member);
			}
			if (keepPlacements && isPlaced(member)) {
				return member;
			}
			return placed.stream()
				.filter(candidate -> Objects.equals(candidate.personId(), member.personId()))
				.findFirst()
				.map(member::withPlacementOf)
				.orElseGet(() -> toUnplaced(member));
		}).toList());
	}

	private static LifecareCalculationPerson toUnplaced(final LifecareCalculationPerson member) {
		return member.withPlacement(0, null, ZERO);
	}

	/**
	 * The applicant's amount as entered: on an income with jobbstimulans Lifecare keeps the counted amount, with the gross
	 * beside it.
	 */
	static BigDecimal enteredApplicantAmount(final LifecareCalculationIncome row, final List<LifecareCalculationType> types) {
		return enteredAmount(row, types, row.amountApplicant(), row.grossAmountApplicant());
	}

	/** The co-applicant's amount as entered, the same way as the applicant's. */
	static BigDecimal enteredCoApplicantAmount(final LifecareCalculationIncome row, final List<LifecareCalculationType> types) {
		return enteredAmount(row, types, row.amountCoApplicant(), row.grossAmountCoApplicant());
	}

	private static BigDecimal enteredAmount(final LifecareCalculationIncome row, final List<LifecareCalculationType> types, final BigDecimal amount, final BigDecimal gross) {
		final var jobStimulus = findType(types, row.incomeCode()).filter(CalculationPlacement::isJobStimulus).isPresent();
		if (jobStimulus && gross != null && gross.signum() > 0) {
			return gross;
		}
		return amount;
	}

	/**
	 * Puts the gross back as each side's amount, so jobbstimulans is counted again from what was entered and not taken
	 * twice.
	 */
	static LifecareCalculation withEnteredIncomes(final LifecareCalculation calculation, final List<LifecareCalculationType> types) {
		return calculation.withIncomes(incomesOf(calculation).stream()
			.map(row -> row.withAmounts(enteredApplicantAmount(row, types), enteredCoApplicantAmount(row, types)))
			.toList());
	}

	/**
	 * Counts jobbstimulans on the incomes the way the web app sends it. Every income goes with its gross equal to its
	 * amount, for the applicant and the co-applicant alike: Lifecare takes gross minus amount as the jobbstimulans
	 * deduction, so a row left at gross 0 shows the whole income as a deduction in Lifecare's summering. Then, on an
	 * income type jobbstimulans applies to, the entered amount is the gross and the counted amount what is left once the
	 * type's percent is taken off (Lön efter skatt 5 000 at 25 % goes as 5 000 gross and 3 750 counted) - only when
	 * Lifecare has marked the applicant as having jobbstimulans in the period.
	 */
	static LifecareCalculation withJobStimulusIncomes(final LifecareCalculation calculation, final List<LifecareCalculationType> types) {
		var incomes = incomesOf(calculation).stream()
			.map(row -> row.withGrossAmounts(toGross(row.amountApplicant()), toGross(row.amountCoApplicant())))
			.toList();
		if (Boolean.TRUE.equals(calculation.hasApplicantJobStimuli())) {
			incomes = incomes.stream().map(row -> countDownApplicant(row, types)).toList();
		}
		// The medsökande's side follows the same rule with its own flag (Brutto M, capture 2026-09-30).
		if (Boolean.TRUE.equals(calculation.hasCoApplicantJobStimuli())) {
			incomes = incomes.stream().map(row -> countDownCoApplicant(row, types)).toList();
		}
		return calculation.withIncomes(incomes);
	}

	/** Takes jobbstimulans off the applicant's side of an income it applies to: the entered amount becomes the gross. */
	private static LifecareCalculationIncome countDownApplicant(final LifecareCalculationIncome row, final List<LifecareCalculationType> types) {
		return findCountedAmount(row, types, row.amountApplicant())
			.map(counted -> row.withAmounts(counted, row.amountCoApplicant()).withGrossAmounts(row.amountApplicant(), row.grossAmountCoApplicant()))
			.orElse(row);
	}

	/** Takes jobbstimulans off the co-applicant's side of an income it applies to. */
	private static LifecareCalculationIncome countDownCoApplicant(final LifecareCalculationIncome row, final List<LifecareCalculationType> types) {
		return findCountedAmount(row, types, row.amountCoApplicant())
			.map(counted -> row.withAmounts(row.amountApplicant(), counted).withGrossAmounts(row.grossAmountApplicant(), row.amountCoApplicant()))
			.orElse(row);
	}

	/** What jobbstimulans leaves of an amount, when it applies to the income. */
	private static Optional<BigDecimal> findCountedAmount(final LifecareCalculationIncome row, final List<LifecareCalculationType> types, final BigDecimal amount) {
		final var type = findType(types, row.incomeCode());
		final var percent = type.map(LifecareCalculationType::jobStimulusPercent).map(BigDecimal::doubleValue).orElse(0.0);
		if (type.filter(CalculationPlacement::isJobStimulus).isEmpty() || percent == 0 || amount == null || amount.signum() == 0) {
			return Optional.empty();
		}
		return Optional.of(toLifecareAmount(Math.round(amount.doubleValue() * (100 - percent)) / 100.0));
	}

	/** A side's amount as its gross; a side without an amount has gross 0. */
	private static BigDecimal toGross(final BigDecimal amount) {
		return Optional.ofNullable(amount).orElse(ZERO);
	}

	/** The type in a Lifecare catalogue with the id. */
	static Optional<LifecareCalculationType> findType(final List<LifecareCalculationType> types, final Integer id) {
		return types.stream().filter(candidate -> Objects.equals(candidate.id(), id)).findFirst();
	}

	static boolean isJobStimulus(final LifecareCalculationType type) {
		return Boolean.TRUE.equals(type.isJobStimulus());
	}

	/** An amount the way Lifecare's web app (JavaScript) writes it: without decimals when it is integral. */
	static BigDecimal toLifecareAmount(final double value) {
		if (value == Math.rint(value) && Math.abs(value) < Integer.MAX_VALUE) {
			return BigDecimal.valueOf(value).setScale(0);
		}
		return BigDecimal.valueOf(value);
	}

	/** An API amount the way Lifecare's web app writes it. */
	static BigDecimal toLifecareAmount(final BigDecimal value) {
		return toLifecareAmount(value.doubleValue());
	}

	/** The members included. */
	static int members(final LifecareCalculation calculation) {
		return (int) personsOf(calculation).stream().filter(CalculationPlacement::isIncluded).count();
	}

	/**
	 * The household size as the request gives it: its own, or the members included.
	 *
	 * @param  calculation            the beräkning
	 * @param  hasCustomHouseholdSize whether the household has a size of its own
	 * @param  householdSize          the household's own size
	 * @return                        the household size
	 */
	static HouseholdSize householdSizeOf(final LifecareCalculation calculation, final Boolean hasCustomHouseholdSize, final Integer householdSize) {
		final var members = members(calculation);
		final var custom = Boolean.TRUE.equals(hasCustomHouseholdSize) && householdSize != null;
		if (custom) {
			return new HouseholdSize(true, householdSize, members);
		}
		return new HouseholdSize(false, members, members);
	}

	/** The household size a saved beräkning holds: its own when it has one, else the members included. */
	static HouseholdSize householdSizeOfSaved(final LifecareCalculation calculation) {
		final var members = members(calculation);
		final var saved = calculation.householdSize();
		if (Boolean.TRUE.equals(calculation.hasCustomHouseholdSize()) && saved != null) {
			return new HouseholdSize(true, saved, members);
		}
		return new HouseholdSize(false, members, members);
	}
}
