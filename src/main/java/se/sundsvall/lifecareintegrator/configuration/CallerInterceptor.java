package se.sundsvall.lifecareintegrator.configuration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Base64;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.service.CallingSystem;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

/**
 * Refuses a call to the service's own resources unless it names the calling system and the user. WSO2 passes its own
 * signed JWT on in X-JWT-Assertion, so the service trusts it without checking the signature.
 */
@Component
public class CallerInterceptor implements HandlerInterceptor, WebMvcConfigurer {

	public static final String JWT_ASSERTION_HEADER = "X-JWT-Assertion";
	public static final String MISSING_CLIENT = "A JWT naming the calling system in 'sub' is required in the X-JWT-Assertion header";
	public static final String MISSING_USER = "The user is required in the X-Sent-By header, as '<value>; type=<type>'";

	private static final String OWN_PACKAGE_PREFIX = Application.class.getPackageName() + ".";

	private final JsonMapper jsonMapper;

	public CallerInterceptor(final JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void addInterceptors(final InterceptorRegistry registry) {
		registry.addInterceptor(this);
	}

	private static boolean isOwnResource(final HandlerMethod handler) {
		return handler.getBeanType().getPackageName().startsWith(OWN_PACKAGE_PREFIX);
	}

	@Override
	public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) {
		if (!(handler instanceof final HandlerMethod method && isOwnResource(method))) {
			return true;
		}

		final var callingSystem = getSubject(request.getHeader(JWT_ASSERTION_HEADER))
			.orElseThrow(() -> Problem.valueOf(UNAUTHORIZED, MISSING_CLIENT));
		if (Identifier.get() == null) {
			throw Problem.valueOf(BAD_REQUEST, MISSING_USER);
		}

		CallingSystem.set(callingSystem);
		return true;
	}

	private Optional<String> getSubject(final String jwt) {
		return Optional.ofNullable(jwt)
			.map(value -> value.trim().split("\\."))
			.filter(parts -> parts.length >= 2)
			.flatMap(parts -> readPayload(parts[1]))
			.map(payload -> payload.path("sub"))
			.filter(JsonNode::isString)
			.map(JsonNode::asString)
			.filter(sub -> !sub.isBlank());
	}

	private Optional<JsonNode> readPayload(final String encodedPayload) {
		try {
			// Accepts plain base64 as well as the base64url a JWT should use
			final var urlSafePayload = encodedPayload.replace('+', '-').replace('/', '_');
			return Optional.of(jsonMapper.readTree(Base64.getUrlDecoder().decode(urlSafePayload)));
		} catch (final IllegalArgumentException | JacksonException _) {
			return Optional.empty();
		}
	}
}
