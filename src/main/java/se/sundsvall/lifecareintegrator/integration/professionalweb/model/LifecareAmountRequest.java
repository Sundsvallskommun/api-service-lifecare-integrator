package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/** What Calculation/GetAmount takes: a member, its normintervall and the period. */
@JsonPropertyOrder({
	"person", "normRow", "startDate", "endDate"
})
public record LifecareAmountRequest(
	LifecareCalculationPerson person,
	LifecareNormRow normRow,
	String startDate,
	String endDate) {
}
