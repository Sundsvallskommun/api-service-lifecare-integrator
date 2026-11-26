package se.sundsvall.lifecareintegrator.integration;

import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.aspectj.AbstractAspectJAdvice;
import org.springframework.aop.framework.Advised;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import se.sundsvall.dept44.exception.ClientProblem;
import se.sundsvall.dept44.exception.ServerProblem;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.integration.elderlycare.ElderlyCareClient;
import se.sundsvall.lifecareintegrator.integration.elderlycare.configuration.ElderlyCareConfiguration;
import se.sundsvall.lifecareintegrator.integration.employee.EmployeeClient;
import se.sundsvall.lifecareintegrator.integration.employee.configuration.EmployeeConfiguration;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareClient;
import se.sundsvall.lifecareintegrator.integration.familycare.configuration.FamilyCareConfiguration;
import se.sundsvall.lifecareintegrator.integration.party.PartyClient;
import se.sundsvall.lifecareintegrator.integration.party.configuration.PartyConfiguration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebClient;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebApi2Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** The @CircuitBreaker annotations take effect only through the resilience4j aspect, which needs AspectJ. */
@SpringBootTest(classes = Application.class)
@ActiveProfiles("junit")
@TestPropertySource(properties = "integration.familycare.url=http://localhost:1")
class FeignClientCircuitBreakerTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Autowired
	private FamilyCareClient familyCareClient;

	@Autowired
	private CircuitBreakerRegistry circuitBreakerRegistry;

	@ParameterizedTest
	@ValueSource(classes = {
		ElderlyCareClient.class, EmployeeClient.class, FamilyCareClient.class, PartyClient.class, ProfessionalWebClient.class
	})
	void everyFeignClientIsAdvisedByTheCircuitBreakerAspect(final Class<?> clientType) {
		final var client = applicationContext.getBean(clientType);

		assertThat(client).isInstanceOf(Advised.class);
		assertThat(Arrays.stream(((Advised) client).getAdvisors()))
			.anyMatch(advisor -> advisor.getAdvice() instanceof final AbstractAspectJAdvice advice && "circuitBreakerAspect".equals(advice.getAspectName()));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		ElderlyCareConfiguration.CLIENT_ID, EmployeeConfiguration.CLIENT_ID, FamilyCareConfiguration.CLIENT_ID, PartyConfiguration.CLIENT_ID,
		ProfessionalWebApi2Configuration.CLIENT_ID
	})
	void everyBreakerIgnoresClientProblemsButNotServerProblems(final String breakerName) {
		final var ignore = circuitBreakerRegistry.circuitBreaker(breakerName).getCircuitBreakerConfig().getIgnoreExceptionPredicate();

		assertThat(ignore.test(new ClientProblem(NOT_FOUND, "not found"))).isTrue();
		assertThat(ignore.test(new ServerProblem(BAD_GATEWAY, "bad gateway"))).isFalse();
	}

	@Test
	void aFailedCallIsCountedByTheBreaker() {
		final var breaker = circuitBreakerRegistry.circuitBreaker(FamilyCareConfiguration.CLIENT_ID);
		breaker.reset();

		assertThatThrownBy(() -> familyCareClient.getPerson("191212121212")).isInstanceOf(RetryableException.class);

		assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
	}
}
