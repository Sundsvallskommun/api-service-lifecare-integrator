package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;

/**
 * Picks the calculation preceding a new one's period from the service's list in Lifecare.
 */
final class PreviousCalculationPicker {

	/** Newer first: a later period, then, within the same period, a final one, then the one made last. */
	private static final Comparator<LifecareListedCalculation> NEWER_FIRST = Comparator
		.comparing(PreviousCalculationPicker::toStartDate).reversed()
		.thenComparing((LifecareListedCalculation calculation) -> Boolean.TRUE.equals(calculation.isFinalized()), Comparator.reverseOrder())
		.thenComparing((LifecareListedCalculation calculation) -> Optional.ofNullable(calculation.calculationId()).orElse(0), Comparator.reverseOrder());

	private PreviousCalculationPicker() {}

	/**
	 * Of the calculations starting before the period start, the latest period; within it a final one before one still
	 * being worked on, then the newest.
	 *
	 * @param  calculations ListCalculations' answer
	 * @param  periodStart  the new calculation's period start, yyyy-MM-dd
	 * @return              the previous calculation, if any
	 */
	static Optional<LifecareListedCalculation> pick(final List<LifecareListedCalculation> calculations, final String periodStart) {
		return calculations.stream()
			.filter(calculation -> !toStartDate(calculation).isEmpty())
			.filter(calculation -> toStartDate(calculation).compareTo(periodStart) < 0)
			.min(NEWER_FIRST);
	}

	private static String toStartDate(final LifecareListedCalculation calculation) {
		return Optional.ofNullable(calculation.startDate()).orElse("");
	}
}
