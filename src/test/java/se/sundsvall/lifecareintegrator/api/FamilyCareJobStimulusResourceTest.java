package se.sundsvall.lifecareintegrator.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.AddJobStimulusPeriodRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriod;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriodsResponse;
import se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareJobStimulusResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 24;
	private static final String PERIODS_PATH = "/{municipalityId}/family-care/services/{serviceId}/job-stimulus-periods";
	private static final Map<String, Object> PATH_VARIABLES = Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID);
	private static final JobStimulusPeriodsResponse PERIODS = JobStimulusPeriodsResponse.create().withPeriods(List.of(
		JobStimulusPeriod.create().withId(101).withRole("APPLICANT").withFromDate(LocalDate.parse("2026-01-01")).withToDate(LocalDate.parse("2027-12-31")),
		JobStimulusPeriod.create().withId(201).withRole("CO_APPLICANT").withFromDate(LocalDate.parse("2026-03-01"))));

	@MockitoBean
	private FamilyCareJobStimulusService jobStimulusServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(jobStimulusServiceMock);
	}

	@Test
	void getJobStimulusPeriods() {
		// Mock
		when(jobStimulusServiceMock.getJobStimulusPeriods(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(PERIODS);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(PERIODS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(JobStimulusPeriodsResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(PERIODS);
		verify(jobStimulusServiceMock).getJobStimulusPeriods(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void addJobStimulusPeriod() {
		// Mock
		final var request = AddJobStimulusPeriodRequest.create().withFromDate(LocalDate.parse("2028-01-15"));
		when(jobStimulusServiceMock.addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(PERIODS);

		// Call
		final var result = webTestClient.post()
			.uri(builder -> builder.path(PERIODS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/job-stimulus-periods")
			.expectBody(JobStimulusPeriodsResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(PERIODS);
		verify(jobStimulusServiceMock).addJobStimulusPeriod(MUNICIPALITY_ID, SERVICE_ID, request);
	}
}
