package se.sundsvall.lifecareintegrator.integration.elderlycare;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import se.sundsvall.lifecareintegrator.Application;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/** A single decision EC does not know answers 404, which the client's dismiss404 turns into an empty Optional. */
@SpringBootTest(classes = Application.class)
@ActiveProfiles("junit")
class ElderlyCareClientTest {

	private static final WireMockServer WIRE_MOCK = new WireMockServer(options().dynamicPort());

	@Autowired
	private ElderlyCareClient elderlyCareClient;

	@DynamicPropertySource
	static void pointElderlyCareAtWireMock(final DynamicPropertyRegistry registry) {
		WIRE_MOCK.start();
		registry.add("integration.elderlycare.url", WIRE_MOCK::baseUrl);
	}

	@AfterAll
	static void stopWireMock() {
		WIRE_MOCK.stop();
	}

	@Test
	void aKnownSolDecisionIsPresent() {
		WIRE_MOCK.stubFor(get(urlPathEqualTo("/api/v1/sol_decisions/1")).willReturn(okJson("{\"Id\":1}")));

		assertThat(elderlyCareClient.getSolDecision("1")).hasValueSatisfying(decision -> assertThat(decision.getId()).isEqualTo(1));
	}

	@Test
	void anUnknownSolDecisionIsEmpty() {
		WIRE_MOCK.stubFor(get(urlPathEqualTo("/api/v1/sol_decisions/2")).willReturn(notFound()));

		assertThat(elderlyCareClient.getSolDecision("2")).isEmpty();
	}

	@Test
	void anUnknownLssDecisionIsEmpty() {
		WIRE_MOCK.stubFor(get(urlPathEqualTo("/api/v1/lss_decisions/3")).willReturn(notFound()));

		assertThat(elderlyCareClient.getLssDecision("3")).isEmpty();
	}
}
