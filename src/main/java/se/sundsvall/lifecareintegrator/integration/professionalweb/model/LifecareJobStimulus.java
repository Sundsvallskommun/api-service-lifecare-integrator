package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/**
 * A service's job stimulus periods, as Calculation/GetJobStimulusForService answers them and
 * Calculation/SaveJobStimulus
 * takes and answers them.
 *
 * @param coApplicant null on a service without a co-applicant
 */
public record LifecareJobStimulus(
	LifecareJobStimulusPerson applicant,
	LifecareJobStimulusPerson coApplicant) {
}
