package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import se.sundsvall.lifecareintegrator.Application;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = Application.class, properties = "integration.lifecare-professionalweb.test-decision-maker=test")
@ActiveProfiles("junit")
class ProfessionalWebDecisionPropertiesTest {

	private static final String PREFIX = "integration.lifecare-professionalweb";

	@Autowired
	private ProfessionalWebDecisionProperties boundProperties;

	@Test
	void testDecisionMakerIsBoundFromTheApplicationConfiguration() {
		assertThat(boundProperties.testDecisionMaker()).isEqualTo("test");
	}

	@Test
	void testDecisionMakerIsUnsetByDefault() {
		assertThat(new Binder(new MapConfigurationPropertySource(Map.of(PREFIX + ".url", "http://lifecare")))
			.bindOrCreate(PREFIX, ProfessionalWebDecisionProperties.class)
			.testDecisionMaker()).isNull();
	}
}
