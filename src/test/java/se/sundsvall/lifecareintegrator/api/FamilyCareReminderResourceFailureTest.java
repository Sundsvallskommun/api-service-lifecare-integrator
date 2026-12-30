package se.sundsvall.lifecareintegrator.api;

import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareReminderResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String REMINDERS_PATH = "/{municipalityId}/family-care/services/{serviceId}/reminders";
	private static final String REMINDER_PATH = REMINDERS_PATH + "/{reminderId}";

	@MockitoBean
	private FamilyCareReminderService reminderServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(reminderServiceMock);
	}

	@Test
	void createReminderWithEmptyRequest() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(REMINDERS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(CreateReminderRequest.create())
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("partyId", "must not be null"),
				tuple("partyId", "not a valid UUID"),
				tuple("priority", "must not be null"),
				tuple("reminderDate", "must not be null"),
				tuple("status", "must not be null"),
				tuple("text", "must not be blank"));
	}

	@Test
	void createReminderWithInvalidPartyIdAndTooLongText() {
		final var request = Map.of("partyId", "not-a-uuid", "reminderDate", "2026-09-30", "text", "a".repeat(4001), "priority", 2, "status", 3);

		final var response = webTestClient.post()
			.uri(builder -> builder.path(REMINDERS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("partyId", "not a valid UUID"),
				tuple("text", "size must be between 0 and 4000"));
	}

	@Test
	void createReminderWithoutBody() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(REMINDERS_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.contentType(APPLICATION_JSON)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
	}

	@Test
	void changeReminderWithEmptyRequest() {
		final var response = webTestClient.put()
			.uri(builder -> builder.path(REMINDER_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24, "reminderId", 40)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(ChangeReminderRequest.create())
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("priority", "must not be null"),
				tuple("reminderDate", "must not be null"),
				tuple("status", "must not be null"),
				tuple("text", "must not be blank"));
	}

	@Test
	void removeReminderWithInvalidReminderId() {
		final var response = webTestClient.delete()
			.uri(builder -> builder.path(REMINDER_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24, "reminderId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("removeReminder.reminderId", "must be greater than 0"));
	}

	@Test
	void getRemindersWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(REMINDERS_PATH).build(Map.of("municipalityId", "666", "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getReminders.municipalityId", "not a valid municipality ID"));
	}

	@Test
	void getReminderOptionsWithInvalidServiceId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(REMINDERS_PATH + "/options").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getReminderOptions.serviceId", "must be greater than 0"));
	}
}
