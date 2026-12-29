package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonRawValue;

/**
 * What Calculation/GetJobStimuliForCalculation takes: the normberäkning and the service's jobbstimulans periods.
 *
 * @param jobStimulus Calculation/GetJobStimulusForService's answer, sent as Lifecare answered it
 */
@JsonPropertyOrder({
	"calculation", "jobStimulus"
})
public record LifecareJobStimuliRequest(
	LifecareCalculation calculation,
	@JsonRawValue String jobStimulus) {
}
