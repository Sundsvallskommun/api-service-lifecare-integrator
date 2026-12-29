package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A type a document can have.
 *
 * @param isForm           whether the type is a form, built from form fields rather than written
 * @param writeProtectAuto whether a document of the type is write-protected by default
 */
public record LifecareDocumentType(
	Integer documentCode,
	String name,
	Integer sortOrder,
	@JsonProperty("isActive") Boolean isActive,
	@JsonProperty("isForm") Boolean isForm,
	Boolean canChangeOccurenceDate,
	Boolean writeProtectAuto) {
}
