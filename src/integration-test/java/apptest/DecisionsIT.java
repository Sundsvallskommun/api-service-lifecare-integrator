package apptest;

import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;

import static net.javacrumbs.jsonunit.core.Option.IGNORING_ARRAY_ORDER;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.OK;

@WireMockAppTestSuite(files = "classpath:/DecisionsIT/", classes = Application.class)
class DecisionsIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String BEARER = "Bearer eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String RESPONSE_FILE = "response.json";

	@Test
	void test01_getDecisions() {
		setupCall()
			.withHeader(AUTHORIZATION, BEARER)
			.withHeader(X_SENT_BY, SENT_BY)
			.withJsonAssertOptions(List.of(IGNORING_ARRAY_ORDER))
			.withServicePath("/2281/decisions?partyId=" + PARTY_ID)
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}

	@Test
	void test02_getElderlyCareSolDecision() {
		setupCall()
			.withHeader(AUTHORIZATION, BEARER)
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
			.withHeader(AUTHORIZATION, BEARER)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/decisions/3003?partyId=" + PARTY_ID + "&source=FAMILY_CARE")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}
}
