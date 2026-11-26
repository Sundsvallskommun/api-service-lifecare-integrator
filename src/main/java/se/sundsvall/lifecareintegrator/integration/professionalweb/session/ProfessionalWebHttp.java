package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpHeaders;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebForms;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;

/**
 * Plain OkHttp for sign-in, the module bootstrap and exchange: their forms and redirects cross hosts read off the
 * pages,
 * which a Feign client cannot follow. Every status is returned rather than thrown, and no body is logged, since it may
 * hold personal data or credentials.
 */
@Component
public class ProfessionalWebHttp {

	/** Lifecare has only ever been spoken to by browsers, so it is sent the browser the flow was captured from. */
	public static final Map<String, String> BROWSER_HEADERS = Map.of(
		"User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/153.0.0.0 Safari/537.36",
		"Accept-Language", "sv-SE,sv;q=0.9,en-US;q=0.8,en;q=0.7");

	/**
	 * Makes api2 answer a dead session with a bare 360 instead of the login page. For data calls only: on the bootstrap
	 * chain Lifecare would signal instead of redirect, and the session would never be established.
	 */
	public static final Map<String, String> AJAX_HEADERS = Map.of(
		"Accept", "application/json, text/javascript, */*; q=0.01",
		"X-Requested-With", "XMLHttpRequest",
		"ajax-no-cross-domain-redirect", "true");

	public static final Map<String, String> NAVIGATION_HEADERS = Map.of(
		"Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");

	/** Lifecare's own answer for this call needs a session. Not an HTTP status, a number its client agreed on. */
	public static final int SESSION_REQUIRED_STATUS = 360;

	public static final String IDENTITY_PORTAL_PATH = "IdentityPortalWeb";
	private static final int MAX_REDIRECT_HOPS = 10;

	private final OkHttpClient client;

	public ProfessionalWebHttp(@Qualifier("professionalWebHttpClient") final OkHttpClient client) {
		this.client = client;
	}

	public ProfessionalWebResponse send(final String method, final URI uri, final Map<String, String> headers, final byte[] body) {
		final var builder = new Request.Builder().url(uri.toString());
		headers.forEach(builder::header);
		builder.method(method, toRequestBody(body));

		try (var response = client.newCall(builder.build()).execute()) {
			final var responseHeaders = HttpHeaders.of(response.headers().toMultimap(), (name, value) -> true);
			return new ProfessionalWebResponse(response.code(), responseHeaders, response.body().bytes(), uri);
		} catch (final IOException e) {
			// The exception type is the whole diagnosis (a refused connection says something else than a timeout), and it
			// holds nothing about the person being looked up.
			throw Problem.valueOf(BAD_GATEWAY, "Lifecare could not be reached (" + e.getClass().getSimpleName() + ")");
		}
	}

	private static RequestBody toRequestBody(final byte[] body) {
		if (body == null) {
			return null;
		}
		return RequestBody.create(body);
	}

	/**
	 * Walks a redirect chain by hand, carrying each hop's cookies into the next, which the identity portal depends on.
	 * {@code formFields}, when given, are posted on the first hop; the rest are GETs, as a browser follows a 302.
	 */
	public ProfessionalWebResponse followRedirects(final String startUrl, final ProfessionalWebCookies cookies, final Map<String, String> formFields) {
		var uri = URI.create(startUrl);
		var remainingFormFields = formFields;

		for (var hop = 0; hop < MAX_REDIRECT_HOPS; hop++) {
			final var headers = new LinkedHashMap<String, String>();
			headers.putAll(BROWSER_HEADERS);
			headers.putAll(NAVIGATION_HEADERS);
			final var cookieHeader = cookies.toHeader();
			if (!cookieHeader.isEmpty()) {
				headers.put("Cookie", cookieHeader);
			}
			var method = "GET";
			byte[] body = null;
			if (remainingFormFields != null) {
				method = "POST";
				headers.put("Content-Type", "application/x-www-form-urlencoded");
				body = ProfessionalWebForms.encode(List.copyOf(remainingFormFields.entrySet()));
			}

			final var response = send(method, uri, headers, body);
			remainingFormFields = null;
			cookies.absorbSetCookie(response.setCookies());

			final var location = response.location();
			if (location.isEmpty()) {
				return response;
			}
			uri = uri.resolve(location.get());
		}

		throw Problem.valueOf(BAD_GATEWAY, "Lifecare kept redirecting while a session was being established");
	}
}
