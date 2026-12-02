package se.sundsvall.lifecareintegrator.api.legacy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.professionalweb.legacy.ProfessionalWebExchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.BEARER;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class ProfessionalWebResourceFailureTest {

	private static final String INVALID_MUNICIPALITY_ID = "bad-municipality-id";
	private static final String PATH = "/{municipalityId}/professional-web/exchange";
	private static final String VALID_MUNICIPALITY_ID = "2281";

	@MockitoBean
	private ProfessionalWebExchange exchangeMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void exchangeWithInvalidMunicipalityId() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", INVALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "api2/Calculation/GetCalculation"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("exchange.municipalityId", "not a valid municipality ID"));

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void pathOutsideApi2IsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "../WE.Flow.Html"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void unknownMethodIsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "PUT", "path", "api2/x"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	/**
	 * A traversal that starts with the required {@code api2}/{@code RenderPdf} prefix must be refused just like one
	 * that never carries the prefix at all ({@link #pathOutsideApi2IsRefused()}) — the whole point of the prefix check
	 * is defeated if {@code ..} segments are still allowed to walk back out of it.
	 */
	@Test
	void sameModuleTraversalImmediatelyAfterPrefixIsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "api2/../../IdentityPortalWeb/Login"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void shortSameModuleTraversalIsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "api2/../x"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void renderPdfSameModuleTraversalIsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "RenderPdf/../../x"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void deeperSameModuleTraversalIsRefused() {
		webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(Map.of("method", "GET", "path", "api2/a/../../x"))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest();

		verifyNoInteractions(exchangeMock);
	}

	@Test
	void formWithMethodGetIsRefused() {
		final var response = post(Map.of("method", "GET", "path", "RenderPdf/PrintDecision", "form", List.of(Map.of("name", "a", "value", "b"))));

		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("formOnlyForPost", "form is only allowed for method POST"));
		verifyNoInteractions(exchangeMock);
	}

	@Test
	void formWithMethodDeleteIsRefused() {
		final var response = post(Map.of("method", "DELETE", "path", "api2/x", "form", List.of(Map.of("name", "a", "value", "b"))));

		assertThat(response.getViolations())
			.extracting(Violation::message)
			.containsExactly("form is only allowed for method POST");
		verifyNoInteractions(exchangeMock);
	}

	@Test
	void formTogetherWithBodyIsRefused() {
		final var response = post(Map.of("method", "POST", "path", "RenderPdf/PrintDecision", "body", Map.of("a", 1), "form", List.of(Map.of("name", "a", "value", "b"))));

		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("formWithoutBody", "form cannot be combined with body"));
		verifyNoInteractions(exchangeMock);
	}

	@Test
	void formWithBlankNameIsRefused() {
		final var response = post(Map.of("method", "POST", "path", "RenderPdf/PrintDecision", "form", List.of(Map.of("name", " ", "value", "b"))));

		assertThat(response.getViolations())
			.extracting(Violation::field)
			.containsExactly("form[0].name");
		verifyNoInteractions(exchangeMock);
	}

	@Test
	void formWithoutValueIsRefused() {
		final var response = post(Map.of("method", "POST", "path", "RenderPdf/PrintDecision", "form", List.of(Map.of("name", "a"))));

		assertThat(response.getViolations())
			.extracting(Violation::field)
			.containsExactly("form[0].value");
		verifyNoInteractions(exchangeMock);
	}

	private ConstraintViolationProblem post(final Map<String, Object> request) {
		final var problem = webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", VALID_MUNICIPALITY_ID)))
			.bodyValue(request)
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
		assertThat(problem).isNotNull();
		return problem;
	}
}
