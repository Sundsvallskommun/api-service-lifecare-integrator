package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** A reminder priority or status. */
public record LifecareReminderCode(
	Integer code,
	String text,
	@JsonProperty("isActive") Boolean isActive) {
}
