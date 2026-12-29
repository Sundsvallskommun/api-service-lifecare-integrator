package se.sundsvall.lifecareintegrator.api;

import java.util.Map;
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
import se.sundsvall.lifecareintegrator.service.AccessLogService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class AccessLogResourceFailureTest {

	private static final String OBJECTS_PATH = "/{municipalityId}/access-log/objects";

	@MockitoBean
	private AccessLogService accessLogServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getByObjectWithUnknownSourceAndType() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(OBJECTS_PATH)
				.queryParam("source", "LIFECARE")
				.queryParam("type", "ERRAND")
				.queryParam("id", "42")
				.build(Map.of("municipalityId", "2281")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field)
			.containsExactlyInAnyOrder("source", "type");
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getByObjectWithBlankId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(OBJECTS_PATH)
				.queryParam("source", "FAMILY_CARE")
				.queryParam("type", "DECISION")
				.queryParam("id", " ")
				.build(Map.of("municipalityId", "2281")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field).containsExactly("id");
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getByObjectWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(OBJECTS_PATH)
				.queryParam("source", "FAMILY_CARE")
				.queryParam("type", "DECISION")
				.queryParam("id", "42")
				.build(Map.of("municipalityId", "bad-municipality-id")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field).containsExactly("getByObject.municipalityId");
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getByObjectWithInvalidPaging() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(OBJECTS_PATH)
				.queryParam("source", "FAMILY_CARE")
				.queryParam("type", "DECISION")
				.queryParam("id", "42")
				.queryParam("page", 0)
				.build(Map.of("municipalityId", "2281")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field).containsExactly("page");
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getByReferenceWithoutReference() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/access-log/references").build(Map.of("municipalityId", "2281")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getByUserWithBlankUser() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/access-log/users").queryParam("user", "").build(Map.of("municipalityId", "2281")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations()).extracting(Violation::field).containsExactly("user");
		verifyNoInteractions(accessLogServiceMock);
	}
}
