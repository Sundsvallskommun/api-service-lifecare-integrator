package se.sundsvall.lifecareintegrator.api;

import java.util.Base64;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webtestclient.autoconfigure.WebTestClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import se.sundsvall.dept44.support.Identifier;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

/**
 * Sends the calling system and the user that every resource requires with every request of the test's
 * {@code WebTestClient}.
 */
@TestConfiguration
public class CallerHeaders {

	public static final String CLIENT_ID = "junit-client";
	public static final String SENT_BY = "joe01doe; type=adAccount";

	public static String toBearer(final String payload) {
		final var encoder = Base64.getUrlEncoder().withoutPadding();
		return "Bearer " + encoder.encodeToString("{\"alg\":\"RS256\"}".getBytes(UTF_8)) + "." + encoder.encodeToString(payload.getBytes(UTF_8)) + ".signature";
	}

	@Bean
	WebTestClientBuilderCustomizer callerHeadersCustomizer() {
		return builder -> builder
			.defaultHeader(AUTHORIZATION, toBearer("{\"sub\":\"" + CLIENT_ID + "\"}"))
			.defaultHeader(Identifier.HEADER_NAME, SENT_BY);
	}
}
