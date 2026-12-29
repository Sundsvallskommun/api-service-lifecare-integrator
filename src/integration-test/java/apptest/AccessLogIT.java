package apptest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.OK;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

@WireMockAppTestSuite(files = "classpath:/AccessLogIT/", classes = Application.class)
@Sql({
	"/db/scripts/truncate.sql",
	"/db/scripts/testdata-it.sql"
})
class AccessLogIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String RESPONSE_FILE = "response.json";

	@Autowired
	private AccessLogRepository accessLogRepository;

	@Test
	void test01_getPersonLogsTheRead() {
		final var rowsBefore = accessLogRepository.count();

		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/person?partyId=" + PARTY_ID)
			.withHeader("X-Reference", "ERRAND-99")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.count()).isEqualTo(rowsBefore + 1);
		assertThat(accessLogRepository.findAll())
			.filteredOn(entity -> "ERRAND-99".equals(entity.getReference()))
			.singleElement()
			.extracting(AccessLogEntity::getMunicipalityId, AccessLogEntity::getAction, AccessLogEntity::getSource, AccessLogEntity::getObjectType,
				AccessLogEntity::getObjectId, AccessLogEntity::getPartyId, AccessLogEntity::getClientId, AccessLogEntity::getSentBy, AccessLogEntity::getSentByType)
			.containsExactly("2281", READ, FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, "it-client", "joe01doe", "adAccount");
	}

	@Test
	void test02_getByObject() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/access-log/objects?source=FAMILY_CARE&type=DECISION&id=42")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test03_getByReference() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/access-log/references?reference=ERRAND-42")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test04_getByUser() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/access-log/users?user=joe01doe")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}
}
