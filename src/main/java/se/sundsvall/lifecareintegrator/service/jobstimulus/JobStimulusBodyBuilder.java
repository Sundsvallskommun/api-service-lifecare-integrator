package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulusPeriod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulusPerson;

/**
 * Builds the Calculation/SaveJobStimulus body that adds a period for the applicant, the way Lifecare's web app does.
 * SaveJobStimulus replaces both persons' whole sets of periods, so every period Lifecare holds goes back in its order,
 * the co-applicant's too, with isValid and minDate added. The new period goes last among the applicant's with only what
 * the web app gives a new one; Lifecare numbers it.
 */
final class JobStimulusBodyBuilder {

	/** The web app's minDate for a person's first period. */
	private static final int NO_PREVIOUS_END = 0;

	private JobStimulusBodyBuilder() {}

	static LifecareJobStimulus buildPeriodAdded(final LifecareJobStimulus current, final String fromDate, final String toDate) {
		final var applicant = current.applicant();
		final var added = new LifecareJobStimulusPeriod(null, applicant.personId(), applicant.personIdFormatted(), fromDate, toDate, false, null, null, Map.of());
		final var coApplicant = Optional.ofNullable(current.coApplicant())
			.map(person -> toSentBack(person, List.of()))
			.orElseGet(JobStimulusBodyBuilder::toNoCoApplicant);
		return new LifecareJobStimulus(toSentBack(applicant, List.of(added)), coApplicant, Map.of());
	}

	private static LifecareJobStimulusPerson toSentBack(final LifecareJobStimulusPerson person, final List<LifecareJobStimulusPeriod> added) {
		final var existing = Optional.ofNullable(person.periods()).orElse(List.of());
		final var periods = new ArrayList<LifecareJobStimulusPeriod>();
		for (var index = 0; index < existing.size(); index++) {
			periods.add(toSentBack(existing.get(index), findPreviousEnd(existing, index)));
		}
		periods.addAll(added);
		return new LifecareJobStimulusPerson(periods, person.personId(), person.name(), person.personIdFormatted(), person.other());
	}

	private static LifecareJobStimulusPeriod toSentBack(final LifecareJobStimulusPeriod period, final Object minDate) {
		return new LifecareJobStimulusPeriod(period.jobStimulusId(), period.personId(), period.personIdFormatted(), period.fromDate(), period.toDate(), period.markedForRemoval(),
			true, minDate, period.other());
	}

	/** The end of the period before the one at index, 0 for the first or when that period has no toDate. */
	private static Object findPreviousEnd(final List<LifecareJobStimulusPeriod> periods, final int index) {
		if (index == 0) {
			return NO_PREVIOUS_END;
		}
		return Optional.<Object>ofNullable(periods.get(index - 1).toDate()).orElse(NO_PREVIOUS_END);
	}

	/** The empty co-applicant the web app sends for a household without one. */
	private static LifecareJobStimulusPerson toNoCoApplicant() {
		return new LifecareJobStimulusPerson(List.of(), "", "", "", Map.of());
	}
}
