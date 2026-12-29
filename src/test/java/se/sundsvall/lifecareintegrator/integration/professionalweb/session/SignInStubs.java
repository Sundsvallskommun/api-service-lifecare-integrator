package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import okhttp3.OkHttpClient;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

/**
 * A fake Lifecare and MobilityGuard for the tests that sign in: the flow a browser walks, ending in LEGACY-TOKEN=tok.
 */
public final class SignInStubs {

	/** The session time to live every properties() carries. */
	public static final Duration SESSION_TTL = Duration.ofMinutes(20);

	private SignInStubs() {}

	public static void stubSignIn(final WireMockServer wireMock) {
		wireMock.stubFor(get(urlPathEqualTo("/WE.Flow.Html")).withQueryParam("domain", equalTo("Domain"))
			.willReturn(aResponse().withStatus(302).withHeader("Location", "/idp/login").withHeader("Set-Cookie", "ASP.NET_SessionId=s; path=/")));
		wireMock.stubFor(get(urlPathEqualTo("/idp/login")).willReturn(ok(loginPage("/idp/login/post"))));
		wireMock.stubFor(post(urlPathEqualTo("/idp/login/post")).willReturn(ok("""
			<form method="post" action="/IdentityPortalWeb/acs"><textarea name="SAMLResponse">PHNhbWw+</textarea></form>
			""")));
		wireMock.stubFor(post(urlPathEqualTo("/IdentityPortalWeb/acs")).willReturn(aResponse().withStatus(302)
			.withHeader("Location", "/WE.Flow.Html/").withHeader("Set-Cookie", "LEGACY-TOKEN=tok; path=/; secure")));
		wireMock.stubFor(get(urlPathEqualTo("/WE.Flow.Html/")).willReturn(ok("<html>Lifecare</html>")));
	}

	public static String loginPage(final String action) {
		return """
			<form action="%s" method="post">
			  <input type="hidden" name="uid" value="">
			  <input type="hidden" name="otp" value="">
			  <input type="hidden" name="state" value="s1">
			</form>
			""".formatted(action);
	}

	/**
	 * MobilityGuard's TOTP login: the credentials form and the code form on one page, the code form's submit disabled until
	 * the credentials are accepted.
	 */
	public static String totpPage(final boolean credentialsAccepted) {
		var codeSubmitState = "disabled";
		if (credentialsAccepted) {
			codeSubmitState = "";
		}
		return """
			<input type="text" name="userid" id="user-id">
			<input type="password" name="not-password" id="password">
			<form action="/mg-local/auth/totp/verify" method="post" id="form">
			  <input type="hidden" name="uid" id="hidden-userid">
			  <input type="hidden" name="otp" id="hidden-password">
			  <input type="submit" value="Logga in">
			</form>
			<input type="password" name="not-otp" id="token">
			<form action="/mg-local/auth/totp/verify/otp" method="post" id="otp-form">
			  <input type="hidden" name="token" id="hidden-otp">
			  <input type="submit" %s value="Skicka">
			</form>
			""".formatted(codeSubmitState);
	}

	/** Lifecare's own TSS login: an ASP.NET page that signs in only when the button's name is posted with the form. */
	public static String tssPage() {
		return """
			<form method="post" action="./AuthenticateTss.aspx?idpmethod=TSS&amp;state=s1" id="aspnetForm">
			  <input type="hidden" name="__VIEWSTATE" value="v+/=">
			  <input name="ctl00$MainContentPlaceHolder$UserNameTextBox" type="text">
			  <input name="ctl00$MainContentPlaceHolder$PasswordTextBox" type="password">
			  <select name="ctl00$MainContentPlaceHolder$DropDownListLoginType">
			    <option value="TSS">TSS-användare</option>
			  </select>
			  <input type="submit" name="ctl00$MainContentPlaceHolder$btnLogin" value="Logga in">
			</form>
			""";
	}

	public static ProfessionalWebProperties properties(final WireMockServer wireMock, final String username, final String password) {
		return new ProfessionalWebProperties(wireMock.baseUrl() + "/", "Domain", "Actor_Professional", "saml", "Sundsvall_Intra",
			username, password, SESSION_TTL, 1, 5, false, null, null);
	}

	/** A sign-in that hands the session these cookies instead of walking the flow. */
	public static ProfessionalWebSignIn signedInWith(final String cookieHeader) {
		final var signIn = mock(ProfessionalWebSignIn.class);
		doAnswer(invocation -> {
			invocation.<ProfessionalWebCookies>getArgument(0).absorbCookieHeader(cookieHeader);
			return null;
		}).when(signIn).signIn(any());
		return signIn;
	}

	public static ProfessionalWebHttp http() {
		return new ProfessionalWebHttp(new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build());
	}
}
