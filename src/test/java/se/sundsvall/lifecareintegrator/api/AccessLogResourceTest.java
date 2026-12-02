package se.sundsvall.lifecareintegrator.api;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.models.api.paging.PagingMetaData;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogEntry;
import se.sundsvall.lifecareintegrator.api.model.accesslog.PagedAccessLogResponse;
import se.sundsvall.lifecareintegrator.service.AccessLogService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.BEARER;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class AccessLogResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final Map<String, String> PATH_VARIABLES = Map.of("municipalityId", MUNICIPALITY_ID);
	private static final PagedAccessLogResponse RESPONSE = new PagedAccessLogResponse(
		List.of(AccessLogEntry.create().withObjectId("42")), PagingMetaData.create().withPage(1));

	@MockitoBean
	private AccessLogService accessLogServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getByObject() {
		when(accessLogServiceMock.getByObject(MUNICIPALITY_ID, "FAMILY_CARE", "DECISION", "42", 2, 10)).thenReturn(RESPONSE);

		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/access-log/objects")
				.queryParam("source", "FAMILY_CARE")
				.queryParam("type", "DECISION")
				.queryParam("id", "42")
				.queryParam("page", 2)
				.queryParam("limit", 10)
				.build(PATH_VARIABLES))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(PagedAccessLogResponse.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(RESPONSE);
		verify(accessLogServiceMock).getByObject(MUNICIPALITY_ID, "FAMILY_CARE", "DECISION", "42", 2, 10);
	}

	@Test
	void getByReference() {
		when(accessLogServiceMock.getByReference(MUNICIPALITY_ID, "ERRAND/42", 1, 100)).thenReturn(RESPONSE);

		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/access-log/references").queryParam("reference", "ERRAND/42").build(PATH_VARIABLES))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(PagedAccessLogResponse.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(RESPONSE);
		verify(accessLogServiceMock).getByReference(MUNICIPALITY_ID, "ERRAND/42", 1, 100);
	}

	@Test
	void getByUser() {
		when(accessLogServiceMock.getByUser(MUNICIPALITY_ID, "joe01doe", 1, 100)).thenReturn(RESPONSE);

		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/access-log/users").queryParam("user", "joe01doe").build(PATH_VARIABLES))
			.header(AUTHORIZATION, BEARER)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(PagedAccessLogResponse.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(RESPONSE);
		verify(accessLogServiceMock).getByUser(MUNICIPALITY_ID, "joe01doe", 1, 100);
	}
}
