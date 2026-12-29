package se.sundsvall.lifecareintegrator.service.decision;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReason;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionReason;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import se.sundsvall.lifecareintegrator.service.Caller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.LOCKED;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.UNKNOWN_DECISION_MAKER;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.DECISION_MAKER;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.capturedCreateBody;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.capturedUpdateBody;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.createProposal;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.grant;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.refusal;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.savedDecision;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.updateProposal;
import static se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService.CREATED_WITHOUT_ID;
import static se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService.CREATE_UNANSWERED;
import static se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService.NO_DECISION;
import static se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService.NO_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService.UPDATE_UNANSWERED;

@ExtendWith(MockitoExtension.class)
class FamilyCareDecisionServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 2;
	private static final long CALCULATION_ID = 25;
	private static final long DECISION_ID = 98;
	private static final long SAVED_SERVICE_ID = 1;

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Mock
	private ProfessionalWebProperties propertiesMock;

	@Captor
	private ArgumentCaptor<LifecareDecision> bodyCaptor;

	@InjectMocks
	private FamilyCareDecisionService service;

	@BeforeEach
	void setCaller() {
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
		new Caller("it-client", DECISION_MAKER.toLowerCase(), "adAccount", null).setForCurrentRequest();
	}

	@AfterEach
	void verifyNoMoreCalls() {
		RequestContextHolder.resetRequestAttributes();
		verifyNoMoreInteractions(integrationMock, accessLogServiceMock);
	}

	private static LifecareCreatedDecision created(final Integer decisionId) {
		return new LifecareCreatedDecision(decisionId);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	@Test
	void getDecisionTypesAnswersTheActiveOnesAndLogsTheProposalRead() {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()));

		final var types = service.getDecisionTypes(MUNICIPALITY_ID, SERVICE_ID).getDecisionTypes();

		assertThat(types).extracting(DecisionType::getCode, DecisionType::getCategory).containsExactly(
			tuple(152, 10), tuple(153, 0));
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "2", null, "2", DECISION_PROPOSAL)));
	}

	@Test
	void getDecisionTypesWithoutAProposalIsBadGateway() {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getDecisionTypes(MUNICIPALITY_ID, SERVICE_ID)), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDecisionReasonsFlattensTheTreeAndLogsNothing() {
		final var reason = new LifecareDecisionReason("Bifall", "Försörjningsstöd", 1, null);
		when(integrationMock.getDecisionReasonList(12)).thenReturn(List.of(reason));

		assertThat(service.getDecisionReasons(12).getReasons()).containsExactly(DecisionReason.create().withCode(1).withName("Försörjningsstöd").withHeader("Bifall"));
		verify(integrationMock).getDecisionReasonList(12);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDecisionAnswersItAndLogsTheRead() {
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.of(savedDecision()));

		final var decision = service.getDecision(MUNICIPALITY_ID, DECISION_ID);

		assertThat(decision.getId()).isEqualTo(98);
		assertThat(decision.getCategory()).isEqualTo(10);
		verify(integrationMock).getSavedDecision(DECISION_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DECISION, "98", null, "1", null)));
	}

	@Test
	void getDecisionLogsTheReadWithoutAServiceWhenTheDecisionNamesNone() {
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.of(savedDecision(json -> json.remove("serviceId"))));

		service.getDecision(MUNICIPALITY_ID, DECISION_ID);

		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DECISION, "98", null, null, null)));
	}

	@Test
	void getDecisionWithoutAnAnswerIsBadGateway() {
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getDecision(MUNICIPALITY_ID, DECISION_ID)), BAD_GATEWAY, NO_DECISION);
		verify(integrationMock).getSavedDecision(DECISION_ID);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void createDecisionSendsTheBodyNamingTheCallerAndLogsTheCreateWithItsId() {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()));
		when(integrationMock.createDecision(eq(SERVICE_ID), bodyCaptor.capture())).thenReturn(Optional.of(created(99)));

		final var decisionId = service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant());

		assertThat(decisionId).isEqualTo(CreateResponse.create().withId(99));
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(capturedCreateBody());
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DECISION, "99", null, "2", null));
	}

	@Test
	void createDecisionReadsTheProposalWithTheNormCalculationWhenOneIsGiven() {
		when(integrationMock.getProposalForService(SERVICE_ID, "TotalSum", CALCULATION_ID)).thenReturn(Optional.of(createProposal()));
		when(integrationMock.createDecision(eq(SERVICE_ID), any(LifecareDecision.class))).thenReturn(Optional.of(created(99)));

		assertThat(service.createDecision(MUNICIPALITY_ID, SERVICE_ID, CALCULATION_ID, grant())).isEqualTo(CreateResponse.create().withId(99));
		verify(integrationMock).getProposalForService(SERVICE_ID, "TotalSum", CALCULATION_ID);
		verify(integrationMock).createDecision(eq(SERVICE_ID), any(LifecareDecision.class));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DECISION, "99", null, "2", null));
	}

	@Test
	void createDecisionNamesTheConfiguredTestDecisionMakerInsteadOfTheCaller() {
		when(propertiesMock.testDecisionMaker()).thenReturn("test");
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()));
		when(integrationMock.createDecision(eq(SERVICE_ID), bodyCaptor.capture())).thenReturn(Optional.of(created(99)));

		service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant());

		assertThat(bodyCaptor.getValue().decisionMaker()).isEqualTo("TEST");
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DECISION, "99", null, "2", null));
	}

	@Test
	void createDecisionNamesTheCallerWhenTheTestDecisionMakerIsBlank() {
		when(propertiesMock.testDecisionMaker()).thenReturn(" ");
		new Caller("it-client", "joe01doe", "adAccount", null).setForCurrentRequest();
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()));

		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), UNPROCESSABLE_CONTENT,
			UNKNOWN_DECISION_MAKER.formatted("joe01doe"));
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void createDecisionWithoutAProposalIsBadGateway() {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verifyNoInteractions(accessLogServiceMock);
	}

	@ParameterizedTest
	@EnumSource(value = HttpStatus.class, names = {
		"BAD_REQUEST", "FORBIDDEN", "NOT_FOUND", "UNPROCESSABLE_CONTENT"
	})
	void createDecisionPassesLifecaresRefusalOn(final HttpStatus status) {
		final var refusal = Problem.valueOf(status, "Lifecare says no");
		givenACreateThatThrows(refusal);

		assertThatThrownBy(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())).isSameAs(refusal);
		verifyCallsUpToTheCreate();
	}

	@Test
	void createDecisionPassesAnOpenCircuitBreakerOnAsNothingWasSent() {
		final var open = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("professionalweb"));
		givenACreateThatThrows(open);

		assertThatThrownBy(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())).isSameAs(open);
		verifyCallsUpToTheCreate();
	}

	@Test
	void createDecisionSaysToCheckLifecareWhenLifecareDidNotAnswerAndNeverRetries() {
		givenACreateThatThrows(Problem.valueOf(BAD_GATEWAY, "Lifecare did not answer"));

		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, CREATE_UNANSWERED);
		verifyCallsUpToTheCreate();
	}

	@Test
	void createDecisionSaysToCheckLifecareOnAnyOtherFailure() {
		givenACreateThatThrows(new IllegalStateException("timeout"));

		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, CREATE_UNANSWERED);
		verifyCallsUpToTheCreate();
	}

	@Test
	void createDecisionSaysToCheckLifecareWhenItsAnswerCarriesNoId() {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()), Optional.of(createProposal()), Optional.of(createProposal()));
		when(integrationMock.createDecision(eq(SERVICE_ID), any(LifecareDecision.class))).thenReturn(Optional.of(created(null)), Optional.of(created(0)), Optional.empty());

		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, CREATED_WITHOUT_ID);
		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, CREATED_WITHOUT_ID);
		assertProblem(catchThrowable(() -> service.createDecision(MUNICIPALITY_ID, SERVICE_ID, null, grant())), BAD_GATEWAY, CREATED_WITHOUT_ID);
		verify(integrationMock, times(3)).getProposalForService(SERVICE_ID, "", 0);
		verify(integrationMock, times(3)).createDecision(eq(SERVICE_ID), any(LifecareDecision.class));
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void updateDecisionSendsTheSavedDecisionFilledInAndLogsTheUpdate() {
		givenASavedDecision();

		service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal());

		verify(integrationMock).getSavedDecision(DECISION_ID);
		verify(integrationMock).getProposalForService(SAVED_SERVICE_ID, "", 0);
		verify(integrationMock).updateDecision(eq(DECISION_ID), bodyCaptor.capture());
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(capturedUpdateBody());
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, DECISION, "98", null, "1", null));
	}

	@Test
	void updateDecisionRefusesWhatCannotBeChangedBeforeSendingAnything() {
		final var locked = savedDecision(json -> json.put("lockedMessage", true));
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.of(locked));
		when(integrationMock.getProposalForService(SAVED_SERVICE_ID, "", 0)).thenReturn(Optional.of(updateProposal()));

		assertProblem(catchThrowable(() -> service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal())), UNPROCESSABLE_CONTENT, LOCKED);
		verify(integrationMock).getSavedDecision(DECISION_ID);
		verify(integrationMock).getProposalForService(SAVED_SERVICE_ID, "", 0);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void updateDecisionWithoutASavedDecisionIsBadGateway() {
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal())), BAD_GATEWAY, NO_DECISION);
		verify(integrationMock).getSavedDecision(DECISION_ID);
		verifyNoInteractions(accessLogServiceMock);
	}

	@ParameterizedTest
	@EnumSource(value = HttpStatus.class, names = {
		"BAD_REQUEST", "FORBIDDEN", "NOT_FOUND", "UNPROCESSABLE_CONTENT"
	})
	void updateDecisionPassesLifecaresRefusalOn(final HttpStatus status) {
		final var refusal = Problem.valueOf(status, "Lifecare says no");
		givenAnUpdateThatThrows(refusal);

		assertThatThrownBy(() -> service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal())).isSameAs(refusal);
		verifyCallsUpToTheUpdate();
	}

	@Test
	void updateDecisionPassesAnOpenCircuitBreakerOn() {
		final var open = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("professionalweb"));
		givenAnUpdateThatThrows(open);

		assertThatThrownBy(() -> service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal())).isSameAs(open);
		verifyCallsUpToTheUpdate();
	}

	@Test
	void updateDecisionAnswersBadGatewayOnAnyOtherFailure() {
		givenAnUpdateThatThrows(new IllegalStateException("timeout"));

		assertProblem(catchThrowable(() -> service.updateDecision(MUNICIPALITY_ID, DECISION_ID, refusal())), BAD_GATEWAY, UPDATE_UNANSWERED);
		verifyCallsUpToTheUpdate();
	}

	private void givenACreateThatThrows(final RuntimeException failure) {
		when(integrationMock.getProposalForService(SERVICE_ID, "", 0)).thenReturn(Optional.of(createProposal()));
		when(integrationMock.createDecision(eq(SERVICE_ID), any(LifecareDecision.class))).thenThrow(failure);
	}

	private void verifyCallsUpToTheCreate() {
		verify(integrationMock).getProposalForService(SERVICE_ID, "", 0);
		verify(integrationMock).createDecision(eq(SERVICE_ID), any(LifecareDecision.class));
		verifyNoInteractions(accessLogServiceMock);
	}

	private void givenASavedDecision() {
		when(integrationMock.getSavedDecision(DECISION_ID)).thenReturn(Optional.of(savedDecision()));
		when(integrationMock.getProposalForService(SAVED_SERVICE_ID, "", 0)).thenReturn(Optional.of(updateProposal()));
	}

	private void givenAnUpdateThatThrows(final RuntimeException failure) {
		givenASavedDecision();
		doThrow(failure).when(integrationMock).updateDecision(eq(DECISION_ID), any(LifecareDecision.class));
	}

	private void verifyCallsUpToTheUpdate() {
		verify(integrationMock).getSavedDecision(DECISION_ID);
		verify(integrationMock).getProposalForService(SAVED_SERVICE_ID, "", 0);
		verify(integrationMock).updateDecision(eq(DECISION_ID), any(LifecareDecision.class));
		verifyNoInteractions(accessLogServiceMock);
	}
}
