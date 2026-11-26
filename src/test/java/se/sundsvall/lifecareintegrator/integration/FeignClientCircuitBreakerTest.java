package se.sundsvall.lifecareintegrator.integration;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.elderlycare.ElderlyCareClient;
import se.sundsvall.lifecareintegrator.integration.employee.EmployeeClient;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareClient;
import se.sundsvall.lifecareintegrator.integration.party.PartyClient;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.aop.support.AopUtils.isAopProxy;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** The @CircuitBreaker annotations take effect only through the resilience4j aspect, which needs AspectJ. */
@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@ActiveProfiles("junit")
class FeignClientCircuitBreakerTest {

	@Autowired
	private ElderlyCareClient elderlyCareClient;

	@Autowired
	private EmployeeClient employeeClient;

	@Autowired
	private FamilyCareClient familyCareClient;

	@Autowired
	private PartyClient partyClient;

	@Autowired
	private ProfessionalWebClient professionalWebClient;

	@Autowired
	private CircuitBreakerRegistry circuitBreakerRegistry;

	@Test
	void everyFeignClientIsWrappedByTheCircuitBreakerAspect() {
		assertThat(isAopProxy(elderlyCareClient)).isTrue();
		assertThat(isAopProxy(employeeClient)).isTrue();
		assertThat(isAopProxy(familyCareClient)).isTrue();
		assertThat(isAopProxy(partyClient)).isTrue();
		assertThat(isAopProxy(professionalWebClient)).isTrue();
	}

	@Test
	void aFailedCallIsCountedByTheBreaker() {
		final var metrics = circuitBreakerRegistry.circuitBreaker("familycare").getMetrics();
		final var failedBefore = metrics.getNumberOfFailedCalls();

		// The junit profile points FamilyCare at a host that does not resolve
		assertThatThrownBy(() -> familyCareClient.getPerson("191212121212")).isInstanceOf(RuntimeException.class);

		assertThat(metrics.getNumberOfFailedCalls()).isEqualTo(failedBefore + 1);
	}
}
