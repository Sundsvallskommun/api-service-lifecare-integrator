package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A calculation in Calculation/ListCalculations' answer.
 *
 * @param serviceId the service the calculation belongs to, 0 for one of an investigation, which the list also gives
 * @param startDate the period's start, yyyy-MM-dd, or an empty string
 */
public record LifecareListedCalculation(
	Integer calculationId,
	Integer serviceId,
	String startDate,
	@JsonProperty("isFinalized") Boolean isFinalized) {
}
