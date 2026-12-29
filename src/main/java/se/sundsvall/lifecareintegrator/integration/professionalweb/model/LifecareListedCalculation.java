package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** A calculation in Calculation/ListCalculations' answer. */
public record LifecareListedCalculation(
	Integer calculationId,
	@JsonProperty("isFinalized") Boolean isFinalized) {
}
