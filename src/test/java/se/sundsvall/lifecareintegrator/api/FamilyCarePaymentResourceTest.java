package se.sundsvall.lifecareintegrator.api;

import java.math.BigDecimal;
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
import se.sundsvall.lifecareintegrator.api.model.familycare.Payee;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentRecipient;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPayment;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPaymentsResponse;
import se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCarePaymentResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 24;
	private static final String PAYMENTS_PATH = "/{municipalityId}/family-care/services/{serviceId}/payments";
	private static final Map<String, Object> PATH_VARIABLES = Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID);

	@MockitoBean
	private FamilyCarePaymentService paymentServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(paymentServiceMock);
	}

	@Test
	void getPaymentOptions() {
		// Mock
		final var options = PaymentOptions.create()
			.withPayees(List.of(Payee.create().withId(2).withLabel("Konto A")))
			.withProposal(PaymentProposal.create().withPaymentDate("2026-09-21").withAmount(new BigDecimal("3000")).withPayeeId(2));
		when(paymentServiceMock.getPaymentOptions(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(options);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(PAYMENTS_PATH + "/options").build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(PaymentOptions.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(options);
		verify(paymentServiceMock).getPaymentOptions(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void getRegisteredPayments() {
		// Mock
		final var payments = RegisteredPaymentsResponse.create()
			.withPayments(List.of(RegisteredPayment.create().withId(6).withPayDate("2026-09-21").withConcernedMonth("2026-09").withCancelled(false)));
		when(paymentServiceMock.getRegisteredPayments(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(payments);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(PAYMENTS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(RegisteredPaymentsResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(payments);
		verify(paymentServiceMock).getRegisteredPayments(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void registerPayment() {
		// Mock
		final var request = RegisterPaymentRequest.create()
			.withAmount(new BigDecimal("3000.50"))
			.withApplicationMonth("2026-09")
			.withPaymentMethodCode(14)
			.withPayeeId(2147483646)
			.withRecipient(PaymentRecipient.create().withName("Anna Andersson"))
			.withMessageLines(List.of("Rad 1"));
		when(paymentServiceMock.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(CreateResponse.create().withId(6));

		// Call
		final var result = webTestClient.post()
			.uri(builder -> builder.path(PAYMENTS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/payments")
			.expectBody(CreateResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CreateResponse.create().withId(6));
		verify(paymentServiceMock).registerPayment(MUNICIPALITY_ID, SERVICE_ID, request);
	}
}
