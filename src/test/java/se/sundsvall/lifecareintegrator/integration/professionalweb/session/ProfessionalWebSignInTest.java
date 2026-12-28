package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.http;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.loginPage;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.properties;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.stubSignIn;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.totpPage;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.session.SignInStubs.tssPage;

class ProfessionalWebSignInTest {

	/** The ASCII secret "12345678901234567890" of RFC 6238 appendix B, in Base32; its code at second 59 is 287082. */
	private static final String RFC_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

	private WireMockServer wireMock;
	private ProfessionalWebSignIn signIn;

	@BeforeEach
	void setUp() {
		wireMock = new WireMockServer(options().dynamicPort());
		wireMock.start();
		signIn = new ProfessionalWebSignIn(properties(wireMock, "user", "pw", null), http(), Clock.systemUTC());
		stubSignIn(wireMock);
	}

	@AfterEach
	void tearDown() {
		wireMock.stop();
	}

	@Test
	void wrongCredentials() {
		wireMock.stubFor(post(urlPathEqualTo("/idp/login/post")).atPriority(1).willReturn(ok(loginPage("/idp/login/retry"))));

		assertThatThrownBy(() -> signIn.signIn(cookies())).hasMessageContaining("sign in a second time");
	}

	@Test
	void waitingRoom() {
		wireMock.stubFor(post(urlPathEqualTo("/idp/login/post")).atPriority(1)
			.willReturn(ok("<form action=\"/idp/wait\"><input type=hidden name=poll value=1></form>")));
		wireMock.stubFor(post(urlPathEqualTo("/idp/wait")).willReturn(ok("<form action=\"/idp/wait\"><input type=hidden name=poll value=2></form>")));

		assertThatThrownBy(() -> signIn.signIn(cookies())).hasMessageContaining("waiting at /idp/wait");
	}

	@Test
	void noPasswordField() {
		wireMock.stubFor(get(urlPathEqualTo("/idp/login")).atPriority(1).willReturn(ok("<p>Ange engångskod</p>")));

		assertThatThrownBy(() -> signIn.signIn(cookies())).hasMessageContaining("no password field");
	}

	@Test
	void noAccount() {
		final var withoutAccount = new ProfessionalWebSignIn(properties(wireMock, null, null, null), http(), Clock.systemUTC());

		assertThatThrownBy(() -> withoutAccount.signIn(cookies())).hasMessageContaining("No Lifecare account configured");
	}

	@Test
	void unreachable() {
		final var properties = new ProfessionalWebProperties("http://localhost:1", "d", "a", "saml", null, "u", "p", Duration.ofMinutes(1), 1, 1, null, false, null, null);
		final var broken = new ProfessionalWebSignIn(properties, http(), Clock.systemUTC());

		assertThatThrownBy(() -> broken.signIn(cookies())).hasMessageContaining("could not be reached");
	}

	@Test
	void idpMethodTssSignsInOnTheTssPage() {
		final var cookies = cookies();
		wireMock.stubFor(get(urlPathEqualTo("/WE.Flow.Html")).atPriority(1).withQueryParam("IDPMethod", equalTo("TSS"))
			.willReturn(aResponse().withStatus(302).withHeader("Location", "/idp/AuthenticateTss.aspx")));
		wireMock.stubFor(get(urlPathEqualTo("/idp/AuthenticateTss.aspx")).willReturn(ok(tssPage())));
		wireMock.stubFor(post(urlPathEqualTo("/idp/AuthenticateTss.aspx")).willReturn(ok(tssPage())));
		wireMock.stubFor(post(urlPathEqualTo("/idp/AuthenticateTss.aspx")).atPriority(1)
			.withRequestBody(containing("UserNameTextBox=user"))
			.withRequestBody(containing("PasswordTextBox=pw"))
			.withRequestBody(containing("DropDownListLoginType=TSS"))
			.withRequestBody(containing("btnLogin=Logga+in"))
			.willReturn(aResponse().withStatus(302).withHeader("Location", "/WE.Flow.Html/").withHeader("Set-Cookie", "LEGACY-TOKEN=tok; path=/; secure")));

		signInWith("TSS").signIn(cookies);

		assertThat(cookies.has(ProfessionalWebCookies.SIGNED_IN_COOKIE)).isTrue();
		wireMock.verify(1, postRequestedFor(urlPathEqualTo("/idp/AuthenticateTss.aspx")));
		wireMock.verify(0, postRequestedFor(urlPathEqualTo("/idp/login/post")));
	}

	@Test
	void idpMethodSamlSignsInThroughMobilityGuard() {
		final var cookies = cookies();

		signInWith("saml").signIn(cookies);

		assertThat(cookies.has(ProfessionalWebCookies.SIGNED_IN_COOKIE)).isTrue();
		wireMock.verify(1, getRequestedFor(urlPathEqualTo("/WE.Flow.Html")).withQueryParam("IDPMethod", equalTo("saml")));
		wireMock.verify(1, postRequestedFor(urlPathEqualTo("/idp/login/post")));
	}

	@Test
	void signsInWithAOneTimeCode() {
		stubTotpSignIn();
		final var cookies = cookies();

		totpSignIn(true, RFC_SECRET).signIn(cookies);

		assertThat(cookies.has(ProfessionalWebCookies.SIGNED_IN_COOKIE)).isTrue();
		wireMock.verify(postRequestedFor(urlPathEqualTo("/mg-local/auth/totp/verify"))
			.withRequestBody(containing("uid=user")).withRequestBody(containing("otp=pw")));
		wireMock.verify(postRequestedFor(urlPathEqualTo("/mg-local/auth/totp/verify/otp")).withRequestBody(equalTo("token=287082")));
	}

	@Test
	void twoFactorEnabledWithoutACodeStepSignsInAsBefore() {
		final var cookies = cookies();

		totpSignIn(true, RFC_SECRET).signIn(cookies);

		assertThat(cookies.has(ProfessionalWebCookies.SIGNED_IN_COOKIE)).isTrue();
	}

	@Test
	void codeAskedForWhileTwoFactorIsDisabled() {
		stubTotpSignIn();

		assertThatThrownBy(() -> totpSignIn(false, RFC_SECRET).signIn(cookies())).hasMessageContaining("two-factor sign-in is disabled");
		wireMock.verify(0, postRequestedFor(urlPathEqualTo("/mg-local/auth/totp/verify/otp")));
	}

	@Test
	void twoFactorEnabledWithoutASecret() {
		assertThatThrownBy(() -> totpSignIn(true, null).signIn(cookies())).hasMessageContaining("no TOTP secret is configured");
	}

	@Test
	void codeRejected() {
		stubTotpSignIn();
		wireMock.stubFor(post(urlPathEqualTo("/mg-local/auth/totp/verify/otp")).atPriority(1).willReturn(ok(totpPage(true))));

		assertThatThrownBy(() -> totpSignIn(true, RFC_SECRET).signIn(cookies())).hasMessageContaining("one-time code a second time");
	}

	private void stubTotpSignIn() {
		wireMock.stubFor(get(urlPathEqualTo("/idp/login")).atPriority(1).willReturn(ok(totpPage(false))));
		wireMock.stubFor(post(urlPathEqualTo("/mg-local/auth/totp/verify")).willReturn(ok(totpPage(true))));
		wireMock.stubFor(post(urlPathEqualTo("/mg-local/auth/totp/verify/otp")).willReturn(ok("""
			<form method="post" action="/IdentityPortalWeb/acs"><textarea name="SAMLResponse">PHNhbWw+</textarea></form>
			""")));
	}

	/** Signs in at the moment RFC 6238's first test vector is computed for, so the code is known. */
	private ProfessionalWebSignIn totpSignIn(final boolean twoFactorEnabled, final String totpSecret) {
		final var base = properties(wireMock, "user", "pw", null);
		final var properties = new ProfessionalWebProperties(base.url(), base.domain(), base.actor(), base.idpMethod(), base.federationProfile(),
			base.username(), base.password(), base.sessionTtl(), base.connectTimeout(), base.readTimeout(), null, twoFactorEnabled, totpSecret, null);
		return new ProfessionalWebSignIn(properties, http(), Clock.fixed(Instant.ofEpochSecond(59), ZoneOffset.UTC));
	}

	private ProfessionalWebSignIn signInWith(final String idpMethod) {
		final var base = properties(wireMock, "user", "pw", null);
		final var properties = new ProfessionalWebProperties(base.url(), base.domain(), base.actor(), idpMethod, base.federationProfile(),
			base.username(), base.password(), base.sessionTtl(), base.connectTimeout(), base.readTimeout(), null, false, null, null);
		return new ProfessionalWebSignIn(properties, http(), Clock.systemUTC());
	}

	private static ProfessionalWebCookies cookies() {
		return new ProfessionalWebCookies(Clock.systemUTC());
	}
}
