package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.util.Comparator;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.elements;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.isTrue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.number;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.textOrEmpty;

/**
 * Picks the calculation preceding a new one's period from the service's list in Lifecare.
 */
final class PreviousCalculationPicker {

	private static final String START_DATE = "startDate";

	/** Newer first: a later period, then, within the same period, a final one, then the one made last. */
	private static final Comparator<ObjectNode> NEWER_FIRST = Comparator
		.comparing((ObjectNode calculation) -> textOrEmpty(calculation, START_DATE)).reversed()
		.thenComparing((ObjectNode calculation) -> isTrue(calculation, "isFinalized"), Comparator.reverseOrder())
		.thenComparing((ObjectNode calculation) -> number(calculation, "calculationId"), Comparator.reverseOrder());

	private PreviousCalculationPicker() {}

	/**
	 * Of the calculations starting before the period start, the latest period; within it a final one before one still
	 * being worked on, then the newest.
	 *
	 * @param  calculations ListCalculations' answer
	 * @param  periodStart  the new calculation's period start, yyyy-MM-dd
	 * @return              the previous calculation, if any
	 */
	static Optional<ObjectNode> pick(final JsonNode calculations, final String periodStart) {
		return elements(calculations).stream()
			.filter(calculation -> !textOrEmpty(calculation, START_DATE).isEmpty())
			.filter(calculation -> textOrEmpty(calculation, START_DATE).compareTo(periodStart) < 0)
			.min(NEWER_FIRST);
	}
}
