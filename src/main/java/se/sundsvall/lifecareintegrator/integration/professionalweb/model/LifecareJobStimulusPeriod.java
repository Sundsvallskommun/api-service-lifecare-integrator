package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A job stimulus period. A new one has no jobStimulusId, isValid or minDate, and is sent without them.
 *
 * @param toDate  an empty string for a period without an end
 * @param minDate the end of the person's period before it, or 0 for the first; set only on a period sent back
 * @param other   Lifecare's fields this model does not type, sent back unchanged because Lifecare's SaveJobStimulus
 *                overwrites the whole object
 */
public record LifecareJobStimulusPeriod(
	@JsonInclude(NON_NULL) Integer jobStimulusId,
	String personId,
	String personIdFormatted,
	String fromDate,
	String toDate,
	Boolean markedForRemoval,
	@JsonInclude(NON_NULL) @JsonProperty("isValid") Boolean isValid,
	@JsonInclude(NON_NULL) Object minDate,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
