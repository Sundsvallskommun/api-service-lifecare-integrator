package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.util.List;
import java.util.Map;

/**
 * The applicant or the co-applicant with their job stimulus periods.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's SaveJobStimulus
 *              overwrites the whole object
 */
public record LifecareJobStimulusPerson(
	List<LifecareJobStimulusPeriod> periods,
	String personId,
	String name,
	String personIdFormatted,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
