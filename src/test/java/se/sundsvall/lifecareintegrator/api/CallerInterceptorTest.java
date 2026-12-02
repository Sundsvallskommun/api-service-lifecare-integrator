package se.sundsvall.lifecareintegrator.api;

import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.CLIENT_ID;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.toBearer;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.CLIENT_ID_ATTRIBUTE;

class CallerInterceptorTest {

	private static final String VALID_BEARER = toBearer("{\"sub\":\"" + CLIENT_ID + "\"}");

	private final CallerInterceptor interceptor = new CallerInterceptor(JsonMapper.builder().build());
	private final MockHttpServletResponse response = new MockHttpServletResponse();

	@AfterEach
	void removeIdentifier() {
		Identifier.remove();
	}

	@Test
	void preHandleKeepsTheClientIdForTheRestOfTheRequest() throws Exception {
		final var request = createRequest(VALID_BEARER, SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(request.getAttribute(CLIENT_ID_ATTRIBUTE)).isEqualTo(CLIENT_ID);
	}

	@Test
	void preHandleAcceptsAnyCaseOfTheBearerPrefix() throws Exception {
		final var request = createRequest(VALID_BEARER.replace("Bearer", "bearer"), SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(request.getAttribute(CLIENT_ID_ATTRIBUTE)).isEqualTo(CLIENT_ID);
	}

	@Test
	void preHandleAcceptsAPayloadInPlainBase64() throws Exception {
		// "?>?" encodes to "Pz4/" in plain base64 and to "Pz4_" in base64url
		final var payload = Base64.getEncoder().encodeToString("{\"sub\":\"?>?\"}".getBytes(UTF_8));
		assertThat(payload).contains("/");
		final var request = createRequest("Bearer eyJhbGciOiJSUzI1NiJ9." + payload + ".signature", SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(request.getAttribute(CLIENT_ID_ATTRIBUTE)).isEqualTo("?>?");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"",
		"Basic dXNlcjpwYXNz",
		"Bearer",
		"Bearer not-a-jwt",
		"Bearer eyJhbGciOiJSUzI1NiJ9.%%%.signature",
		"Bearer eyJhbGciOiJSUzI1NiJ9.bm90IGpzb24.signature"
	})
	void preHandleRefusesAnAuthorizationWithoutAReadableJwt(final String authorization) throws Exception {
		final var request = createRequest(authorization, SENT_BY);
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", UNAUTHORIZED);
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{}", "{\"sub\":\"\"}", "{\"sub\":\" \"}", "{\"sub\":42}", "{\"sub\":null}", "[]"
	})
	void preHandleRefusesAJwtWithoutSub(final String payload) throws Exception {
		final var request = createRequest(toBearer(payload), SENT_BY);
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", UNAUTHORIZED);
	}

	@Test
	void preHandleChecksTheJwtBeforeTheUser() throws Exception {
		final var request = createRequest(null, null);
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", UNAUTHORIZED);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"", "joe01doe", "type=adAccount", "joe01doe; adAccount"
	})
	void preHandleRefusesAMissingOrMalformedUser(final String sentBy) throws Exception {
		final var request = createRequest(VALID_BEARER, sentBy);
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST);
		assertThat(request.getAttribute(CLIENT_ID_ATTRIBUTE)).isNull();
	}

	@Test
	void preHandleLetsAHandlerOutsideTheServiceThroughWithoutHeaders() throws Exception {
		final var request = createRequest(null, null);
		final var foreignHandler = new HandlerMethod(new StringBuilder(), StringBuilder.class.getMethod("toString"));

		assertThat(interceptor.preHandle(request, response, foreignHandler)).isTrue();
		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
		assertThat(request.getAttribute(CLIENT_ID_ATTRIBUTE)).isNull();
	}

	/** Sets the user the way dept44's IdentifierFilter does before the interceptor runs. */
	private static MockHttpServletRequest createRequest(final String authorization, final String sentBy) {
		final var request = new MockHttpServletRequest();
		if (authorization != null) {
			request.addHeader(AUTHORIZATION, authorization);
		}
		Identifier.set(Identifier.parse(sentBy));
		return request;
	}

	private static HandlerMethod createOwnHandler() throws NoSuchMethodException {
		return new HandlerMethod(new UserResource(null), UserResource.class.getMethod("toString"));
	}
}
