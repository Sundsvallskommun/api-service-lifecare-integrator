package apptest;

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
import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;

@WireMockAppTestSuite(files = "classpath:/FamilyCareReminderIT/", classes = Application.class)
class FamilyCareReminderIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";
	private static final String REQUEST_FILE = "request.json";
	private static final String RESPONSE_FILE = "response.json";

	@Autowired
	private AccessLogRepository accessLogRepository;

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test01_getReminders() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/2/reminders")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactlyInAnyOrder(tuple(READ, REMINDER, "39", "2"), tuple(READ, REMINDER, "40", "2"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test02_getReminderOptions() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/2/reminders/options")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(tuple(READ, SERVICE, "2", "2"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test03_createReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/2/reminders")
			.withHttpMethod(POST)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(CREATED)
			.withExpectedResponseHeader(LOCATION, List.of("^/2281/family-care/services/2/reminders$"))
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(tuple(CREATE, REMINDER, "41", "2"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test04_changeReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/2/reminders/40")
			.withHttpMethod(PUT)
			.withRequest(REQUEST_FILE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(tuple(UPDATE, REMINDER, "40", "2"));
	}

	@Test
	@Sql("/db/scripts/truncate.sql")
	void test05_removeReminder() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/family-care/services/2/reminders/40")
			.withHttpMethod(DELETE)
			.withExpectedResponseStatus(NO_CONTENT)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId)
			.containsExactly(tuple(AccessAction.DELETE, REMINDER, "40", "2"));
	}
}
