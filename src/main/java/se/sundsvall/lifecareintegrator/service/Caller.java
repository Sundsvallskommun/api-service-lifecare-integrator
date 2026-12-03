package se.sundsvall.lifecareintegrator.service;

import java.util.Optional;
import org.springframework.web.context.request.RequestContextHolder;

import static org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST;

/**
 * Who makes the current call: the calling system, the user in it, and the reference the client attached.
 *
 * @param clientId  the calling system, from the JWT's {@code sub}
 * @param user      the user, from {@code X-Sent-By}
 * @param userType  the type of the user, from {@code X-Sent-By}
 * @param reference the client's own reference, or {@code null} when it sent none
 */
public record Caller(String clientId, String user, String userType, String reference) {

	private static final String ATTRIBUTE = Caller.class.getName();

	/** Keeps the caller for the rest of the current request. */
	public void setForCurrentRequest() {
		RequestContextHolder.currentRequestAttributes().setAttribute(ATTRIBUTE, this, SCOPE_REQUEST);
	}

	/** The caller of the current request, which every call to the service's own resources has. */
	public static Caller current() {
		return Optional.ofNullable(RequestContextHolder.currentRequestAttributes().getAttribute(ATTRIBUTE, SCOPE_REQUEST))
			.map(Caller.class::cast)
			.orElseThrow(() -> new IllegalStateException("No caller for the current request"));
	}
}
