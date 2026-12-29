package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** A type of reminder that can be put on an object, such as Manuell bevakning insats. */
public record LifecareReminderType(
	Integer id,
	String text,
	@JsonProperty("isActive") Boolean isActive) {
}
