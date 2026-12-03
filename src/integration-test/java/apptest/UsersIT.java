package apptest;

import org.junit.jupiter.api.Test;
import se.sundsvall.dept44.test.AbstractAppTest;
import se.sundsvall.dept44.test.annotation.wiremock.WireMockAppTestSuite;
import se.sundsvall.lifecareintegrator.Application;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpStatus.OK;

@WireMockAppTestSuite(files = "classpath:/UsersIT/", classes = Application.class)
class UsersIT extends AbstractAppTest {

	// A JWT whose payload is {"sub":"it-client"}
	private static final String BEARER = "Bearer eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJpdC1jbGllbnQifQ.signature";
	private static final String X_SENT_BY = "X-Sent-By";
	private static final String SENT_BY = "joe01doe; type=adAccount";

	private static final String RESPONSE_FILE = "response.json";

	@Test
	void test01_getUsers() {
		setupCall()
			.withHeader(AUTHORIZATION, BEARER)
			.withHeader(X_SENT_BY, SENT_BY)
			.withServicePath("/2281/users?limit=100")
			.withHttpMethod(GET)
			.withExpectedResponseStatus(OK)
			.withExpectedResponse(RESPONSE_FILE)
			.sendRequestAndVerifyResponse();
	}
}
