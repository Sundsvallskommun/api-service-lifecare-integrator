package apptest;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessAction;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.http.HttpHeaders.ACCEPT;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.MediaType.APPLICATION_PDF_VALUE;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;

@WireMockAppTestSuite(files = "classpath:/FamilyCareIT/", classes = Application.class)
class FamilyCareIT extends AbstractAppTest {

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
	@Sql("/db/scripts/truncate.sql")
	void test01_createNormCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/42/norm-calculations")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of("^/2281/family-care/norm-calculations/7$"))
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getPartyId)
			.containsExactlyInAnyOrder(tuple(CREATE, CALCULATION, "7", PARTY_ID), tuple(UPDATE, CALCULATION, "7", PARTY_ID), tuple(READ, PERSON, PARTY_ID, PARTY_ID));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test02_getPreviousCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/persons/" + PARTY_ID + "/calculations/previous?before=2026-05")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getPartyId)
			.containsExactlyInAnyOrder(tuple(READ, CALCULATION, "1301", PARTY_ID), tuple(READ, PERSON, "11111111-5798-11e9-ae24-57fa13b361e2", PARTY_ID));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test03_getNormCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/norm-calculations/7")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getPartyId)
			.containsExactlyInAnyOrder(tuple(READ, CALCULATION, "7", PARTY_ID), tuple(READ, PERSON, PARTY_ID, PARTY_ID));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test04_changeNormCalculationIncome() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/norm-calculations/7")
			.withHttpMethod(PATCH)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getPartyId)
			.containsExactlyInAnyOrder(tuple(UPDATE, CALCULATION, "7", PARTY_ID), tuple(READ, PERSON, PARTY_ID, PARTY_ID));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test05_getNormCalculationCatalogue() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/42/norm-calculations/catalogue")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getView)
			.containsExactly(tuple(READ, SERVICE, "42", CALCULATION_PROPOSAL));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test06_getLatestNormCalculations() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/42/norm-calculations")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(tuple(READ, CALCULATION, "30", "42"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test07_deleteNormCalculation() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/norm-calculations/7")
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.withExpectedResponseBodyIsNull()
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId)
			.containsExactly(tuple(AccessAction.DELETE, CALCULATION, "7"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test08_getNormCalculationPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/norm-calculations/7/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("print.pdf")
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId)
			.containsExactly(tuple(READ, CALCULATION, "7"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test09_getDecisionPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/decisions/9/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("decision.pdf")
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId)
			.containsExactly(tuple(READ, DECISION, "9"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test10_getDocumentPdf() throws IOException {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/documents/22/pdf")
			.withHttpMethod(GET)
			.withHeader(ACCEPT, APPLICATION_PDF_VALUE)
			.withExpectedResponseStatus(OK)
			.withExpectedResponseHeader(CONTENT_TYPE, List.of(APPLICATION_PDF_VALUE))
			.withExpectedBinaryResponse("print.pdf")
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId)
			.containsExactly(tuple(READ, DOCUMENT, "22"));
	}
}
