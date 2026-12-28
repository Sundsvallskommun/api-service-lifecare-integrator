package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Who a decision saved through the family care operations names as its decision maker. Unset, the caller's user.
 */
@ConfigurationProperties("integration.lifecare-professionalweb")
public record ProfessionalWebDecisionProperties(String testDecisionMaker) {
}
