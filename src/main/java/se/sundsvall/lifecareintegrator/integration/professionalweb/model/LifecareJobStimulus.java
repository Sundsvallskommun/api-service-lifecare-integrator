package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.util.Map;

/**
 * A service's job stimulus periods, as Calculation/GetJobStimulusForService answers them and
 * Calculation/SaveJobStimulus
 * takes and answers them.
 *
 * @param coApplicant null on a service without a co-applicant
 * @param other       the fields not read here, such as hasCoApplicant, sent back as they came
 */
public record LifecareJobStimulus(
	LifecareJobStimulusPerson applicant,
	LifecareJobStimulusPerson coApplicant,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
