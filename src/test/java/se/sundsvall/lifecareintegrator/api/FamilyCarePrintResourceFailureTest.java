package se.sundsvall.lifecareintegrator.api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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
import se.sundsvall.lifecareintegrator.service.print.FamilyCarePrintService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCarePrintResourceFailureTest {

	private static final String INVALID_MUNICIPALITY_ID = "bad-municipality";
	private static final String NOT_A_MUNICIPALITY_ID = "not a valid municipality ID";
	private static final String NOT_POSITIVE = "must be greater than 0";

	@MockitoBean
	private FamilyCarePrintService serviceMock;

	@Autowired
	private WebTestClient webTestClient;

	@ParameterizedTest
	@CsvSource({
		"/norm-calculations/%s/pdf, getNormCalculationPdf.calculationId",
		"/decisions/%s/pdf, getDecisionPdf.decisionId",
		"/documents/%s/pdf, getDocumentPdf.id"
	})
	void idThatIsNotPositiveIsRefused(final String path, final String field) {
		assertViolation(readViolations(getPdf("/2281/family-care" + path.formatted("0"))), field, NOT_POSITIVE);
		assertViolation(readViolations(getPdf("/2281/family-care" + path.formatted("-1"))), field, NOT_POSITIVE);

		verifyNoInteractions(serviceMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"abc", "99999999999999999999"
	})
	void idThatIsNotANumberIsRefused(final String id) {
		assertBadRequest(getPdf("/2281/family-care/norm-calculations/" + id + "/pdf"), "calculationId");
		assertBadRequest(getPdf("/2281/family-care/decisions/" + id + "/pdf"), "decisionId");
		assertBadRequest(getPdf("/2281/family-care/documents/" + id + "/pdf"), "id");

		verifyNoInteractions(serviceMock);
	}

	@ParameterizedTest
	@CsvSource({
		"/norm-calculations/7/pdf, getNormCalculationPdf",
		"/decisions/9/pdf, getDecisionPdf",
		"/documents/1/pdf, getDocumentPdf"
	})
	void invalidMunicipalityIdIsRefused(final String path, final String operation) {
		assertViolation(readViolations(getPdf("/" + INVALID_MUNICIPALITY_ID + "/family-care" + path)), operation + ".municipalityId", NOT_A_MUNICIPALITY_ID);

		verifyNoInteractions(serviceMock);
	}

	@Test
	void printThatIsNotAPdfIsBadGateway() {
		when(serviceMock.getDecisionPdf("2281", 9)).thenThrow(Problem.valueOf(BAD_GATEWAY, "Lifecare answered the print with something that is not a PDF"));

		getPdf("/2281/family-care/decisions/9/pdf")
			.expectStatus().isEqualTo(502)
			.expectBody()
			.jsonPath("$.detail").isEqualTo("Lifecare answered the print with something that is not a PDF");

		verify(serviceMock).getDecisionPdf("2281", 9);
		verifyNoMoreInteractions(serviceMock);
	}

	private WebTestClient.ResponseSpec getPdf(final String uri) {
		return webTestClient.get().uri(uri).accept(APPLICATION_PDF).header(JWT_ASSERTION_HEADER, JWT).header(X_SENT_BY, SENT_BY).exchange();
	}

	private static ConstraintViolationProblem readViolations(final WebTestClient.ResponseSpec response) {
		return response
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	private static void assertViolation(final ConstraintViolationProblem response, final String field, final String message) {
		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple(field, message));
	}

	private static void assertBadRequest(final WebTestClient.ResponseSpec response, final String parameter) {
		response.expectStatus().isBadRequest()
			.expectBody()
			.jsonPath("$.status").isEqualTo(400)
			.jsonPath("$.title").isEqualTo("Bad Request")
			.jsonPath("$.detail").value(String.class, detail -> assertThat(detail).contains("'" + parameter + "'"));
	}
}
