package se.sundsvall.lifecareintegrator.service.payment;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import tools.jackson.core.type.TypeReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.PAYMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.CREATED_WITHOUT_ID;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.CREATE_UNANSWERED;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.NO_HOUSEHOLD;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.NO_PERSON_OR_PAY_DATE;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.NO_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService.SAME_PAYMENT;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.METHOD_NOT_IN_USE;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.capturedCreateBody;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.proposal;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.read;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.request;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.toTree;

@ExtendWith(MockitoExtension.class)
class FamilyCarePaymentServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 1;
	private static final String PERSON_ID = "19800101T001";
	private static final String PAY_DATE = "2026-09-21";

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<LifecarePayment> bodyCaptor;

	@InjectMocks
	private FamilyCarePaymentService service;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(integrationMock, accessLogServiceMock);
	}

	private static List<LifecareLatestPayment> registered(final String json) {
		return read(json, new TypeReference<List<LifecareLatestPayment>>() {});
	}

	private static LifecareCreatedPayment created(final Integer paymentId) {
		return new LifecareCreatedPayment(paymentId);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	private void givenAProposalAndAHousehold() {
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.of(proposal()));
		when(integrationMock.hasHouseholdThisDate(PERSON_ID, PAY_DATE)).thenReturn(true);
	}

	@Test
	void getPaymentOptionsAnswersTheProposalAndLogsItsRead() {
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.of(proposal()));
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());

		final var options = service.getPaymentOptions(MUNICIPALITY_ID, SERVICE_ID);

		assertThat(options.getPayees()).hasSize(2);
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "1", null, "1", PAYMENT_PROPOSAL)));
	}

	@Test
	void getPaymentOptionsWithoutAProposalIsBadGateway() {
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getPaymentOptions(MUNICIPALITY_ID, SERVICE_ID)), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getPaymentsAnswersThemAndLogsEachRead() {
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(registered("""
			[ { "paymentId": 4, "payDate": "2026-09-21" }, { "paymentId": 5, "payDate": "2026-09-22" } ]
			"""));

		final var payments = service.getRegisteredPayments(MUNICIPALITY_ID, SERVICE_ID).getPayments();

		assertThat(payments).extracting("id").containsExactly(5, 4);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "1", null),
			new AccessedObject(FAMILY_CARE, PAYMENT, "4", null, "1", null)));
	}

	@Test
	void registerPaymentSendsTheBodyAndLogsTheCreateWithItsId() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		when(integrationMock.createPayment(eq(SERVICE_ID), bodyCaptor.capture())).thenReturn(Optional.of(created(6)));

		final var paymentId = service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request());

		assertThat(paymentId).isEqualTo(CreateResponse.create().withId(6));
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(capturedCreateBody());
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, PAYMENT, "6", null, "1", null));
	}

	@Test
	void registerPaymentRefusesOneLifecareAlreadyHasStanding() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(registered("""
			[ { "paymentId": 4, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "1111-1111", "cancellationDate": "" } ]
			"""));

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), CONFLICT, SAME_PAYMENT.formatted(4));
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(integrationMock, never()).createPayment(anyLong(), any(LifecarePayment.class));
	}

	@Test
	void registerPaymentTakesACancelledOrDifferentPaymentForAnother() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(registered("""
			[
			  { "paymentId": 3, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "11111111", "cancellationDate": "2026-09-22" },
			  { "paymentId": 5, "amount": 2.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "11111111", "cancellationDate": "" }
			]
			"""));
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class))).thenReturn(Optional.of(created(6)));

		assertThat(service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())).isEqualTo(CreateResponse.create().withId(6));
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(integrationMock).createPayment(eq(SERVICE_ID), any(LifecarePayment.class));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, PAYMENT, "6", null, "1", null));
	}

	@Test
	void registerPaymentRefusesAPersonWithoutAHouseholdOnThePaymentDate() {
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.of(proposal()));
		when(integrationMock.hasHouseholdThisDate(PERSON_ID, PAY_DATE)).thenReturn(false);

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), UNPROCESSABLE_CONTENT, NO_HOUSEHOLD);
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void registerPaymentAnswersBadGatewayWhenLifecareNamesNoPersonOrNoPaymentDate() {
		final var noPerson = proposal(json -> json.withObjectProperty("payment").put("susPersonId", " "));
		final var noDate = proposal(json -> json.withObjectProperty("payment").putNull("payDate"));
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.of(noPerson), Optional.of(noDate));

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), BAD_GATEWAY, NO_PERSON_OR_PAY_DATE);
		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request().withPaymentDate(null))), BAD_GATEWAY, NO_PERSON_OR_PAY_DATE);
		verify(integrationMock, times(2)).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock, never()).hasHouseholdThisDate(anyString(), anyString());
	}

	@Test
	void registerPaymentSendsNothingItCannotVouchFor() {
		when(integrationMock.getPaymentForCreate(SERVICE_ID)).thenReturn(Optional.of(proposal()));

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request().withPaymentMethodCode(99))), UNPROCESSABLE_CONTENT,
			METHOD_NOT_IN_USE.formatted(99));
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
	}

	@ParameterizedTest
	@EnumSource(value = HttpStatus.class, names = {
		"BAD_REQUEST", "FORBIDDEN", "NOT_FOUND", "UNPROCESSABLE_CONTENT"
	})
	void registerPaymentPassesLifecaresRefusalOn(final HttpStatus status) {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		final var refusal = Problem.valueOf(status, "Lifecare says no");
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class))).thenThrow(refusal);

		assertThatThrownBy(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())).isSameAs(refusal);
		verifyCallsUpToTheCreate();
	}

	@Test
	void registerPaymentPassesAnOpenCircuitBreakerOnAsNothingWasSent() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		final var open = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("professionalweb"));
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class))).thenThrow(open);

		assertThatThrownBy(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())).isSameAs(open);
		verifyCallsUpToTheCreate();
	}

	@Test
	void registerPaymentSaysToCheckLifecareWhenLifecareDidNotAnswerAndNeverRetries() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class)))
			.thenThrow(Problem.valueOf(BAD_GATEWAY, "Lifecare did not answer"));

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), BAD_GATEWAY, CREATE_UNANSWERED);
		verifyCallsUpToTheCreate();
	}

	@Test
	void registerPaymentSaysToCheckLifecareOnAnyOtherFailure() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class))).thenThrow(new IllegalStateException("timeout"));

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), BAD_GATEWAY, CREATE_UNANSWERED);
		verifyCallsUpToTheCreate();
	}

	@Test
	void registerPaymentSaysToCheckLifecareWhenItsAnswerCarriesNoId() {
		givenAProposalAndAHousehold();
		when(integrationMock.getLatestPaymentList(SERVICE_ID)).thenReturn(List.of());
		when(integrationMock.createPayment(eq(SERVICE_ID), any(LifecarePayment.class))).thenReturn(Optional.of(created(null)), Optional.empty());

		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), BAD_GATEWAY, CREATED_WITHOUT_ID);
		assertProblem(catchThrowable(() -> service.registerPayment(MUNICIPALITY_ID, SERVICE_ID, request())), BAD_GATEWAY, CREATED_WITHOUT_ID);
		verify(integrationMock, times(2)).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock, times(2)).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verify(integrationMock, times(2)).getLatestPaymentList(SERVICE_ID);
		verify(integrationMock, times(2)).createPayment(eq(SERVICE_ID), any(LifecarePayment.class));
		verifyNoInteractions(accessLogServiceMock);
	}

	private void verifyCallsUpToTheCreate() {
		verify(integrationMock).getPaymentForCreate(SERVICE_ID);
		verify(integrationMock).hasHouseholdThisDate(PERSON_ID, PAY_DATE);
		verify(integrationMock).getLatestPaymentList(SERVICE_ID);
		verify(integrationMock).createPayment(eq(SERVICE_ID), any(LifecarePayment.class));
		verifyNoInteractions(accessLogServiceMock);
	}
}
