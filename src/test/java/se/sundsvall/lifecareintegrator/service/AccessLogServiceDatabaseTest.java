package se.sundsvall.lifecareintegrator.service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogUserParameters;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.service.AccessLogService.REFERENCE_HEADER;

/**
 * The rules that only hold against a real database and the real circuit breakers: the rows of one read are written
 * all or none, and a failing read of the log does not stop the Lifecare reads it logs.
 */
@SpringBootTest(classes = Application.class)
@ActiveProfiles("junit")
class AccessLogServiceDatabaseTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final AccessedObject PERSON = AccessedObjectMapper.toPersonObject(PARTY_ID, PARTY_ID, null);

	@Autowired
	private AccessLogService accessLogService;

	@Autowired
	private AccessLogRepository repository;

	@Autowired
	private CircuitBreakerRegistry circuitBreakerRegistry;

	@BeforeEach
	void setCaller() {
		repository.deleteAll();
		final var request = new MockHttpServletRequest();
		request.addHeader(REFERENCE_HEADER, "ERRAND-42");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		CallingSystem.set("caremanagement");
		Identifier.set(Identifier.parse("joe01doe; type=adAccount"));
	}

	@AfterEach
	void resetBreakersTableAndRequest() {
		circuitBreakerRegistry.circuitBreaker("accessLogRepository").reset();
		circuitBreakerRegistry.circuitBreaker("accessLogReadRepository").reset();
		repository.deleteAll();
		Identifier.remove();
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void aReadWithARowTheLogCannotKeepWritesNone() {
		final var tooLong = new AccessedObject(FAMILY_CARE, CONTACT, "c".repeat(256), PARTY_ID, null, null);
		final var objects = List.of(PERSON, tooLong);

		assertThatThrownBy(() -> accessLogService.logReads(MUNICIPALITY_ID, objects))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", SERVICE_UNAVAILABLE);
		assertThat(repository.count()).isZero();
		assertThat(circuitBreakerRegistry.circuitBreaker("accessLogRepository").getMetrics().getNumberOfFailedCalls()).isZero();
	}

	@Test
	void anOpenWriteBreakerWithholdsTheRead() {
		circuitBreakerRegistry.circuitBreaker("accessLogRepository").transitionToForcedOpenState();
		final var objects = List.of(PERSON);

		assertThatThrownBy(() -> accessLogService.logReads(MUNICIPALITY_ID, objects))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", SERVICE_UNAVAILABLE);
	}

	@Test
	void anOpenWriteBreakerLetsTheWriteStandWithoutARow() {
		circuitBreakerRegistry.circuitBreaker("accessLogRepository").transitionToForcedOpenState();

		accessLogService.logWrite(MUNICIPALITY_ID, UPDATE, PERSON);

		circuitBreakerRegistry.circuitBreaker("accessLogRepository").reset();
		assertThat(repository.count()).isZero();
	}

	@Test
	void anOpenReadBreakerLeavesTheLoggingAlone() {
		circuitBreakerRegistry.circuitBreaker("accessLogReadRepository").transitionToForcedOpenState();
		final var parameters = AccessLogUserParameters.create().withUser("joe01doe");

		assertThatThrownBy(() -> accessLogService.getByUser(MUNICIPALITY_ID, parameters)).isInstanceOf(CallNotPermittedException.class);

		accessLogService.logReads(MUNICIPALITY_ID, List.of(PERSON));
		assertThat(repository.count()).isOne();
	}
}
