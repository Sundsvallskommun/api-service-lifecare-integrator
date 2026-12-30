package se.sundsvall.lifecareintegrator.api;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.AddJobStimulusPeriodRequest;
import se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareJobStimulusResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PERIODS_PATH = "/{municipalityId}/family-care/services/{serviceId}/job-stimulus-periods";

	@MockitoBean
	private FamilyCareJobStimulusService jobStimulusServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(jobStimulusServiceMock);
	}

	@Test
	void addJobStimulusPeriodWithoutFromDate() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PERIODS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(AddJobStimulusPeriodRequest.create())
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("fromDate", "must not be null"));
	}

	@Test
	void addJobStimulusPeriodWithoutBody() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PERIODS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.contentType(APPLICATION_JSON)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
	}

	@Test
	void addJobStimulusPeriodWithInvalidServiceId() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PERIODS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(Map.of("fromDate", "2028-01-15"))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("addJobStimulusPeriod.serviceId", "must be greater than 0"));
	}

	@Test
	void getJobStimulusPeriodsWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERIODS_PATH).build(Map.of("municipalityId", "666", "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getJobStimulusPeriods.municipalityId", "not a valid municipality ID"));
	}
}
