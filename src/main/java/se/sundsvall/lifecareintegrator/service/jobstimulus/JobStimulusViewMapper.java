package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulusPerson;

/** Maps Lifecare's job stimulus answer onto the service's periods, without the personnummer or the name. */
final class JobStimulusViewMapper {

	static final String APPLICANT = "APPLICANT";
	static final String CO_APPLICANT = "CO_APPLICANT";

	private JobStimulusViewMapper() {}

	/** The applicant's periods, then the co-applicant's, in Lifecare's order, leaving out those marked for removal. */
	static List<JobStimulusPeriod> toJobStimulusPeriods(final LifecareJobStimulus jobStimulus) {
		return Stream.concat(toPeriods(jobStimulus.applicant(), APPLICANT), toPeriods(jobStimulus.coApplicant(), CO_APPLICANT)).toList();
	}

	private static Stream<JobStimulusPeriod> toPeriods(final LifecareJobStimulusPerson person, final String role) {
		return Optional.ofNullable(person)
			.map(LifecareJobStimulusPerson::periods)
			.orElse(List.of())
			.stream()
			.filter(period -> !Boolean.TRUE.equals(period.markedForRemoval()))
			.map(period -> JobStimulusPeriod.create()
				.withId(period.jobStimulusId())
				.withRole(role)
				.withFromDate(toLocalDate(period.fromDate()))
				.withToDate(toLocalDate(period.toDate())));
	}

	/** Lifecare sends an empty string for a period without an end. */
	private static LocalDate toLocalDate(final String date) {
		return Optional.ofNullable(date)
			.filter(StringUtils::hasText)
			.map(LocalDate::parse)
			.orElse(null);
	}
}
