package se.sundsvall.lifecareintegrator.api;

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
class ProfessionalWebDocumentResourceTest {

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String LIFECARE_JSON = "{\"documentId\":1,\"content\":\"Anteckning åäö\",\"personnummer\":\"191212121212\"}";
	private static final String BODY = "{\"documentId\": 1,\n \"content\": \"Anteckning åäö\", \"unknown\": {\"a\": [1, 2.50]}}";

	@MockitoBean
	private ProfessionalWebService serviceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getDocuments() {
		when(serviceMock.getDocuments("2281", PARTY_ID)).thenReturn("[]".getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/persons/" + PARTY_ID + "/documents")).isEqualTo("[]");
		verify(serviceMock).getDocuments("2281", PARTY_ID);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getJournalNote() {
		when(serviceMock.getJournalNote("2281", 1)).thenReturn(LIFECARE_JSON.getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/journal-notes/1")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).getJournalNote("2281", 1);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getJournalNoteForEdit() {
		when(serviceMock.getJournalNoteForEdit("2281", 1)).thenReturn(LIFECARE_JSON.getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/journal-notes/1/edit")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).getJournalNoteForEdit("2281", 1);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getDocument() {
		when(serviceMock.getDocument("2281", 1)).thenReturn(LIFECARE_JSON.getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/documents/1")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).getDocument("2281", 1);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getDocumentForEdit() {
		when(serviceMock.getDocumentForEdit("2281", 1)).thenReturn(LIFECARE_JSON.getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/documents/1/edit")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).getDocumentForEdit("2281", 1);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getProposals() {
		when(serviceMock.getJournalNoteProposal("2281", 42)).thenReturn("{\"note\":1}".getBytes(UTF_8));
		when(serviceMock.getDocumentProposal("2281", 42)).thenReturn("{\"document\":1}".getBytes(UTF_8));

		assertThat(getJson("/2281/professional-web/services/42/journal-notes/proposal")).isEqualTo("{\"note\":1}");
		assertThat(getJson("/2281/professional-web/services/42/documents/proposal")).isEqualTo("{\"document\":1}");
		verify(serviceMock).getJournalNoteProposal("2281", 42);
		verify(serviceMock).getDocumentProposal("2281", 42);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void createJournalNoteAnswersCreatedWithLifecaresBody() {
		when(serviceMock.createJournalNote("2281", BODY.getBytes(UTF_8))).thenReturn(Optional.of("{\"documentId\":1}".getBytes(UTF_8)));

		assertThat(post("/2281/professional-web/journal-notes")).isEqualTo("{\"documentId\":1}");
		verify(serviceMock).createJournalNote("2281", BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void createDocumentAnswersCreatedWithLifecaresBody() {
		when(serviceMock.createDocument("2281", BODY.getBytes(UTF_8))).thenReturn(Optional.of("{\"documentId\":2}".getBytes(UTF_8)));

		assertThat(post("/2281/professional-web/documents")).isEqualTo("{\"documentId\":2}");
		verify(serviceMock).createDocument("2281", BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void createWithoutLifecareAnswerIsNoContent() {
		when(serviceMock.createJournalNote("2281", "{}".getBytes(UTF_8))).thenReturn(Optional.empty());
		when(serviceMock.createDocument("2281", "{}".getBytes(UTF_8))).thenReturn(Optional.empty());

		webTestClient.post().uri("/2281/professional-web/journal-notes").contentType(APPLICATION_JSON).bodyValue("{}").header(JWT_ASSERTION_HEADER, JWT).header(X_SENT_BY, SENT_BY).exchange().expectStatus().isNoContent();
		webTestClient.post().uri("/2281/professional-web/documents").contentType(APPLICATION_JSON).bodyValue("{}").header(JWT_ASSERTION_HEADER, JWT).header(X_SENT_BY, SENT_BY).exchange().expectStatus().isNoContent();

		verify(serviceMock).createJournalNote("2281", "{}".getBytes(UTF_8));
		verify(serviceMock).createDocument("2281", "{}".getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void updateJournalNoteAnswersOkWithLifecaresBody() {
		when(serviceMock.updateJournalNote("2281", 1, BODY.getBytes(UTF_8))).thenReturn(Optional.of(LIFECARE_JSON.getBytes(UTF_8)));

		assertThat(put("/2281/professional-web/journal-notes/1")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).updateJournalNote("2281", 1, BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void updateDocumentAnswersOkWithLifecaresBody() {
		when(serviceMock.updateDocument("2281", 1, BODY.getBytes(UTF_8))).thenReturn(Optional.of(LIFECARE_JSON.getBytes(UTF_8)));

		assertThat(put("/2281/professional-web/documents/1")).isEqualTo(LIFECARE_JSON);
		verify(serviceMock).updateDocument("2281", 1, BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void updateWithoutLifecareAnswerIsNoContent() {
		when(serviceMock.updateJournalNote("2281", 1, BODY.getBytes(UTF_8))).thenReturn(Optional.empty());
		when(serviceMock.updateDocument("2281", 1, BODY.getBytes(UTF_8))).thenReturn(Optional.empty());

		webTestClient.put().uri("/2281/professional-web/journal-notes/1").contentType(APPLICATION_JSON).bodyValue(BODY.getBytes(UTF_8)).header(JWT_ASSERTION_HEADER, JWT).header(X_SENT_BY, SENT_BY).exchange()
			.expectStatus().isNoContent().expectBody().isEmpty();
		webTestClient.put().uri("/2281/professional-web/documents/1").contentType(APPLICATION_JSON).bodyValue(BODY.getBytes(UTF_8)).header(JWT_ASSERTION_HEADER, JWT).header(X_SENT_BY, SENT_BY).exchange()
			.expectStatus().isNoContent().expectBody().isEmpty();

		verify(serviceMock).updateJournalNote("2281", 1, BODY.getBytes(UTF_8));
		verify(serviceMock).updateDocument("2281", 1, BODY.getBytes(UTF_8));
		verifyNoMoreInteractions(serviceMock);
	}

	private String getJson(final String uri) {
		return webTestClient.get().uri(uri)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();
	}

	private String post(final String uri) {
		return webTestClient.post().uri(uri)
			.contentType(APPLICATION_JSON)
			.bodyValue(BODY.getBytes(UTF_8))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();
	}

	private String put(final String uri) {
		return webTestClient.put().uri(uri)
			.contentType(APPLICATION_JSON)
			.bodyValue(BODY.getBytes(UTF_8))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)
			.expectBody(String.class).returnResult().getResponseBody();
	}
}
