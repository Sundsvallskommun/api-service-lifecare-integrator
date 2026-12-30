package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.familycare.AddJobStimulusPeriodRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriodsResponse;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.service.AccessLogService;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusBodyBuilder.buildPeriodAdded;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toJobStimulusObject;

/**
 * A service's job stimulus (jobbstimulans) periods in Lifecare: the ones registered, and adding one for the applicant
 * the way Lifecare's web app does. Lifecare gives every period a new id each time the periods are saved.
 */
@Service
public class FamilyCareJobStimulusService {

	static final String NO_APPLICANT = "The service has no applicant in Lifecare";
	static final String NO_END_DATE = "Lifecare gave no end date for a job stimulus period starting %s";
	static final String SAVED_WITHOUT_PERIODS = "Lifecare saved the job stimulus period but answered without the periods. Read the service's periods before adding it again";

	private final ProfessionalWebIntegration integration;
	private final AccessLogService accessLogService;

	public FamilyCareJobStimulusService(final ProfessionalWebIntegration integration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.accessLogService = accessLogService;
	}

	public JobStimulusPeriodsResponse getJobStimulusPeriods(final String municipalityId, final long serviceId) {
		final var jobStimulus = integration.getJobStimulusForService(serviceId);
		final var periods = jobStimulus.map(JobStimulusViewMapper::toJobStimulusPeriods).orElse(List.of());
		if (jobStimulus.isPresent()) {
			accessLogService.logReads(municipalityId, List.of(toJobStimulusObject(serviceId)));
		}
		return JobStimulusPeriodsResponse.create().withPeriods(periods);
	}

	/**
	 * Adds a period for the service's applicant, ending where Lifecare says unless the request gives an end.
	 *
	 * @return every period after the save, with the ids Lifecare gave them
	 */
	public JobStimulusPeriodsResponse addJobStimulusPeriod(final String municipalityId, final long serviceId, final AddJobStimulusPeriodRequest request) {
		final var current = integration.getJobStimulusForService(serviceId)
			.filter(jobStimulus -> jobStimulus.applicant() != null)
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, NO_APPLICANT));
		final var toDate = Optional.ofNullable(request.getToDate())
			.map(LocalDate::toString)
			.orElseGet(() -> readToDate(request.getFromDate()));

		final var saved = integration.saveJobStimulus(buildPeriodAdded(current, request.getFromDate().toString(), toDate));
		accessLogService.logWrite(municipalityId, UPDATE, toJobStimulusObject(serviceId));
		return saved.map(JobStimulusViewMapper::toJobStimulusPeriods)
			.map(periods -> JobStimulusPeriodsResponse.create().withPeriods(periods))
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, SAVED_WITHOUT_PERIODS));
	}

	private String readToDate(final LocalDate fromDate) {
		return integration.getJobStimulusToDate(fromDate)
			.filter(StringUtils::hasText)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_END_DATE.formatted(fromDate)));
	}
}
