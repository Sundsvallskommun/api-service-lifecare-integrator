package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** Calculation/GetJobStimuliForCalculation's answer: who has jobbstimulans in the normberäkning's period. */
public record LifecareJobStimuliMarking(
	Boolean hasApplicantJobStimuli,
	Boolean hasCoApplicantJobStimuli) {
}
