package se.sundsvall.lifecareintegrator.api;

import java.math.BigDecimal;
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
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReason;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReasonsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionType;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.SavedDecision;
import se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareDecisionResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 24;
	private static final long DECISION_ID = 98;
	private static final String DECISIONS_PATH = "/{municipalityId}/family-care/services/{serviceId}/decisions";
	private static final String DECISION_PATH = "/{municipalityId}/family-care/decisions/{decisionId}";

	@MockitoBean
	private FamilyCareDecisionService decisionServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(decisionServiceMock);
	}

	private static DecisionRequest request() {
		return DecisionRequest.create()
			.withDecisionTypeCode(153)
			.withPeriodFrom(LocalDate.parse("2026-09-01"))
			.withPeriodTo(LocalDate.parse("2026-09-30"))
			.withAmount(new BigDecimal("3000"))
			.withReasonCode(19)
			.withMessage("<p>Beslut</p>")
			.withWriteProtect(false);
	}

	@Test
	void getDecisionTypes() {
		// Mock
		final var types = DecisionTypesResponse.create().withDecisionTypes(List.of(DecisionType.create().withCode(153).withName("bifall").withCategory(0)));
		when(decisionServiceMock.getDecisionTypes(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(types);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/services/{serviceId}/decision-types").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId",
				SERVICE_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(DecisionTypesResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(types);
		verify(decisionServiceMock).getDecisionTypes(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void getDecisionTypeReasons() {
		// Mock
		final var reasons = DecisionReasonsResponse.create().withReasons(List.of(DecisionReason.create().withCode(19).withName("Deltid").withHeader("Arbete")));
		when(decisionServiceMock.getDecisionReasons(153)).thenReturn(reasons);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/decision-types/{code}/reasons").build(Map.of("municipalityId", MUNICIPALITY_ID, "code", 153)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(DecisionReasonsResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(reasons);
		verify(decisionServiceMock).getDecisionReasons(153);
	}

	@Test
	void registerDecision() {
		// Mock
		when(decisionServiceMock.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, request())).thenReturn(CreateResponse.create().withId(99));

		// Call
		final var result = webTestClient.post()
			.uri(builder -> builder.path(DECISIONS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request())
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/decisions/99")
			.expectBody(CreateResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CreateResponse.create().withId(99));
		verify(decisionServiceMock).createDecision(MUNICIPALITY_ID, SERVICE_ID, null, request());
	}

	@Test
	void registerDecisionFromANormCalculation() {
		// Mock
		when(decisionServiceMock.createDecision(MUNICIPALITY_ID, SERVICE_ID, 25L, request())).thenReturn(CreateResponse.create().withId(99));

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(DECISIONS_PATH).queryParam("calculationId", 25).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request())
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/decisions/99");

		// Verification
		verify(decisionServiceMock).createDecision(MUNICIPALITY_ID, SERVICE_ID, 25L, request());
	}

	@Test
	void getSavedDecision() {
		// Mock
		final var decision = SavedDecision.create().withId(98).withDecisionTypeCode(153).withCategory(0).withAmount(new BigDecimal("3000")).withLocked(false);
		when(decisionServiceMock.getDecision(MUNICIPALITY_ID, DECISION_ID)).thenReturn(decision);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(DECISION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "decisionId", DECISION_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(SavedDecision.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(decision);
		verify(decisionServiceMock).getDecision(MUNICIPALITY_ID, DECISION_ID);
	}

	@Test
	void changeDecision() {
		// Call
		webTestClient.put()
			.uri(builder -> builder.path(DECISION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "decisionId", DECISION_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.accept(APPLICATION_JSON)
			.bodyValue(request())
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		// Verification
		verify(decisionServiceMock).updateDecision(MUNICIPALITY_ID, DECISION_ID, request());
	}
}
