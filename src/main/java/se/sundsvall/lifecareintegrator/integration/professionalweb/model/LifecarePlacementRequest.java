package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

/** What Calculation/PlacePersons takes: the members to place on the norm for the period. */
@JsonPropertyOrder({
	"startDate", "endDate", "normId", "calculationPersons"
})
public record LifecarePlacementRequest(
	String startDate,
	String endDate,
	Integer normId,
	List<LifecareCalculationPerson> calculationPersons) {
}
