package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** A payee of the person a service belongs to. */
public record LifecarePayee(
	Integer payeeId,
	String payeeName,
	Integer paymentMethod,
	String paymentMethodText,
	String clearing,
	String accountNumber,
	String name,
	String streetAddress,
	String careOfAddress,
	String postalCode,
	String postalAddress,
	@JsonProperty("isActive") Boolean isActive) {
}
