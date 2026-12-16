package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.ProfessionalWebCookies.SIGNED_IN_COOKIE;

/**
 * Signs in as the integration account by walking a browser's flow, through MobilityGuard or Lifecare's own TSS login:
 * credentials, a one-time code when two-factor sign-in is enabled, and for MobilityGuard the SAML assertion back to
 * Lifecare. Throws on a page it cannot answer.
 */
@Component
public class ProfessionalWebSignIn {

	private static final Logger LOG = LoggerFactory.getLogger(ProfessionalWebSignIn.class);

	/** Post the SAML request onwards, sign in, send the code, post the assertion back. Four hops, the rest is slack. */
	private static final int MAX_FORM_HOPS = 6;

	private final ProfessionalWebProperties properties;
	private final ProfessionalWebHttp http;
	private final Clock clock;

	public ProfessionalWebSignIn(final ProfessionalWebProperties properties, final ProfessionalWebHttp http, final Clock clock) {
		this.properties = properties;
		this.http = http;
		this.clock = clock;
	}

	public void signIn(final ProfessionalWebCookies cookies) {
		if (!properties.hasAccount()) {
			throw Problem.valueOf(BAD_GATEWAY, "No Lifecare account configured (integration.lifecare-professionalweb.username/password)");
		}
		if (properties.twoFactorEnabled() && !properties.hasTotpSecret()) {
			throw Problem.valueOf(BAD_GATEWAY, "Two-factor sign-in is enabled but no TOTP secret is configured (integration.lifecare-professionalweb.totp-secret)");
		}

		var response = http.followRedirects(buildEntryUrl(), cookies, null);
		var credentialsSent = false;
		var codeSent = false;
		String lastAction = null;

		for (var hop = 0; hop < MAX_FORM_HOPS && !cookies.has(SIGNED_IN_COOKIE); hop++) {
			final var form = SignInForm.extract(response.bodyAsString(), response.uri().toString());
			if (form.isEmpty()) {
				break;
			}
			final var fields = new LinkedHashMap<>(form.get().fields());
			if (form.get().isOneTimeCode()) {
				requireFirstCode(codeSent);
				fields.put(form.get().codeField(), generateCode());
				codeSent = true;
			} else if (form.get().isSignIn()) {
				requireFirstSignIn(credentialsSent);
				fillCredentials(form.get(), fields);
				credentialsSent = true;
			}

			final var action = form.get().action();
			requireNotWaiting(action, lastAction);
			lastAction = action;

			logStep(form.get(), action);
			response = http.followRedirects(action, cookies, fields);
		}

		requireSignedIn(cookies, credentialsSent);
		LOG.info("Lifecare accepted the integration account");
	}

	/**
	 * A page that posts itself back to the same place is a waiting room, not a step: the identity provider is polling
	 * while something outside the page authenticates. Posting again only hammers it.
	 */
	private static void requireNotWaiting(final String action, final String lastAction) {
		if (action.equals(lastAction)) {
			throw Problem.valueOf(BAD_GATEWAY, "The identity provider is waiting at " + URI.create(action).getPath()
				+ " rather than asking for a password - the account is not being offered password sign-in");
		}
	}

	/**
	 * Asked a second time: either the credentials are wrong, or the account is asked for something a server cannot give.
	 */
	private static void requireFirstSignIn(final boolean credentialsSent) {
		if (credentialsSent) {
			throw Problem.valueOf(BAD_GATEWAY,
				"Lifecare asked the integration account to sign in a second time - check the credentials, or whether the account is enrolled for a one-time code");
		}
	}

	private static void requireFirstCode(final boolean codeSent) {
		if (codeSent) {
			throw Problem.valueOf(BAD_GATEWAY,
				"Lifecare asked the integration account for a one-time code a second time - check the TOTP secret, and that this server's clock is right");
		}
	}

	private String generateCode() {
		if (!properties.twoFactorEnabled()) {
			throw Problem.valueOf(BAD_GATEWAY,
				"Lifecare asks the integration account for a one-time code but two-factor sign-in is disabled (integration.lifecare-professionalweb.two-factor-enabled)");
		}
		return TotpGenerator.generateCode(properties.totpSecret(), clock.instant());
	}

	private static void requireSignedIn(final ProfessionalWebCookies cookies, final boolean credentialsSent) {
		if (cookies.has(SIGNED_IN_COOKIE)) {
			return;
		}
		if (credentialsSent) {
			throw Problem.valueOf(BAD_GATEWAY, "Lifecare never issued a session after the integration account signed in");
		}
		throw Problem.valueOf(BAD_GATEWAY, "The Lifecare sign-in page had no password field - the flow may be asking for a one-time code");
	}

	/** Names the step without naming what is in it, so a flow that stalls says where it stalled. */
	private static void logStep(final SignInForm form, final String action) {
		if (LOG.isInfoEnabled()) {
			final var actionUri = URI.create(action);
			LOG.info("Lifecare sign-in: posting {} to {}{}", describeStep(form), actionUri.getHost(), actionUri.getPath());
		}
	}

	private void fillCredentials(final SignInForm form, final LinkedHashMap<String, String> fields) {
		if (form.usernameField() == null) {
			throw Problem.valueOf(BAD_GATEWAY, "Could not tell which field the Lifecare username belongs in on the sign-in page");
		}
		fields.put(form.usernameField(), properties.username());
		fields.put(form.passwordField(), properties.password());
	}

	private static String describeStep(final SignInForm form) {
		if (form.isOneTimeCode()) {
			return "a one-time code";
		}
		if (form.isSignIn()) {
			return "credentials";
		}
		return "the flow onwards";
	}

	/** Lifecare's entry point for a caseworker, the URL a browser is pointed at to start the flow. */
	private String buildEntryUrl() {
		return properties.baseUrl() + "/WE.Flow.Html"
			+ "?domain=" + encode(properties.domain())
			+ "&Actor=" + encode(properties.actor())
			+ "&IDPMethod=" + encode(properties.idpMethod());
	}

	private static String encode(final String value) {
		if (value == null) {
			return "";
		}
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
