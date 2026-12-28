package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Covers what {@link ProfessionalWebProperties#baseUrl()} accepts and rejects, since S8786 replaced the trailing-slash
 * regex with a plain loop: a host with no trailing slash, one trailing slash, several trailing slashes, and a slash
 * that is not trailing should all behave the same as before.
 */
class ProfessionalWebPropertiesTest {

	private static final String PREFIX = "integration.lifecare-professionalweb";

	@Test
	void baseUrlKeepsAHostWithNoTrailingSlash() {
		final var properties = properties("https://lifecare.sundsvall.se");

		assertThat(properties.baseUrl()).isEqualTo("https://lifecare.sundsvall.se");
	}

	@Test
	void baseUrlStripsOneTrailingSlash() {
		final var properties = properties("https://lifecare.sundsvall.se/");

		assertThat(properties.baseUrl()).isEqualTo("https://lifecare.sundsvall.se");
	}

	@Test
	void baseUrlStripsSeveralTrailingSlashes() {
		final var properties = properties("https://lifecare.sundsvall.se///");

		assertThat(properties.baseUrl()).isEqualTo("https://lifecare.sundsvall.se");
	}

	@Test
	void baseUrlKeepsASlashThatIsNotTrailing() {
		final var properties = properties("https://lifecare.sundsvall.se/WE.Flow.Html");

		assertThat(properties.baseUrl()).isEqualTo("https://lifecare.sundsvall.se/WE.Flow.Html");
	}

	@Test
	void baseUrlIsEmptyWhenUnconfigured() {
		final var properties = properties(null);

		assertThat(properties.baseUrl()).isEmpty();
	}

	@Test
	void toStringLeavesTheSecretsOut() {
		final var properties = new ProfessionalWebProperties("https://lifecare.sundsvall.se", "Domain", "Actor_Professional", "saml", null, "user",
			"the-password", Duration.ofMinutes(20), 10, 30, "LEGACY-TOKEN=the-cookie", true, "THESECRET", "TEST");

		assertThat(properties.toString())
			.contains("url=https://lifecare.sundsvall.se", "username=user", "twoFactorEnabled=true", "password=***", "sessionCookie=***", "totpSecret=***", "testDecisionMaker=TEST")
			.doesNotContain("the-password", "the-cookie", "THESECRET");
	}

	@Test
	void testDecisionMakerIsBoundAndUnsetByDefault() {
		assertThat(bind(Map.of(PREFIX + ".url", "http://lifecare", PREFIX + ".test-decision-maker", "test")).testDecisionMaker()).isEqualTo("test");
		assertThat(bind(Map.of(PREFIX + ".url", "http://lifecare")).testDecisionMaker()).isNull();
	}

	private static ProfessionalWebProperties bind(final Map<String, String> values) {
		return new Binder(new MapConfigurationPropertySource(values)).bindOrCreate(PREFIX, ProfessionalWebProperties.class);
	}

	private static ProfessionalWebProperties properties(final String url) {
		return new ProfessionalWebProperties(url, null, "Actor_Professional", "saml", null, null, null, Duration.ofMinutes(20), 10, 30, null, false, null, null);
	}
}
