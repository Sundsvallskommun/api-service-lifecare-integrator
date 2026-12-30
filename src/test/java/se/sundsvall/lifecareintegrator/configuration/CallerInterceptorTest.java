package se.sundsvall.lifecareintegrator.configuration;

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
import se.sundsvall.lifecareintegrator.service.CallingSystem;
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
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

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
		assertThat(CallingSystem.get()).isEqualTo(CLIENT_ID);
	}

	@Test
	void preHandleReadsTheJwtAsWso2SendsIt() throws Exception {
		final var jwt = JWT.replace(".signature", ".iGW6d1qd84B+cFAR0RKYg6c/UjyTFKbBZh==");
		final var request = createRequest(jwt, SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(CallingSystem.get()).isEqualTo(CLIENT_ID);
	}

	@Test
	void preHandleAcceptsAPayloadInPlainBase64() throws Exception {
		// "?>?" encodes to "Pz4/" in plain base64 and to "Pz4_" in base64url
		final var payload = Base64.getEncoder().encodeToString("{\"sub\":\"?>?\"}".getBytes(UTF_8));
		assertThat(payload).contains("/");
		final var request = createRequest("eyJhbGciOiJSUzI1NiJ9." + payload + ".signature", SENT_BY);

		assertThat(interceptor.preHandle(request, response, createOwnHandler())).isTrue();
		assertThat(CallingSystem.get()).isEqualTo("?>?");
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
		assertThat(CallingSystem.get()).isNull();
	}

	@Test
	void preHandleLetsAHandlerOutsideTheServiceThroughWithoutHeaders() throws Exception {
		final var request = createRequest(null, null);
		final var foreignHandler = new HandlerMethod(new StringBuilder(), StringBuilder.class.getMethod("toString"));

		assertThat(interceptor.preHandle(request, response, foreignHandler)).isTrue();
		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
		assertThat(CallingSystem.get()).isNull();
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

	/** Any handler in the service's own package counts as one of its resources, this test included. */
	private HandlerMethod createOwnHandler() throws NoSuchMethodException {
		return new HandlerMethod(this, CallerInterceptorTest.class.getMethod("toString"));
	}
}
