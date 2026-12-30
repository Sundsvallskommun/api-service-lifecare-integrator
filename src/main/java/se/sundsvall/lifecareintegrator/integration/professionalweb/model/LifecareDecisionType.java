package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * A decision type, as the proposal lists it and as a saved decision carries it in {@code type}. Its category is the
 * integer {@code type}.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecareDecisionType(
	Integer code,
	String name,
	Integer type,
	@JsonProperty("isActive") Boolean isActive,
	Boolean requiresFromDate,
	Boolean requiresToDate,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
