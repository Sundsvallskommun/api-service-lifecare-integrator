package apptest;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;

import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.OK;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_LSS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_SOL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

@WireMockAppTestSuite(files = "classpath:/DecisionsIT/", classes = Application.class)
@Sql("/db/scripts/truncate.sql")
class DecisionsIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String RESPONSE_FILE = "response.json";

	@Autowired
	private AccessLogRepository accessLogRepository;

	@Test
	void test01_getDecisions() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withJsonAssertOptions(List.of(IGNORING_ARRAY_ORDER))
			.withServicePath("/2281/decisions?partyId=" + PARTY_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();

		assertThat(accessLogRepository.findAll())
			.filteredOn(entity -> entity.getObjectType() == DECISION)
			.extracting(AccessLogEntity::getSource, AccessLogEntity::getObjectId, AccessLogEntity::getPartyId)
			.containsExactlyInAnyOrder(
				tuple(ELDERLY_CARE_SOL, "1001", PARTY_ID),
				tuple(ELDERLY_CARE_LSS, "2002", PARTY_ID),
				tuple(ELDERLY_CARE_LSS, "2003", PARTY_ID),
				tuple(FAMILY_CARE, "3003", PARTY_ID));
	}

	@Test
	void test02_getElderlyCareSolDecision() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/decisions/1001?partyId=" + PARTY_ID + "&source=ELDERLY_CARE&law=SOL")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test03_getFamilyCareDecision() {
		setupCall()
			.withHeader(JWT_ASSERTION_HEADER, JWT)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/decisions/3003?partyId=" + PARTY_ID + "&source=FAMILY_CARE")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}
}
