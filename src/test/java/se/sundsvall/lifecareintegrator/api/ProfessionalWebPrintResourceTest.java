package se.sundsvall.lifecareintegrator.api;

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
import static org.springframework.http.HttpStatus.NOT_ACCEPTABLE;
import static org.springframework.http.MediaType.ALL;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class ProfessionalWebPrintResourceTest {

	private static final byte[] PDF = "%PDF-1.4\nbinaryå".getBytes(UTF_8);

	@MockitoBean
	private ProfessionalWebService serviceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getCalculationPdf() {
		when(serviceMock.getCalculationPdf("2281", 7)).thenReturn(PDF);

		assertThat(getPdf("/2281/professional-web/calculations/7/pdf")).isEqualTo(PDF);
		verify(serviceMock).getCalculationPdf("2281", 7);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getDecisionPdf() {
		when(serviceMock.getDecisionPdf("2281", 9)).thenReturn(PDF);

		assertThat(getPdf("/2281/professional-web/decisions/9/pdf")).isEqualTo(PDF);
		verify(serviceMock).getDecisionPdf("2281", 9);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void getDocumentPdf() {
		when(serviceMock.getDocumentPdf("2281", 1)).thenReturn(PDF);

		assertThat(getPdf("/2281/professional-web/documents/1/pdf")).isEqualTo(PDF);
		verify(serviceMock).getDocumentPdf("2281", 1);
		verifyNoMoreInteractions(serviceMock);
	}

	@Test
	void printAskedForWithAnyMediaTypeIsNotAcceptable() {
		when(serviceMock.getDecisionPdf("2281", 9)).thenReturn(PDF);

		webTestClient.get().uri("/2281/professional-web/decisions/9/pdf")
			.accept(ALL)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isEqualTo(NOT_ACCEPTABLE);
	}

	private byte[] getPdf(final String uri) {
		return webTestClient.get().uri(uri)
			.accept(APPLICATION_PDF)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_PDF)
			.expectBody(byte[].class).returnResult().getResponseBody();
	}
}
