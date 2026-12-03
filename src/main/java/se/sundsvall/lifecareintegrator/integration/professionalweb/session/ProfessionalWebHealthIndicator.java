package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;

/**
 * Reports whether a session is held, without calling Lifecare: a probe that signed in would send the password every few
 * seconds. No session is UNKNOWN, not DOWN, since sign-in waits for the first call.
 */
@Component("lifecareProfessionalWeb")
class ProfessionalWebHealthIndicator implements HealthIndicator {

	private final ProfessionalWebProperties properties;
	private final ProfessionalWebSession session;

	ProfessionalWebHealthIndicator(final ProfessionalWebProperties properties, final ProfessionalWebSession session) {
		this.properties = properties;
		this.session = session;
	}

	@Override
	public Health health() {
		if (!properties.isConfigured()) {
			return Health.unknown().withDetail("configured", false).build();
		}
		if (session.isEstablished()) {
			return Health.up().withDetail("session", "established").build();
		}
		return Health.unknown().withDetail("session", "none yet").build();
	}
}
