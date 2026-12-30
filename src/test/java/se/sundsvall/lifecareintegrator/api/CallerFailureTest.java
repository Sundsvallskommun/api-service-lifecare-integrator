package se.sundsvall.lifecareintegrator.api;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.service.FamilyCareService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class CallerFailureTest {

	private static final String PERSON_PATH = "/{municipalityId}/person";
	private static final Map<String, String> PATH_VARIABLES = Map.of("municipalityId", "2281");
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";

	@MockitoBean
	private FamilyCareService familyCareServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void callWithoutJwt() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH).queryParam("partyId", PARTY_ID).build(PATH_VARIABLES))
			.header(Identifier.HEADER_NAME, SENT_BY)
			.exchange()
			.expectStatus().isUnauthorized()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(UNAUTHORIZED);
		verifyNoInteractions(familyCareServiceMock);
	}

	@Test
	void callWithoutSentBy() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH).queryParam("partyId", PARTY_ID).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		verifyNoInteractions(familyCareServiceMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"/", "/actuator/health", "/api-docs", "/api-docs/swagger-config", "/swagger-ui/index.html"
	})
	void healthApiDocsAndSwaggerUiWithoutHeaders(final String path) {
		webTestClient.get().uri(path).exchange().expectStatus().is2xxSuccessful();
	}

	@Test
	void swaggerUiRedirectWithoutHeaders() {
		webTestClient.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection();
	}
}
