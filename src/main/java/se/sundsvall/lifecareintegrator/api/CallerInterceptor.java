package se.sundsvall.lifecareintegrator.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Base64;
import java.util.Optional;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.Application;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

/**
 * Refuses a call to the service's own resources unless it names the calling system and the user. The gateway signs the
 * JWT, so the service trusts it without checking the signature.
 */
public class CallerInterceptor implements HandlerInterceptor {

	public static final String CLIENT_ID_ATTRIBUTE = CallerInterceptor.class.getName() + ".clientId";

	private static final String BEARER_PREFIX = "Bearer ";
	private static final String MISSING_CLIENT = "A JWT naming the calling system in 'sub' is required in the Authorization header";
	private static final String MISSING_USER = "The user is required in the X-Sent-By header, as '<value>; type=<type>'";

	private final JsonMapper jsonMapper;

	public CallerInterceptor(final JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public boolean preHandle(final HttpServletRequest request, final HttpServletResponse response, final Object handler) {
		if (!isOwnResource(handler)) {
			return true;
		}

		final var clientId = getClientId(request.getHeader(AUTHORIZATION))
			.orElseThrow(() -> Problem.valueOf(UNAUTHORIZED, MISSING_CLIENT));
		if (Identifier.parse(request.getHeader(Identifier.HEADER_NAME)) == null) {
			throw Problem.valueOf(BAD_REQUEST, MISSING_USER);
		}

		request.setAttribute(CLIENT_ID_ATTRIBUTE, clientId);
		return true;
	}

	private static boolean isOwnResource(final Object handler) {
		return handler instanceof final HandlerMethod method
			&& method.getBeanType().getPackageName().startsWith(Application.class.getPackageName());
	}

	private Optional<String> getClientId(final String authorization) {
		return Optional.ofNullable(authorization)
			.filter(value -> value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length()))
			.map(value -> value.substring(BEARER_PREFIX.length()).trim().split("\\."))
			.filter(parts -> parts.length >= 2)
			.flatMap(parts -> readPayload(parts[1]))
			.map(payload -> payload.path("sub"))
			.filter(JsonNode::isString)
			.map(JsonNode::asString)
			.filter(sub -> !sub.isBlank());
	}

	private Optional<JsonNode> readPayload(final String encodedPayload) {
		try {
			return Optional.of(jsonMapper.readTree(Base64.getUrlDecoder().decode(encodedPayload)));
		} catch (final IllegalArgumentException | JacksonException _) {
			return Optional.empty();
		}
	}
}
