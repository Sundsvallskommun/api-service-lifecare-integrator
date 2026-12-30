package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * What Calculation/GetJobStimuliForCalculation takes: the normberäkning and the service's jobbstimulans periods.
 *
 * @param jobStimulus Calculation/GetJobStimulusForService's answer
 */
@JsonPropertyOrder({
	"calculation", "jobStimulus"
})
public record LifecareJobStimuliRequest(
	LifecareCalculation calculation,
	LifecareJobStimulus jobStimulus) {
}
