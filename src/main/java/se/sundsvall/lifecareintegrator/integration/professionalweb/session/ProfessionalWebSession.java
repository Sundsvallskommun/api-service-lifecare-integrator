package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.ProfessionalWebCookies.SIGNED_IN_COOKIE;

/**
 * One Lifecare session in memory for the whole process, and the headers that prove it. Sign-in and bootstrap are
 * single-flight, and a failure is never cached, so the next call tries again.
 */
@Component
public class ProfessionalWebSession {

	public static final String MODULE = "WESE.FC.ProfessionalWeb";

	private static final Logger LOG = LoggerFactory.getLogger(ProfessionalWebSession.class);

	private final ProfessionalWebProperties properties;
	private final ProfessionalWebSignIn signIn;
	private final ProfessionalWebHttp http;
	private final Clock clock;
	private final ProfessionalWebCookies cookies;
	private final Set<String> bootstrappedModules = ConcurrentHashMap.newKeySet();
	private final Object signInLock = new Object();
	private final Object bootstrapLock = new Object();

	private volatile Instant establishedAt;

	public ProfessionalWebSession(final ProfessionalWebProperties properties, final ProfessionalWebSignIn signIn, final ProfessionalWebHttp http, final Clock clock) {
		this.properties = properties;
		this.signIn = signIn;
		this.http = http;
		this.clock = clock;
		this.cookies = new ProfessionalWebCookies(clock);
	}

	/**
	 * Makes sure there is a session and returns its cookies and X-LEGACY-TOKEN, which ProfessionalWeb checks against the
	 * cookie on a write (a mismatch answers 500). Reads get it too, so both paths send the same headers.
	 */
	public Map<String, String> prepare() {
		if (!properties.isConfigured()) {
			throw Problem.valueOf(BAD_GATEWAY, "Lifecare ProfessionalWeb is not configured (integration.lifecare-professionalweb.url is unset)");
		}
		if (isExpired()) {
			LOG.info("Lifecare session has passed its TTL - signing in again");
			reset();
		}
		authenticate();
		// After authenticate, so the configured values win over a pasted session cookie and come back if Lifecare drops
		// one
		seedConfiguration();

		final var headers = new LinkedHashMap<String, String>();
		headers.put("Cookie", cookies.toHeader());
		cookies.get(SIGNED_IN_COOKIE).ifPresent(token -> headers.put("X-LEGACY-TOKEN", token));
		return headers;
	}

	/** Asks the identity portal for an artifact for {@code module}, only once the module has said it needs one. */
	public void bootstrapModule(final String module) {
		synchronized (bootstrapLock) {
			if (bootstrappedModules.contains(module)) {
				return;
			}
			final var artifact = http.followRedirects(properties.baseUrl() + "/" + module + "/Heartbeat", cookies, null);
			LOG.atInfo().addArgument(module).addArgument(artifact::describe).log("Lifecare handed {} its artifact ({})");
			if (artifact.status() != 200) {
				throw Problem.valueOf(BAD_GATEWAY, "Lifecare would not start a session for " + module + " (" + artifact.describe() + ")");
			}
			bootstrappedModules.add(module);
		}
	}

	public void absorb(final ProfessionalWebResponse response) {
		absorbSetCookies(response.setCookies());
	}

	public void absorbSetCookies(final Collection<String> setCookies) {
		cookies.absorbSetCookie(List.copyOf(setCookies));
	}

	/** Throws the session away, module bootstraps included: their artifacts belong to the session that died. */
	public void reset() {
		synchronized (signInLock) {
			cookies.clear();
			bootstrappedModules.clear();
			establishedAt = null;
		}
	}

	/** Whether a signed-in session is held, not whether Lifecare still accepts it. */
	public boolean isEstablished() {
		return establishedAt != null && cookies.has(SIGNED_IN_COOKIE);
	}

	/** What the identity portal reads off a browser's first query string. Nothing issues these cookies to a server. */
	private void seedConfiguration() {
		setIfPresent("metadomain", properties.domain());
		setIfPresent("actor", properties.actor());
		setIfPresent("idpmethod", properties.idpMethod());
		setIfPresent("federationprofile", properties.federationProfile());
	}

	/**
	 * Takes the configured session instead of signing in. Once Lifecare stops accepting it, every reset lands here with
	 * the same dead session, and only a new configured session helps.
	 */
	private void useSeededSession() {
		cookies.absorbCookieHeader(properties.sessionCookie());
		if (!cookies.has(SIGNED_IN_COOKIE)) {
			throw Problem.valueOf(BAD_GATEWAY, "The configured Lifecare session cookie has no " + SIGNED_IN_COOKIE + ", so it is not a signed-in session");
		}
		LOG.warn("Lifecare is running on a configured session instead of signing in - replace it when Lifecare stops accepting it");
	}

	/**
	 * Pings Heartbeat so a held session does not time out on idle; never signs in. A session past its TTL is reset
	 * instead, so the ping cannot stretch the TTL. A failure is only logged: the next real call handles it.
	 */
	public void keepAlive() {
		if (!isEstablished()) {
			return;
		}
		if (isExpired()) {
			LOG.info("Lifecare session has passed its TTL during keep-alive - resetting it instead of pinging Heartbeat");
			reset();
			return;
		}
		try {
			final var answer = http.followRedirects(properties.baseUrl() + "/" + MODULE + "/Heartbeat", cookies, null);
			LOG.atInfo().addArgument(answer::describe).log("Lifecare keep-alive: {}");
		} catch (final RuntimeException e) {
			LOG.warn("Lifecare keep-alive failed ({})", e.getClass().getSimpleName());
		}
	}

	private void setIfPresent(final String name, final String value) {
		if (value != null && !value.isBlank()) {
			cookies.set(name, value);
		}
	}

	private boolean isExpired() {
		final var established = establishedAt;
		return established != null && !clock.instant().isBefore(established.plus(properties.sessionTtl()));
	}

	private void authenticate() {
		if (isEstablished()) {
			return;
		}
		synchronized (signInLock) {
			// Whoever held the lock before us may already have signed in.
			if (isEstablished()) {
				return;
			}
			LOG.info("Establishing a Lifecare session as the integration account");
			// Start from nothing: a failed attempt may have left half a flow's cookies behind.
			cookies.clear();
			bootstrappedModules.clear();
			seedConfiguration();
			if (properties.hasSeededSession()) {
				useSeededSession();
			} else {
				signIn.signIn(cookies);
			}
			establishedAt = clock.instant();
			// Names only, never values.
			LOG.atInfo().addArgument(() -> String.join(", ", cookies.getNames())).log("Lifecare session holds: {}");
		}
	}
}
