package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * A person a decision concerns.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecareDecisionPerson(
	String personId,
	String name,
	Boolean coApplicant,
	Boolean included,
	String personIdFormatted,
	String personIdAndName,
	Boolean receivedDateIsInvalid,
	@JsonProperty("isValid") Boolean isValid,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
