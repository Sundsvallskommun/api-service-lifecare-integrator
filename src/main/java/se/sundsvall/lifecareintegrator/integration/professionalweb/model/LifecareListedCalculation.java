package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A calculation in Calculation/ListCalculations' answer.
 *
 * @param startDate the period's start, yyyy-MM-dd, or an empty string
 */
public record LifecareListedCalculation(
	Integer calculationId,
	String startDate,
	@JsonProperty("isFinalized") Boolean isFinalized) {
}
