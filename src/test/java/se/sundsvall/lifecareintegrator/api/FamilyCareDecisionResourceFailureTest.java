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
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService;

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
class FamilyCareDecisionResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String DECISIONS_PATH = "/{municipalityId}/family-care/services/{serviceId}/decisions";
	private static final String DECISION_PATH = "/{municipalityId}/family-care/decisions/{decisionId}";

	@MockitoBean
	private FamilyCareDecisionService decisionServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(decisionServiceMock);
	}

	private ConstraintViolationProblem expectViolations(final WebTestClient.RequestHeadersSpec<?> request) {
		return request
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	@Test
	void registerDecisionWithoutDecisionType() {
		final var response = expectViolations(webTestClient.post()
			.uri(builder -> builder.path(DECISIONS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.bodyValue(DecisionRequest.create()));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("decisionTypeCode", "must not be null"));
	}

	@Test
	void registerDecisionWithInvalidCalculationId() {
		final var response = expectViolations(webTestClient.post()
			.uri(builder -> builder.path(DECISIONS_PATH).queryParam("calculationId", 0).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.bodyValue(DecisionRequest.create().withDecisionTypeCode(153)));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("registerDecision.calculationId", "must be greater than 0"));
	}

	@Test
	void changeDecisionWithTooLongMessage() {
		final var response = expectViolations(webTestClient.put()
			.uri(builder -> builder.path(DECISION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "decisionId", 98)))
			.bodyValue(DecisionRequest.create().withDecisionTypeCode(153).withMessage("x".repeat(1048577))));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("message", "size must be between 0 and 1048576"));
	}

	@Test
	void changeDecisionWithoutBody() {
		final var response = webTestClient.put()
			.uri(builder -> builder.path(DECISION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "decisionId", 98)))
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
	void getDecisionTypesWithInvalidServiceId() {
		final var response = expectViolations(webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/services/{serviceId}/decision-types").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0))));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getDecisionTypes.serviceId", "must be greater than 0"));
	}

	@Test
	void getDecisionTypeReasonsWithInvalidCode() {
		final var response = expectViolations(webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/decision-types/{code}/reasons").build(Map.of("municipalityId", MUNICIPALITY_ID, "code", 0))));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getDecisionTypeReasons.code", "must be greater than 0"));
	}

	@Test
	void getSavedDecisionWithInvalidMunicipalityId() {
		final var response = expectViolations(webTestClient.get()
			.uri(builder -> builder.path(DECISION_PATH).build(Map.of("municipalityId", "666", "decisionId", 98))));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getSavedDecision.municipalityId", "not a valid municipality ID"));
	}
}
