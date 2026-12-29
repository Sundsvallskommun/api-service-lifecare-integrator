package apptest;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.ACCEPT;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.APPLICATION_PDF_VALUE;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;

@WireMockAppTestSuite(files = "classpath:/ProfessionalWebIT/", classes = Application.class)
@Sql("/db/scripts/truncate.sql")
class ProfessionalWebIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String REQUEST_FILE = "request.json";
	private static final String RESPONSE_FILE = "response.json";

	@Autowired
	private AccessLogRepository accessLogRepository;

	@Test
	void test01_getCalculationProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/calculations/proposal")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test02_getLatestCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/calculations/latest")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(READ, CALCULATION, "6", "42");
	}

	@Test
	void test03_placePersons() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/place-persons")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test04_getCalculationAmount() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/amount")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test05_getCalculationSharedCost() throws ClassNotFoundException {
		final var sharedCost = setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/shared-cost")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse()
			.andReturnBody(BigDecimal.class);

		// The JSON comparison above is numeric. BigDecimal.equals also compares the scale, so the bare number has to
		// arrive as Lifecare wrote it
		assertThat(sharedCost).isEqualTo(new BigDecimal("2030.50"));
	}

	@Test
	void test06_getCalculationJobStimuli() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/job-stimuli")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test07_createCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/calculations")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test08_getCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/7")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test09_getCalculationForEdit() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/7/edit")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test10_updateCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/7")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test11_deleteCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/7")
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.withExpectedResponseBodyIsNull()
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test12_getDecisionProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/decisions/proposal?amountType=TotalSum&calculationId=7")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId, AccessLogEntity::getView)
			.containsExactly(READ, SERVICE, "42", "42", DECISION_PROPOSAL);
	}

	@Test
	void test13_getDecisionReasons() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/decision-codes/12/reasons")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test14_createDecision() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/decisions")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test15_getDecision() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/decisions/9")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test16_updateDecision() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/decisions/9")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test17_getDocuments() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/persons/" + PARTY_ID + "/documents")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test18_getJournalNoteProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/journal-notes/proposal")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test19_createJournalNote() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/journal-notes")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(CREATE, DOCUMENT, "21", "42");
	}

	@Test
	void test20_getJournalNoteForEdit() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/journal-notes/21/edit")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test21_updateJournalNote() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/journal-notes/21")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test22_getJournalNote() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/journal-notes/21")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test23_getDocumentProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/documents/proposal")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test24_createDocument() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/documents")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test25_getDocumentForEdit() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/documents/22/edit")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test26_updateDocument() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/documents/22")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test27_getDocument() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/documents/22")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test28_getJobStimulus() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/job-stimulus")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test29_getJobStimulusEndDate() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/job-stimulus/end-date?fromDate=2026-11-01")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test30_saveJobStimulus() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/job-stimulus")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(UPDATE, JOB_STIMULUS, "42", "42");
	}

	@Test
	void test31_getPaymentProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/payments/proposal")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test32_getLatestPayments() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/payments/latest")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test33_hasHousehold() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/household?date=2026-11-01")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test34_createPayee() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/payees")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test35_createPayment() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/payments")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test36_getDecisionPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/decisions/9/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("decision.pdf")
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test37_getCalculationPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/calculations/7/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("print.pdf")
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test38_getDocumentPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/documents/22/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("print.pdf")
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test39_listReminders() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/reminders")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(READ, REMINDER, "7", "42");
	}

	@Test
	void test40_getReminderProposal() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/services/42/reminders/proposal")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test41_getReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/reminders/7")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test42_createReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/reminders")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.singleElement()
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(CREATE, REMINDER, "7", "42");
	}

	@Test
	void test43_updateReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/reminders/7")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(NO_CONTENT)
			.withExpectedResponseBodyIsNull()
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test44_removeReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/professional-web/reminders/7")
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.withExpectedResponseBodyIsNull()
			.sendRequestAndVerifyResponse();
	}
}
