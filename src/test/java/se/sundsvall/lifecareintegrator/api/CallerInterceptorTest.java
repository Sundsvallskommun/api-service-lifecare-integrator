package se.sundsvall.lifecareintegrator.api;

import java.util.Base64;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.service.Caller;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.CLIENT_ID;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.toJwt;
import static se.sundsvall.lifecareintegrator.api.CallerInterceptor.JWT_ASSERTION_HEADER;

class CallerInterceptorTest {

	private final CallerInterceptor interceptor = new CallerInterceptor(JsonMapper.builder().build());
	private final MockHttpServletResponse response = new MockHttpServletResponse();

	@AfterEach
	void removeCallerContext() {
		Identifier.remove();
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void preHandleKeepsTheClientIdForTheRestOfTheRequest() throws Exception {
		final var request = createRequest(JWT, SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(Caller.current()).isEqualTo(new Caller(CLIENT_ID, "joe01doe", "adAccount", null));
	}

	@Test
	void preHandleReadsTheJwtAsWso2SendsIt() throws Exception {
		final var jwt = JWT.replace(".signature", ".iGW6d1qd84B+cFAR0RKYg6c/UjyTFKbBZh==");
		final var request = createRequest(jwt, SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(Caller.current().clientId()).isEqualTo(CLIENT_ID);
	}

	@Test
	void preHandleAcceptsAPayloadInPlainBase64() throws Exception {
		// "?>?" encodes to "Pz4/" in plain base64 and to "Pz4_" in base64url
		final var payload = Base64.getEncoder().encodeToString("{\"sub\":\"?>?\"}".getBytes(UTF_8));
		assertThat(payload).contains("/");
		final var request = createRequest("eyJhbGciOiJSUzI1NiJ9." + payload + ".signature", SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(Caller.current().clientId()).isEqualTo("?>?");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"",
		"Basic dXNlcjpwYXNz",
		"not-a-jwt",
		"eyJhbGciOiJSUzI1NiJ9.%%%.signature",
		"eyJhbGciOiJSUzI1NiJ9.bm90IGpzb24.signature"
	})
	void preHandleRefusesAHeaderWithoutAReadableJwt(final String jwt) throws Exception {
		final var request = createRequest(jwt, SENT_BY);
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
		final var request = createRequest(toJwt(payload), SENT_BY);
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
		final var request = createRequest(JWT, sentBy);
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST);
		assertThatThrownBy(Caller::current).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void preHandleLetsAHandlerOutsideTheServiceThroughWithoutHeaders() throws Exception {
		final var request = createRequest(null, null);
		final var foreignHandler = new HandlerMethod(new StringBuilder(), StringBuilder.class.getMethod("toString"));

		assertThat(interceptor.preHandle(request, response, foreignHandler)).isTrue();
		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
		assertThatThrownBy(Caller::current).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void preHandleKeepsTheReference() throws Exception {
		final var reference = "R".repeat(255);
		final var request = createRequest(JWT, SENT_BY);
		request.addHeader("X-Reference", reference);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(Caller.current()).isEqualTo(new Caller(CLIENT_ID, "joe01doe", "adAccount", reference));
	}

	@Test
	void preHandleRefusesAReferenceLongerThanTheLogKeeps() throws Exception {
		final var request = createRequest(JWT, SENT_BY);
		request.addHeader("X-Reference", "R".repeat(256));
		final var handler = createOwnHandler();

		assertThatThrownBy(() -> interceptor.preHandle(request, response, handler))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST);
		assertThatThrownBy(Caller::current).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void preHandleRefusesACallerTheLogCannotKeep() throws Exception {
		final var handler = createOwnHandler();
		final var longSub = createRequest(toJwt("{\"sub\":\"" + "c".repeat(256) + "\"}"), SENT_BY);
		assertThatThrownBy(() -> interceptor.preHandle(longSub, response, handler)).hasFieldOrPropertyWithValue("detail", CallerInterceptor.CLIENT_TOO_LONG);

		final var longUser = createRequest(JWT, "u".repeat(256) + "; type=adAccount");
		assertThatThrownBy(() -> interceptor.preHandle(longUser, response, handler)).hasFieldOrPropertyWithValue("detail", CallerInterceptor.USER_TOO_LONG);

		final var longType = createRequest(JWT, "joe01doe; type=" + "t".repeat(65));
		assertThatThrownBy(() -> interceptor.preHandle(longType, response, handler)).hasFieldOrPropertyWithValue("detail", CallerInterceptor.USER_TOO_LONG);
	}

	@Test
	void preHandleKeepsACallerAtTheLimitsOfTheLog() throws Exception {
		final var request = createRequest(toJwt("{\"sub\":\"" + "c".repeat(255) + "\"}"), "u".repeat(255) + "; type=" + "t".repeat(64));

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(Caller.current().user()).hasSize(255);
	}

	/** Sets the user the way dept44's IdentifierFilter does before the interceptor runs. */
	private static MockHttpServletRequest createRequest(final String jwt, final String sentBy) {
		final var request = new MockHttpServletRequest();
		if (jwt != null) {
			request.addHeader(JWT_ASSERTION_HEADER, jwt);
		}
		Identifier.set(Identifier.parse(sentBy));
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		return request;
	}

	private static HandlerMethod createOwnHandler() throws NoSuchMethodException {
		return new HandlerMethod(new UserResource(null), UserResource.class.getMethod("toString"));
	}
}
