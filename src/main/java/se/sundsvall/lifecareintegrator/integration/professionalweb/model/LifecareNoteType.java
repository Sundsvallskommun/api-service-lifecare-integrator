package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A type a journal note can have.
 *
 * @param writeProtectAuto whether a note of the type is write-protected by default
 */
public record LifecareNoteType(
	Integer id,
	String name,
	Integer sortOrder,
	@JsonProperty("isActive") Boolean isActive,
	Boolean writeProtectAuto) {
}
