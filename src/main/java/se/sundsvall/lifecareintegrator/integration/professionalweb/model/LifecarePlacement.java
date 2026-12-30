package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * Calculation/PlacePersons' answer: the members with the normintervall and amount Lifecare placed them on.
 *
 * @param norm the norm with its rows and shared costs, null when Lifecare answers without one
 */
public record LifecarePlacement(
	List<LifecareCalculationPerson> calculationPersons,
	LifecareNorm norm) {
}
