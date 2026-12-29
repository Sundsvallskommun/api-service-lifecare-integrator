package se.sundsvall.lifecareintegrator.service;

import org.springframework.web.context.request.RequestContextHolder;

import static org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST;

/**
 * The system that makes the current call, from the JWT's {@code sub}, kept for the request as Identifier keeps the
 * user.
 */
public final class CallingSystem {

	private static final String ATTRIBUTE = CallingSystem.class.getName();

	private CallingSystem() {}

	public static void set(final String callingSystem) {
		RequestContextHolder.currentRequestAttributes().setAttribute(ATTRIBUTE, callingSystem, SCOPE_REQUEST);
	}

	/** The calling system of the current request, or {@code null} outside the service's own resources. */
	public static String get() {
		return (String) RequestContextHolder.currentRequestAttributes().getAttribute(ATTRIBUTE, SCOPE_REQUEST);
	}
}
