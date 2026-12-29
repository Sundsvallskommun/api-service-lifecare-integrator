package se.sundsvall.lifecareintegrator.api;

import java.math.BigDecimal;
import java.util.Collections;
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
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService;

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
class FamilyCarePaymentResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PAYMENTS_PATH = "/{municipalityId}/family-care/services/{serviceId}/payments";

	@MockitoBean
	private FamilyCarePaymentService paymentServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(paymentServiceMock);
	}

	private ConstraintViolationProblem postPayment(final Object body) {
		return webTestClient.post()
			.uri(builder -> builder.path(PAYMENTS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.bodyValue(body)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	@Test
	void registerPaymentWithMissingRequiredFields() {
		final var response = postPayment(RegisterPaymentRequest.create());

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("amount", "must not be null"),
				tuple("applicationMonth", "must not be null"),
				tuple("paymentMethodCode", "must not be null"),
				tuple("payeeId", "must not be null"));
	}

	@Test
	void registerPaymentWithInvalidFields() {
		final var request = RegisterPaymentRequest.create()
			.withAmount(new BigDecimal("-1.005"))
			.withApplicationMonth("2026-13")
			.withPaymentMethodCode(14)
			.withPayeeId(2)
			.withMessageLines(Collections.nCopies(8, "Rad"));

		final var response = postPayment(request);

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("amount", "must be greater than 0"),
				tuple("amount", "numeric value out of bounds (<10 digits>.<2 digits> expected)"),
				tuple("applicationMonth", "must be a month as yyyy-MM"),
				tuple("messageLines", "size must be between 0 and 7"));
	}

	@Test
	void registerPaymentWithoutBody() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PAYMENTS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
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
	void getPaymentOptionsWithInvalidServiceId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PAYMENTS_PATH + "/options").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0)))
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
			.containsExactly(tuple("getPaymentOptions.serviceId", "must be greater than 0"));
	}

	@Test
	void getPaymentsWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PAYMENTS_PATH).build(Map.of("municipalityId", "666", "serviceId", 24)))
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
			.containsExactly(tuple("getRegisteredPayments.municipalityId", "not a valid municipality ID"));
	}
}
