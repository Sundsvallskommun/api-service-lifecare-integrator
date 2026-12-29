package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.time.Clock;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

/** Stands in for the sign-in flow in the integration tests, so no test has to stub the identity provider. */
@Primary
@Component
class IntegrationTestSignIn extends ProfessionalWebSignIn {

	IntegrationTestSignIn(final ProfessionalWebProperties properties, final ProfessionalWebHttp http, final Clock clock) {
		super(properties, http, clock);
	}

	@Override
	public void signIn(final ProfessionalWebCookies cookies) {
		cookies.absorbCookieHeader("ASP.NET_SessionId=it-session; LEGACY-TOKEN=it-legacy-token");
	}
}
