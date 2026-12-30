package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.AddJobStimulusPeriodRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService.NO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService.NO_END_DATE;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService.SAVED_WITHOUT_PERIODS;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.CURRENT;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.CURRENT_SAVED;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.jobStimulus;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.tree;

@ExtendWith(MockitoExtension.class)
class FamilyCareJobStimulusServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 24;
	private static final LocalDate FROM_DATE = LocalDate.parse("2028-01-15");
	private static final AccessedObject JOB_STIMULUS_OBJECT = new AccessedObject(FAMILY_CARE, JOB_STIMULUS, "24", null, "24", null);

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<LifecareJobStimulus> bodyCaptor;

	@InjectMocks
	private FamilyCareJobStimulusService service;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(integrationMock, accessLogServiceMock);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	@Test
	void getJobStimulusPeriodsAnswersThePeriodsAndLogsTheRead() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));

		final var periods = service.getJobStimulusPeriods(MUNICIPALITY_ID, SERVICE_ID).getPeriods();

		assertThat(periods).extracting(JobStimulusPeriod::getId).containsExactly(101, 102, 103);
		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(JOB_STIMULUS_OBJECT));
	}

	@Test
	void getJobStimulusPeriodsLogsNothingWhenLifecareAnswersNothing() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertThat(service.getJobStimulusPeriods(MUNICIPALITY_ID, SERVICE_ID).getPeriods()).isEmpty();

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
	}

	@Test
	void addJobStimulusPeriodAsksLifecareForTheEndAndSavesTheCapturedBody() {
		final var saved = jobStimulus(CURRENT_SAVED);
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.getJobStimulusToDate(FROM_DATE)).thenReturn(Optional.of("2030-01-14"));
		when(integrationMock.saveJobStimulus(any(LifecareJobStimulus.class))).thenReturn(Optional.of(saved));

		final var periods = service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE)).getPeriods();

		assertThat(periods).extracting(JobStimulusPeriod::getFromDate).containsExactly(
			LocalDate.parse("2021-01-01"), LocalDate.parse("2022-07-08"), LocalDate.parse("2026-01-01"), FROM_DATE);
		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).getJobStimulusToDate(FROM_DATE);
		verify(integrationMock).saveJobStimulus(bodyCaptor.capture());
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(tree(CURRENT_SAVED));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, JOB_STIMULUS_OBJECT);
	}

	@Test
	void addJobStimulusPeriodWithAnEndDoesNotAskLifecareForOne() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.saveJobStimulus(any(LifecareJobStimulus.class))).thenReturn(Optional.of(jobStimulus(CURRENT_SAVED)));

		service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE).withToDate(LocalDate.parse("2028-12-31")));

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).saveJobStimulus(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().applicant().periods().getLast().toDate()).isEqualTo("2028-12-31");
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, JOB_STIMULUS_OBJECT);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"", " "
	})
	void addJobStimulusPeriodFailsWhenLifecareGivesABlankEnd(final String toDate) {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.getJobStimulusToDate(FROM_DATE)).thenReturn(Optional.of(toDate));

		assertProblem(catchThrowable(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE))),
			BAD_GATEWAY, NO_END_DATE.formatted(FROM_DATE));

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).getJobStimulusToDate(FROM_DATE);
	}

	@Test
	void addJobStimulusPeriodFailsWhenLifecareGivesNoEnd() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.getJobStimulusToDate(FROM_DATE)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE))),
			BAD_GATEWAY, "Lifecare gave no end date for a job stimulus period starting 2028-01-15");

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).getJobStimulusToDate(FROM_DATE);
	}

	@Test
	void addJobStimulusPeriodRefusesAServiceWithoutApplicant() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(new LifecareJobStimulus(null, null, null)));

		assertProblem(catchThrowable(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE))),
			UNPROCESSABLE_CONTENT, NO_APPLICANT);

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
	}

	@Test
	void addJobStimulusPeriodRefusesAServiceLifecareAnswersNothingFor() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE))),
			UNPROCESSABLE_CONTENT, NO_APPLICANT);

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
	}

	@Test
	void addJobStimulusPeriodLogsTheSaveAndFailsWhenLifecareAnswersWithoutThePeriods() {
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.saveJobStimulus(any(LifecareJobStimulus.class))).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID,
			AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE).withToDate(LocalDate.parse("2028-12-31")))), BAD_GATEWAY, SAVED_WITHOUT_PERIODS);

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).saveJobStimulus(any(LifecareJobStimulus.class));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, JOB_STIMULUS_OBJECT);
	}

	@Test
	void addJobStimulusPeriodPassesLifecaresRefusalOnWithoutLogging() {
		final var refusal = Problem.valueOf(UNPROCESSABLE_CONTENT, "Perioden överlappar");
		when(integrationMock.getJobStimulusForService(SERVICE_ID)).thenReturn(Optional.of(jobStimulus(CURRENT)));
		when(integrationMock.saveJobStimulus(any(LifecareJobStimulus.class))).thenThrow(refusal);

		assertThatThrownBy(() -> service.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID,
			AddJobStimulusPeriodRequest.create().withFromDate(FROM_DATE).withToDate(LocalDate.parse("2028-12-31")))).isSameAs(refusal);

		verify(integrationMock).getJobStimulusForService(SERVICE_ID);
		verify(integrationMock).saveJobStimulus(any(LifecareJobStimulus.class));
	}
}
