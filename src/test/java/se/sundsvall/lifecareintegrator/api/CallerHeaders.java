package se.sundsvall.lifecareintegrator.api;

import java.util.Base64;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * The calling system and the user that every call to the service's own resources must send.
 */
public final class CallerHeaders {

	public static final String X_SENT_BY = "X-Sent-By";
	public static final String CLIENT_ID = "junit-client";
	public static final String SENT_BY = "joe01doe; type=adAccount";
	// A JWT whose payload is {"sub":"junit-client"}
	public static final String BEARER = "Bearer eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJqdW5pdC1jbGllbnQifQ.signature";

	private CallerHeaders() {}

	public static String toBearer(final String payload) {
		final var encoder = Base64.getUrlEncoder().withoutPadding();
		return "Bearer " + encoder.encodeToString("{\"alg\":\"RS256\"}".getBytes(UTF_8)) + "." + encoder.encodeToString(payload.getBytes(UTF_8)) + ".signature";
	}
}
