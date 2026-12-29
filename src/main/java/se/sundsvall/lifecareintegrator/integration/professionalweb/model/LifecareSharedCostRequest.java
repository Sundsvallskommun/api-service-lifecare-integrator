package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/** What Calculation/GetSharedCost takes: the norm's shared costs for the household size, and the period. */
@JsonPropertyOrder({
	"startDate", "endDate", "normShared"
})
public record LifecareSharedCostRequest(
	String startDate,
	String endDate,
	LifecareNormShared normShared) {
}
