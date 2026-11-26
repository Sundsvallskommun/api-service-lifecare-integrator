package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The cookies of one Lifecare session, thread safe. Every cookie in the flow is bound to the Lifecare host, so Domain
 * and Path are ignored. Deletions are honoured, so a session id Lifecare dropped is not sent again.
 */
public class ProfessionalWebCookies {

	/**
	 * Proves a signed-in session, unlike {@code ASP.NET_SessionId}, which anybody who loads a page gets. It is issued at
	 * the end of the SAML round trip and echoed in the {@code X-LEGACY-TOKEN} header on a write.
	 */
	public static final String SIGNED_IN_COOKIE = "LEGACY-TOKEN";

	private final Map<String, String> cookies = new LinkedHashMap<>();

	private final Clock clock;

	public ProfessionalWebCookies(final Clock clock) {
		this.clock = clock;
	}

	public synchronized void set(final String name, final String value) {
		cookies.put(name, value);
	}

	public synchronized void absorbSetCookie(final List<String> setCookieHeaders) {
		for (final var header : setCookieHeaders) {
			final var parts = header.split(";");
			final var pair = splitPair(parts[0]);
			if (pair.isEmpty()) {
				continue;
			}
			final var attributes = List.of(parts).subList(1, parts.length);
			if (isDeletion(attributes)) {
				cookies.remove(pair.get().getKey());
			} else {
				cookies.put(pair.get().getKey(), pair.get().getValue());
			}
		}
	}

	public synchronized void absorbCookieHeader(final String header) {
		for (final var pair : header.split(";")) {
			splitPair(pair).ifPresent(cookie -> cookies.put(cookie.getKey(), cookie.getValue()));
		}
	}

	public synchronized String toHeader() {
		return cookies.entrySet().stream()
			.map(entry -> entry.getKey() + "=" + entry.getValue())
			.collect(Collectors.joining("; "));
	}

	public synchronized boolean has(final String name) {
		return cookies.containsKey(name);
	}

	public synchronized Optional<String> get(final String name) {
		return Optional.ofNullable(cookies.get(name));
	}

	public synchronized List<String> getNames() {
		return new ArrayList<>(cookies.keySet());
	}

	public synchronized void clear() {
		cookies.clear();
	}

	private static Optional<Map.Entry<String, String>> splitPair(final String pair) {
		final var separator = pair.indexOf('=');
		if (separator <= 0) {
			return Optional.empty();
		}
		return Optional.of(Map.entry(pair.substring(0, separator).trim(), pair.substring(separator + 1).trim()));
	}

	private boolean isDeletion(final List<String> attributes) {
		return attributes.stream()
			.map(ProfessionalWebCookies::splitPair)
			.flatMap(Optional::stream)
			.anyMatch(attribute -> isExpired(attribute.getKey().toLowerCase(Locale.ROOT), attribute.getValue()));
	}

	private boolean isExpired(final String name, final String value) {
		if ("max-age".equals(name)) {
			try {
				return Long.parseLong(value) <= 0;
			} catch (final NumberFormatException _) {
				return false;
			}
		}
		if ("expires".equals(name)) {
			try {
				// ASP.NET writes the date with dashes (01-Jan-1970), which RFC 1123 spells with spaces.
				return !ZonedDateTime.parse(value.replace('-', ' '), DateTimeFormatter.RFC_1123_DATE_TIME).isAfter(ZonedDateTime.now(clock));
			} catch (final DateTimeParseException _) {
				return false;
			}
		}
		return false;
	}
}
