package se.sundsvall.lifecareintegrator.api;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.service.ProfessionalWebService;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Month.NOVEMBER;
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
class ProfessionalWebJobStimulusResourceTest {

	private static final String BODY = "{ \"personId\": \"19121212-1212\",\n \"text\": \"åäö\", \"unknown\": {\"a\": [1, 2.50]} }";

	@MockitoBean
	private ProfessionalWebService serviceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getJobStimulus() {
		when(serviceMock.getJobStimulus("2281", 42)).thenReturn("{\"periods\":[]}".getBytes(UTF_8));

		final var body = webTestClient.get().uri("/2281/professional-web/services/42/job-stimulus")
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();

		assertThat(body).isEqualTo("{\"periods\":[]}");
		verify(serviceMock).getJobStimulus("2281", 42);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getJobStimulusEndDateReturnsLifecaresBareString() {
		when(serviceMock.getJobStimulusEndDate(LocalDate.of(2026, NOVEMBER, 1))).thenReturn("\"2028-10-31\"".getBytes(UTF_8));

		final var body = webTestClient.get().uri("/2281/professional-web/job-stimulus/end-date?fromDate=2026-11-01")
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();

		assertThat(body).isEqualTo("\"2028-10-31\"");
		verify(serviceMock).getJobStimulusEndDate(LocalDate.of(2026, NOVEMBER, 1));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void saveJobStimulusAnswersOkWithLifecaresBody() {
		when(serviceMock.saveJobStimulus("2281", BODY.getBytes(UTF_8))).thenReturn(Optional.of("{\"saved\":true}".getBytes(UTF_8)));

		final var body = webTestClient.post().uri("/2281/professional-web/job-stimulus")
			.contentType(APPLICATION_JSON)
			.bodyValue(BODY.getBytes(UTF_8))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();

		assertThat(body).isEqualTo("{\"saved\":true}");
		verify(serviceMock).saveJobStimulus("2281", BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void saveJobStimulusWithoutLifecareAnswerIsNoContent() {
		when(serviceMock.saveJobStimulus("2281", "{}".getBytes(UTF_8))).thenReturn(Optional.empty());

		webTestClient.post().uri("/2281/professional-web/job-stimulus")
			.contentType(APPLICATION_JSON)
			.bodyValue("{}")
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		verify(serviceMock).saveJobStimulus("2281", "{}".getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}
}
