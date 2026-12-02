package apptest;

import java.util.Base64;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.dept44.test.AbstractAppTest;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

/**
 * Sends the calling system and the user that every resource requires with every call.
 */
abstract class CallerAppTest extends AbstractAppTest {

	static final String CLIENT_ID = "it-client";
	static final String SENT_BY = "joe01doe; type=adAccount";

	static String toBearer(final String payload) {
		final var encoder = Base64.getUrlEncoder().withoutPadding();
		return "Bearer " + encoder.encodeToString("{\"alg\":\"RS256\"}".getBytes(UTF_8)) + "." + encoder.encodeToString(payload.getBytes(UTF_8)) + ".signature";
	}

	@Override
	public AbstractAppTest setupCall() {
		return super.setupCall()
			.withHeader(AUTHORIZATION, toBearer("{\"sub\":\"" + CLIENT_ID + "\"}"))
			.withHeader(Identifier.HEADER_NAME, SENT_BY);
	}
}
