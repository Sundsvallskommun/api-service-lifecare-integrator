package se.sundsvall.lifecareintegrator.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Month.JANUARY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.DELETE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYEE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DOCUMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.JOURNAL_NOTE_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.PAYMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.REMINDER_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.ProfessionalWebService.BODY_NOT_A_JSON_OBJECT;
import static se.sundsvall.lifecareintegrator.service.ProfessionalWebService.SERVICE_ID_INVALID;

@ExtendWith(MockitoExtension.class)
class ProfessionalWebServiceTest {

	private static final byte[] CALCULATION_JSON = "{\"calculationId\":7,\"personnummer\":\"191212121212\",\"rows\":[{\"amount\":12.50}]}".getBytes(UTF_8);
	private static final byte[] CALCULATION_BODY = "{ \"calculationId\": 7, \"serviceId\": 42,\n \"text\": \"Beräkning åäö\", \"unknown\": {\"a\": [1, 2.50]} }".getBytes(UTF_8);
	private static final byte[] DECISION_JSON = "{\"decisionId\":9,\"personnummer\":\"191212121212\",\"unknown\":[1]}".getBytes(UTF_8);
	private static final byte[] DECISION_BODY = "{ \"decisionId\": 9,\n \"text\": \"Beslut åäö\", \"unknown\": {\"a\": [1, 2.50]} }".getBytes(UTF_8);
	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final byte[] DOCUMENT_JSON = "{\"documentId\":1,\"content\":\"Anteckning åäö\",\"personnummer\":\"191212121212\"}".getBytes(UTF_8);
	private static final byte[] DOCUMENT_UPDATE_BODY = "{\"documentId\": 1, \"serviceId\": 42, \"content\": \"Anteckning åäö\", \"unknown\": {\"a\": [1]}}".getBytes(UTF_8);
	private static final byte[] DOCUMENT_CREATE_BODY = "{ \"serviceId\": 42,\n \"content\": \"Anteckning åäö\" }".getBytes(UTF_8);
	private static final byte[] JOB_STIMULUS_BODY = "{ \"serviceId\": 42, \"personId\": \"19121212-1212\",\n \"text\": \"åäö\", \"unknown\": {\"a\": [1, 2.50]} }".getBytes(UTF_8);
	private static final byte[] PAYMENT_JSON = "{\"payment\":{\"amount\":1250.50},\"personnummer\":\"191212121212\"}".getBytes(UTF_8);
	private static final byte[] PAYMENT_BODY = "{ \"amount\": 1250.50,\n \"text\": \"Utbetalning åäö\", \"unknown\": {\"a\": [1]} }".getBytes(UTF_8);
	private static final byte[] PDF = "%PDF-1.4\nbinaryå".getBytes(UTF_8);
	private static final byte[] REMINDER_JSON = "{\"id\":42,\"unknownField\":{\"nested\":[1,2]},\"personnummer\":\"191212121212\"}".getBytes(UTF_8);
	private static final byte[] REMINDER_CREATE_BODY = "{ \"serviceId\": 42,\n  \"text\": \"Påminnelse åäö\", \"personnummer\": \"19121212-1212\", \"unknown\": {\"a\": [1, 2.50]} }".getBytes(UTF_8);
	private static final byte[] REMINDER_UPDATE_BODY = "{\"reminderId\": 7, \"serviceId\": 42, \"text\": \"Påminnelse åäö\", \"personnummer\": \"191212121212\", \"unknown\": {\"a\": [1]}}".getBytes(UTF_8);

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@InjectMocks
	private ProfessionalWebService service;

	@AfterEach
	void verifyNoUnexpectedPartyLookups() {
		verifyNoMoreInteractions(partyIntegrationMock);
	}

	@Test
	void getCalculationProposal() {
		when(integrationMock.getCalculationProposal(42)).thenReturn(CALCULATION_JSON);

		assertThat(service.getCalculationProposal(MUNICIPALITY_ID, 42)).isEqualTo(CALCULATION_JSON);

		verify(integrationMock).getCalculationProposal(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", CALCULATION_PROPOSAL)));
	}

	@Test
	void getLatestCalculation() {
		final var answer = "[{\"calculationId\":6,\"serviceId\":42,\"totalSum\":1200.0},{\"calculationId\":40,\"serviceId\":0}]".getBytes(UTF_8);
		when(integrationMock.getLatestCalculation(42)).thenReturn(answer);

		assertThat(service.getLatestCalculation(MUNICIPALITY_ID, 42)).isEqualTo(answer);

		verify(integrationMock).getLatestCalculation(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(FAMILY_CARE, CALCULATION, "6", null, "42", null),
			new AccessedObject(FAMILY_CARE, CALCULATION, "40", null, null, null)));
	}

	@Test
	void getCalculation() {
		final var answer = "{\"calculationId\":7,\"serviceId\":42}".getBytes(UTF_8);
		when(integrationMock.getCalculation(7)).thenReturn(answer);

		assertThat(service.getCalculation(MUNICIPALITY_ID, 7)).isEqualTo(answer);

		verify(integrationMock).getCalculation(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null)));
	}

	@Test
	void getCalculationForEdit() {
		final var answer = "{\"calculation\":{\"calculationId\":7,\"serviceId\":42}}".getBytes(UTF_8);
		when(integrationMock.getCalculationForEdit(7)).thenReturn(answer);

		assertThat(service.getCalculationForEdit(MUNICIPALITY_ID, 7)).isEqualTo(answer);

		verify(integrationMock).getCalculationForEdit(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null)));
	}

	@Test
	void placePersonsSendsTheBodyUnchanged() {
		when(integrationMock.placePersons(CALCULATION_BODY)).thenReturn(CALCULATION_JSON);

		assertThat(service.placePersons(CALCULATION_BODY)).isEqualTo(CALCULATION_JSON);

		verify(integrationMock).placePersons(CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getCalculationAmountSendsTheBodyUnchanged() {
		when(integrationMock.getCalculationAmount(CALCULATION_BODY)).thenReturn("{\"amount\":1250.50}".getBytes(UTF_8));

		assertThat(new String(service.getCalculationAmount(CALCULATION_BODY), UTF_8)).isEqualTo("{\"amount\":1250.50}");

		verify(integrationMock).getCalculationAmount(CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getCalculationSharedCostSendsTheBodyUnchanged() {
		when(integrationMock.getCalculationSharedCost(CALCULATION_BODY)).thenReturn("1250.50".getBytes(UTF_8));

		assertThat(new String(service.getCalculationSharedCost(CALCULATION_BODY), UTF_8)).isEqualTo("1250.50");

		verify(integrationMock).getCalculationSharedCost(CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getCalculationJobStimuliSendsTheBodyUnchanged() {
		when(integrationMock.getCalculationJobStimuli(CALCULATION_BODY)).thenReturn(CALCULATION_JSON);

		assertThat(service.getCalculationJobStimuli(CALCULATION_BODY)).isEqualTo(CALCULATION_JSON);

		verify(integrationMock).getCalculationJobStimuli(CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void createCalculationSendsTheBodyUnchanged() {
		when(integrationMock.createCalculation(42, CALCULATION_BODY)).thenReturn(CALCULATION_JSON);

		assertThat(service.createCalculation(MUNICIPALITY_ID, 42, CALCULATION_BODY)).hasValue(CALCULATION_JSON);

		verify(integrationMock).createCalculation(42, CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null));
	}

	@Test
	void createCalculationWithAnEmptyAnswerReturnsNothing() {
		when(integrationMock.createCalculation(42, CALCULATION_BODY)).thenReturn(new byte[0]);

		assertThat(service.createCalculation(MUNICIPALITY_ID, 42, CALCULATION_BODY)).isEmpty();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, CALCULATION, null, null, "42", null));
	}

	@Test
	void updateCalculationSendsTheBodyUnchanged() {
		when(integrationMock.updateCalculation(7, CALCULATION_BODY)).thenReturn(CALCULATION_JSON);

		assertThat(service.updateCalculation(MUNICIPALITY_ID, 7, CALCULATION_BODY)).hasValue(CALCULATION_JSON);

		verify(integrationMock).updateCalculation(7, CALCULATION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null));
	}

	@Test
	void updateCalculationWithANullAnswerReturnsNothing() {
		when(integrationMock.updateCalculation(7, CALCULATION_BODY)).thenReturn(null);

		assertThat(service.updateCalculation(MUNICIPALITY_ID, 7, CALCULATION_BODY)).isEmpty();

		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null));
	}

	@Test
	void deleteCalculation() {
		service.deleteCalculation(MUNICIPALITY_ID, 7);

		verify(integrationMock).deleteCalculation(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, DELETE, new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, null, null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"a\": 1}]", "\"text\"", "42", "null", "{not json", ""
	})
	void calculationBodyThatIsNotAJsonObjectAsksNothingOfLifecare(final String body) {
		final var bytes = body.getBytes(UTF_8);
		assertBadBody(() -> service.placePersons(bytes));
		assertBadBody(() -> service.getCalculationAmount(bytes));
		assertBadBody(() -> service.getCalculationSharedCost(bytes));
		assertBadBody(() -> service.getCalculationJobStimuli(bytes));
		assertBadBody(() -> service.createCalculation(MUNICIPALITY_ID, 42, bytes));
		assertBadBody(() -> service.updateCalculation(MUNICIPALITY_ID, 7, bytes));

		verifyNoInteractions(integrationMock);
	}

	@Test
	void getDecisionProposal() {
		when(integrationMock.getDecisionProposal(42, "TotalSum", 7)).thenReturn(DECISION_JSON);

		assertThat(service.getDecisionProposal(MUNICIPALITY_ID, 42, "TotalSum", 7)).isEqualTo(DECISION_JSON);

		verify(integrationMock).getDecisionProposal(42, "TotalSum", 7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", DECISION_PROPOSAL)));
	}

	@Test
	void getDecisionProposalPassesAnEmptyAmountTypeAndCalculationIdZeroAsTheyAre() {
		when(integrationMock.getDecisionProposal(42, "", 0)).thenReturn(DECISION_JSON);

		assertThat(service.getDecisionProposal(MUNICIPALITY_ID, 42, "", 0)).isEqualTo(DECISION_JSON);

		verify(integrationMock).getDecisionProposal(42, "", 0);
		verifyNoMoreInteractions(integrationMock);
	}

	@Test
	void getDecisionReasonsAsksWithTheDecisionCode() {
		when(integrationMock.getDecisionReasons(5)).thenReturn("[]".getBytes(UTF_8));

		assertThat(new String(service.getDecisionReasons(5), UTF_8)).isEqualTo("[]");

		verify(integrationMock).getDecisionReasons(5);
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDecision() {
		final var answer = "{\"decisionId\":9,\"serviceId\":42}".getBytes(UTF_8);
		when(integrationMock.getDecision(9)).thenReturn(answer);

		assertThat(service.getDecision(MUNICIPALITY_ID, 9)).isEqualTo(answer);

		verify(integrationMock).getDecision(9);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DECISION, "9", null, "42", null)));
	}

	@Test
	void createDecisionSendsTheBodyUnchanged() {
		when(integrationMock.createDecision(42, DECISION_BODY)).thenReturn(DECISION_JSON);

		assertThat(service.createDecision(MUNICIPALITY_ID, 42, DECISION_BODY)).hasValue(DECISION_JSON);

		verify(integrationMock).createDecision(42, DECISION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DECISION, "9", null, "42", null));
	}

	@Test
	void createDecisionWithAnEmptyAnswerReturnsNothing() {
		when(integrationMock.createDecision(42, DECISION_BODY)).thenReturn(new byte[0]);

		assertThat(service.createDecision(MUNICIPALITY_ID, 42, DECISION_BODY)).isEmpty();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DECISION, null, null, "42", null));
	}

	@Test
	void updateDecisionSendsTheBodyUnchanged() {
		when(integrationMock.updateDecision(9, DECISION_BODY)).thenReturn(DECISION_JSON);

		assertThat(service.updateDecision(MUNICIPALITY_ID, 9, DECISION_BODY)).hasValue(DECISION_JSON);

		verify(integrationMock).updateDecision(9, DECISION_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, DECISION, "9", null, null, null));
	}

	@Test
	void updateDecisionWithANullAnswerReturnsNothing() {
		when(integrationMock.updateDecision(9, DECISION_BODY)).thenReturn(null);

		assertThat(service.updateDecision(MUNICIPALITY_ID, 9, DECISION_BODY)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"decisionId\": 9}]", "\"text\"", "42", "null", "{not json", ""
	})
	void decisionWriteWithABodyThatIsNotAJsonObjectAsksNothingOfLifecare(final String body) {
		assertThatThrownBy(() -> service.createDecision(MUNICIPALITY_ID, 42, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);
		assertThatThrownBy(() -> service.updateDecision(MUNICIPALITY_ID, 9, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void getDocumentsAsksWithThePersonsPersonnummer() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn("191212121212");
		when(integrationMock.getDocuments("191212121212")).thenReturn("[]".getBytes(UTF_8));

		assertThat(new String(service.getDocuments(MUNICIPALITY_ID, PARTY_ID), UTF_8)).isEqualTo("[]");

		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(integrationMock).getDocuments("191212121212");
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDocumentsForAPartyIdPartyDoesNotKnowAsksNothingOfLifecare() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenThrow(Problem.valueOf(NOT_FOUND, "No person number found for partyId '" + PARTY_ID + "'"));

		assertThatThrownBy(() -> service.getDocuments(MUNICIPALITY_ID, PARTY_ID))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(NOT_FOUND, "No person number found for partyId '" + PARTY_ID + "'");

		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verifyNoInteractions(integrationMock);
	}

	@Test
	void getJournalNote() {
		when(integrationMock.getJournalNote(1)).thenReturn(DOCUMENT_JSON);

		assertThat(service.getJournalNote(MUNICIPALITY_ID, 1)).isEqualTo(DOCUMENT_JSON);

		verify(integrationMock).getJournalNote(1);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}

	@Test
	void getJournalNoteForEdit() {
		when(integrationMock.getJournalNoteForEdit(1)).thenReturn(DOCUMENT_JSON);

		assertThat(service.getJournalNoteForEdit(MUNICIPALITY_ID, 1)).isEqualTo(DOCUMENT_JSON);

		verify(integrationMock).getJournalNoteForEdit(1);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}

	@Test
	void getDocument() {
		when(integrationMock.getDocument(1)).thenReturn(DOCUMENT_JSON);

		assertThat(service.getDocument(MUNICIPALITY_ID, 1)).isEqualTo(DOCUMENT_JSON);

		verify(integrationMock).getDocument(1);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}

	@Test
	void getDocumentForEdit() {
		when(integrationMock.getDocumentForEdit(1)).thenReturn(DOCUMENT_JSON);

		assertThat(service.getDocumentForEdit(MUNICIPALITY_ID, 1)).isEqualTo(DOCUMENT_JSON);

		verify(integrationMock).getDocumentForEdit(1);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}

	@Test
	void proposalsAskForTheService() {
		when(integrationMock.getJournalNoteProposal(42)).thenReturn("{\"note\":1}".getBytes(UTF_8));
		when(integrationMock.getDocumentProposal(42)).thenReturn("{\"document\":1}".getBytes(UTF_8));

		assertThat(new String(service.getJournalNoteProposal(MUNICIPALITY_ID, 42), UTF_8)).isEqualTo("{\"note\":1}");
		assertThat(new String(service.getDocumentProposal(MUNICIPALITY_ID, 42), UTF_8)).isEqualTo("{\"document\":1}");

		verify(integrationMock).getJournalNoteProposal(42);
		verify(integrationMock).getDocumentProposal(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", JOURNAL_NOTE_PROPOSAL)));
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", DOCUMENT_PROPOSAL)));
	}

	@Test
	void createJournalNoteSendsTheBodyUnchanged() {
		when(integrationMock.createJournalNote(DOCUMENT_CREATE_BODY)).thenReturn("{\"id\":21}".getBytes(UTF_8));

		assertThat(service.createJournalNote(MUNICIPALITY_ID, DOCUMENT_CREATE_BODY)).hasValueSatisfying(answer -> assertThat(new String(answer, UTF_8)).isEqualTo("{\"id\":21}"));

		verify(integrationMock).createJournalNote(DOCUMENT_CREATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DOCUMENT, "21", null, "42", null));
	}

	@Test
	void createDocumentSendsTheBodyUnchanged() {
		when(integrationMock.createDocument(DOCUMENT_CREATE_BODY)).thenReturn(new byte[0]);

		assertThat(service.createDocument(MUNICIPALITY_ID, DOCUMENT_CREATE_BODY)).isEmpty();

		verify(integrationMock).createDocument(DOCUMENT_CREATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, DOCUMENT, null, null, "42", null));
	}

	@Test
	void updateJournalNoteSendsTheBodyUnchanged() {
		when(integrationMock.updateJournalNote(DOCUMENT_UPDATE_BODY)).thenReturn(DOCUMENT_JSON);

		assertThat(service.updateJournalNote(MUNICIPALITY_ID, 1, DOCUMENT_UPDATE_BODY)).hasValue(DOCUMENT_JSON);

		verify(integrationMock).updateJournalNote(DOCUMENT_UPDATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, "42", null));
	}

	@Test
	void updateDocumentSendsTheBodyUnchanged() {
		when(integrationMock.updateDocument(DOCUMENT_UPDATE_BODY)).thenReturn(null);

		assertThat(service.updateDocument(MUNICIPALITY_ID, 1, DOCUMENT_UPDATE_BODY)).isEmpty();

		verify(integrationMock).updateDocument(DOCUMENT_UPDATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, "42", null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"documentId\": 2}", "{\"content\": \"x\"}", "{\"documentId\": \"1\"}", "{\"documentId\": null}", "{\"documentId\": 1.5}", "{\"documentId\": 1.0}",
		"{\"documentId\": 99999999999999999999}", "{\"documentId\": true}", "{\"nested\": {\"documentId\": 1}}",
		"{\"documentId\": 1, \"DocumentId\": 2}"
	})
	void updateWhoseBodyDoesNotNameTheSameDocumentAsksNothingOfLifecare(final String body) {
		assertThatThrownBy(() -> service.updateJournalNote(MUNICIPALITY_ID, 1, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, "The body's documentId must be 1");
		assertThatThrownBy(() -> service.updateDocument(MUNICIPALITY_ID, 1, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, "The body's documentId must be 1");

		verifyNoInteractions(integrationMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"documentId\": 1}]", "\"text\"", "42", "null", "{not json", ""
	})
	void documentWriteWithABodyThatIsNotAJsonObjectAsksNothingOfLifecare(final String body) {
		final var bytes = body.getBytes(UTF_8);
		assertThatThrownBy(() -> service.createJournalNote(MUNICIPALITY_ID, bytes)).asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail).containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);
		assertThatThrownBy(() -> service.createDocument(MUNICIPALITY_ID, bytes)).asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail).containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);
		assertThatThrownBy(() -> service.updateJournalNote(MUNICIPALITY_ID, 1, bytes)).asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail).containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);
		assertThatThrownBy(() -> service.updateDocument(MUNICIPALITY_ID, 1, bytes)).asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail).containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void getJobStimulus() {
		when(integrationMock.getJobStimulus(42)).thenReturn("{\"periods\":[]}".getBytes(UTF_8));

		assertThat(new String(service.getJobStimulus(MUNICIPALITY_ID, 42), UTF_8)).isEqualTo("{\"periods\":[]}");

		verify(integrationMock).getJobStimulus(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, JOB_STIMULUS, "42", null, "42", null)));
	}

	@Test
	void getJobStimulusEndDate() {
		when(integrationMock.getJobStimulusEndDate(LocalDate.of(2026, JANUARY, 5))).thenReturn("\"2028-01-04\"".getBytes(UTF_8));

		assertThat(new String(service.getJobStimulusEndDate(LocalDate.of(2026, JANUARY, 5)), UTF_8)).isEqualTo("\"2028-01-04\"");

		verify(integrationMock).getJobStimulusEndDate(LocalDate.of(2026, JANUARY, 5));
		verifyNoMoreInteractions(integrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void saveJobStimulusSendsTheBodyUnchangedAndReturnsLifecaresAnswer() {
		when(integrationMock.saveJobStimulus(JOB_STIMULUS_BODY)).thenReturn("{\"saved\":true}".getBytes(UTF_8));

		assertThat(service.saveJobStimulus(MUNICIPALITY_ID, JOB_STIMULUS_BODY)).hasValueSatisfying(answer -> assertThat(new String(answer, UTF_8)).isEqualTo("{\"saved\":true}"));

		verify(integrationMock).saveJobStimulus(JOB_STIMULUS_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, JOB_STIMULUS, "42", null, "42", null));
	}

	@Test
	void saveJobStimulusWithAnEmptyAnswerReturnsNothing() {
		when(integrationMock.saveJobStimulus(JOB_STIMULUS_BODY)).thenReturn(new byte[0]);

		assertThat(service.saveJobStimulus(MUNICIPALITY_ID, JOB_STIMULUS_BODY)).isEmpty();
	}

	@Test
	void saveJobStimulusWithANullAnswerReturnsNothing() {
		when(integrationMock.saveJobStimulus(JOB_STIMULUS_BODY)).thenReturn(null);

		assertThat(service.saveJobStimulus(MUNICIPALITY_ID, JOB_STIMULUS_BODY)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"a\": 1}]", "\"text\"", "42", "null", "{not json", ""
	})
	void saveJobStimulusWithABodyThatIsNotAJsonObject(final String body) {
		assertThatThrownBy(() -> service.saveJobStimulus(MUNICIPALITY_ID, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void getPaymentProposal() {
		when(integrationMock.getPaymentProposal(42)).thenReturn(PAYMENT_JSON);

		assertThat(service.getPaymentProposal(MUNICIPALITY_ID, 42)).isEqualTo(PAYMENT_JSON);

		verify(integrationMock).getPaymentProposal(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", PAYMENT_PROPOSAL)));
	}

	@Test
	void getLatestPayments() {
		final var answer = "[{\"paymentId\":5,\"amount\":1200.0}]".getBytes(UTF_8);
		when(integrationMock.getLatestPayments(42)).thenReturn(answer);

		assertThat(service.getLatestPayments(MUNICIPALITY_ID, 42)).isEqualTo(answer);

		verify(integrationMock).getLatestPayments(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "42", null)));
	}

	@Test
	void hasHousehold() {
		when(integrationMock.hasHousehold(42, LocalDate.of(2026, JANUARY, 5))).thenReturn("false".getBytes(UTF_8));

		assertThat(new String(service.hasHousehold(MUNICIPALITY_ID, 42, LocalDate.of(2026, JANUARY, 5)), UTF_8)).isEqualTo("false");

		verify(integrationMock).hasHousehold(42, LocalDate.of(2026, JANUARY, 5));
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", HOUSEHOLD)));
	}

	@Test
	void createPaymentSendsTheBodyUnchanged() {
		when(integrationMock.createPayment(42, PAYMENT_BODY)).thenReturn("{\"paymentId\":5}".getBytes(UTF_8));

		assertThat(service.createPayment(MUNICIPALITY_ID, 42, PAYMENT_BODY)).hasValueSatisfying(answer -> assertThat(new String(answer, UTF_8)).isEqualTo("{\"paymentId\":5}"));

		verify(integrationMock).createPayment(42, PAYMENT_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "42", null));
	}

	@Test
	void createPaymentWithAnEmptyAnswerReturnsNothing() {
		when(integrationMock.createPayment(42, PAYMENT_BODY)).thenReturn(new byte[0]);

		assertThat(service.createPayment(MUNICIPALITY_ID, 42, PAYMENT_BODY)).isEmpty();
	}

	@Test
	void createPayeeSendsTheBodyUnchanged() {
		when(integrationMock.createPayee(PAYMENT_BODY)).thenReturn("{\"payeeId\":3}".getBytes(UTF_8));

		assertThat(service.createPayee(MUNICIPALITY_ID, PAYMENT_BODY)).hasValueSatisfying(answer -> assertThat(new String(answer, UTF_8)).isEqualTo("{\"payeeId\":3}"));

		verify(integrationMock).createPayee(PAYMENT_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, PAYEE, "3", null, null, null));
	}

	@Test
	void createPayeeWithANullAnswerReturnsNothing() {
		when(integrationMock.createPayee(PAYMENT_BODY)).thenReturn(null);

		assertThat(service.createPayee(MUNICIPALITY_ID, PAYMENT_BODY)).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"amount\": 1}]", "\"text\"", "42", "null", "{not json", ""
	})
	void createPaymentWithABodyThatIsNotAJsonObject(final String body) {
		assertThatThrownBy(() -> service.createPayment(MUNICIPALITY_ID, 42, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"amount\": 1}]", "\"text\"", "42", "null", "{not json", ""
	})
	void createPayeeWithABodyThatIsNotAJsonObject(final String body) {
		assertThatThrownBy(() -> service.createPayee(MUNICIPALITY_ID, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void getCalculationPdf() {
		when(integrationMock.getCalculationPdf(7)).thenReturn(PDF);

		assertThat(service.getCalculationPdf(MUNICIPALITY_ID, 7)).isEqualTo(PDF);

		verify(integrationMock).getCalculationPdf(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, null, null)));
	}

	@Test
	void getDecisionPdf() {
		when(integrationMock.getDecisionPdf(9)).thenReturn(PDF);

		assertThat(service.getDecisionPdf(MUNICIPALITY_ID, 9)).isEqualTo(PDF);

		verify(integrationMock).getDecisionPdf(9);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DECISION, "9", null, null, null)));
	}

	@Test
	void getDocumentPdf() {
		when(integrationMock.getDocumentPdf(1)).thenReturn(PDF);

		assertThat(service.getDocumentPdf(MUNICIPALITY_ID, 1)).isEqualTo(PDF);

		verify(integrationMock).getDocumentPdf(1);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}

	@Test
	void listReminders() {
		when(integrationMock.listReminders(42)).thenReturn(REMINDER_JSON);

		assertThat(service.listReminders(MUNICIPALITY_ID, 42)).isEqualTo(REMINDER_JSON);

		verify(integrationMock).listReminders(42);
		verifyNoMoreInteractions(integrationMock);
	}

	@Test
	void getReminderProposal() {
		when(integrationMock.getReminderProposal(42)).thenReturn(REMINDER_JSON);

		assertThat(service.getReminderProposal(MUNICIPALITY_ID, 42)).isEqualTo(REMINDER_JSON);

		verify(integrationMock).getReminderProposal(42);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", REMINDER_PROPOSAL)));
	}

	@Test
	void getReminder() {
		when(integrationMock.getReminder(7)).thenReturn(REMINDER_JSON);

		assertThat(service.getReminder(MUNICIPALITY_ID, 7)).isEqualTo(REMINDER_JSON);

		verify(integrationMock).getReminder(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, REMINDER, "7", null, null, null)));
	}

	@Test
	void createReminderSendsTheBodyUnchangedAndReturnsLifecaresAnswer() {
		when(integrationMock.createReminder(REMINDER_CREATE_BODY)).thenReturn("{\"reminderId\":9}".getBytes(UTF_8));

		assertThat(service.createReminder(MUNICIPALITY_ID, REMINDER_CREATE_BODY)).hasValueSatisfying(answer -> assertThat(new String(answer, UTF_8)).isEqualTo("{\"reminderId\":9}"));

		verify(integrationMock).createReminder(REMINDER_CREATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, REMINDER, "9", null, "42", null));
	}

	@Test
	void createReminderWithAnEmptyLifecareAnswerReturnsNothing() {
		when(integrationMock.createReminder("{}".getBytes(UTF_8))).thenReturn(new byte[0]);

		assertThat(service.createReminder(MUNICIPALITY_ID, "{}".getBytes(UTF_8))).isEmpty();

		verify(integrationMock).createReminder("{}".getBytes(UTF_8));
		verifyNoMoreInteractions(integrationMock);
	}

	@Test
	void createReminderWithANullLifecareAnswerReturnsNothing() {
		when(integrationMock.createReminder("{}".getBytes(UTF_8))).thenReturn(null);

		assertThat(service.createReminder(MUNICIPALITY_ID, "{}".getBytes(UTF_8))).isEmpty();

		verify(integrationMock).createReminder("{}".getBytes(UTF_8));
		verifyNoMoreInteractions(integrationMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"reminderId\": 7}]", "\"text\"", "42", "null", "{not json"
	})
	void createReminderWithABodyThatIsNotAJsonObject(final String body) {
		assertThatThrownBy(() -> service.createReminder(MUNICIPALITY_ID, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void updateReminderSendsTheBodyUnchanged() {
		service.updateReminder(MUNICIPALITY_ID, 7, REMINDER_UPDATE_BODY);

		verify(integrationMock).updateReminder(REMINDER_UPDATE_BODY);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"reminderId\": 8}", "{\"text\": \"x\"}", "{\"reminderId\": \"7\"}", "{\"reminderId\": null}", "{\"reminderId\": 7.5}", "{\"reminderId\": 7.0}",
		"{\"reminderId\": 99999999999999999999}", "{\"reminderId\": true}", "{\"nested\": {\"reminderId\": 7}}",
		"{\"reminderId\": 7, \"ReminderId\": 8}", "{\"REMINDERID\": 8, \"reminderId\": 7}"
	})
	void updateReminderWhoseBodyDoesNotNameTheSameReminder(final String body) {
		assertThatThrownBy(() -> service.updateReminder(MUNICIPALITY_ID, 7, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, "The body's reminderId must be 7");

		verifyNoInteractions(integrationMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"[{\"reminderId\": 7}]", "\"text\"", "42", "null", "{not json"
	})
	void updateReminderWithABodyThatIsNotAJsonObject(final String body) {
		assertThatThrownBy(() -> service.updateReminder(MUNICIPALITY_ID, 7, body.getBytes(UTF_8)))
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);

		verifyNoInteractions(integrationMock);
	}

	@Test
	void removeReminder() {
		service.removeReminder(MUNICIPALITY_ID, 7);

		verify(integrationMock).removeReminder(7);
		verifyNoMoreInteractions(integrationMock);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, DELETE, new AccessedObject(FAMILY_CARE, REMINDER, "7", null, null, null));
	}

	@Test
	void listRemindersLogsEveryReminder() {
		when(integrationMock.listReminders(42)).thenReturn("{\"reminders\":[{\"reminderId\":7},{\"reminderId\":8}]}".getBytes(UTF_8));

		service.listReminders(MUNICIPALITY_ID, 42);

		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null),
			new AccessedObject(FAMILY_CARE, REMINDER, "8", null, "42", null)));
	}

	@Test
	void getReminderLogsTheServiceItBelongsTo() {
		when(integrationMock.getReminder(7)).thenReturn("{\"reminder\":{\"reminderId\":7,\"serviceId\":42}}".getBytes(UTF_8));

		service.getReminder(MUNICIPALITY_ID, 7);

		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null)));
	}

	@Test
	void aReadLifecareRefusesLogsNothing() {
		when(integrationMock.getDecision(9)).thenThrow(Problem.valueOf(BAD_GATEWAY, "lifecare-professionalweb error"));

		assertThatThrownBy(() -> service.getDecision(MUNICIPALITY_ID, 9)).isInstanceOf(ThrowableProblem.class);

		verifyNoInteractions(accessLogServiceMock);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = "")
	void aReadLifecareAnswersEmptyLogsNothing(final String answer) {
		final var bytes = Optional.ofNullable(answer).map(value -> value.getBytes(UTF_8)).orElse(null);
		when(integrationMock.getDecision(9)).thenReturn(bytes);
		when(integrationMock.getReminderProposal(42)).thenReturn(bytes);

		service.getDecision(MUNICIPALITY_ID, 9);
		service.getReminderProposal(MUNICIPALITY_ID, 42);

		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void aWriteLifecareRefusesLogsNothing() {
		when(integrationMock.createReminder(REMINDER_CREATE_BODY)).thenThrow(Problem.valueOf(BAD_GATEWAY, "lifecare-professionalweb error"));

		assertThatThrownBy(() -> service.createReminder(MUNICIPALITY_ID, REMINDER_CREATE_BODY)).isInstanceOf(ThrowableProblem.class);

		verifyNoInteractions(accessLogServiceMock);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"ServiceId\": 42}", "{\"serviceId\": 42, \"SERVICEID\": 7}", "{\"serviceId\": \"42\"}", "{\"serviceId\": 42.5}", "{\"serviceId\": {}}"
	})
	void aWriteWhoseServiceIdIsNotOneWholeNumberAsksNothingOfLifecare(final String body) {
		final var bytes = body.getBytes(UTF_8);
		final var reminderUpdate = body.replaceFirst("\\{", "{\"reminderId\": 7, ").getBytes(UTF_8);
		final var documentUpdate = body.replaceFirst("\\{", "{\"documentId\": 1, ").getBytes(UTF_8);

		assertBadServiceId(() -> service.saveJobStimulus(MUNICIPALITY_ID, bytes));
		assertBadServiceId(() -> service.createReminder(MUNICIPALITY_ID, bytes));
		assertBadServiceId(() -> service.updateReminder(MUNICIPALITY_ID, 7, reminderUpdate));
		assertBadServiceId(() -> service.createJournalNote(MUNICIPALITY_ID, bytes));
		assertBadServiceId(() -> service.createDocument(MUNICIPALITY_ID, bytes));
		assertBadServiceId(() -> service.updateJournalNote(MUNICIPALITY_ID, 1, documentUpdate));
		assertBadServiceId(() -> service.updateDocument(MUNICIPALITY_ID, 1, documentUpdate));
		assertBadServiceId(() -> service.updateCalculation(MUNICIPALITY_ID, 7, bytes));

		verifyNoInteractions(integrationMock, accessLogServiceMock);
	}

	@Test
	void saveJobStimulusWithoutServiceIdIsSentAndLoggedWithoutAnId() {
		final var body = "{\"serviceId\": null, \"periods\": []}".getBytes(UTF_8);
		when(integrationMock.saveJobStimulus(body)).thenReturn(new byte[0]);

		service.saveJobStimulus(MUNICIPALITY_ID, body);

		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, JOB_STIMULUS, null, null, null, null));
	}

	private static void assertBadServiceId(final org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
		assertThatThrownBy(call)
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, SERVICE_ID_INVALID);
	}

	private static void assertBadBody(final org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
		assertThatThrownBy(call)
			.asInstanceOf(type(ThrowableProblem.class))
			.extracting(ThrowableProblem::getStatus, ThrowableProblem::getDetail)
			.containsExactly(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT);
	}
}
