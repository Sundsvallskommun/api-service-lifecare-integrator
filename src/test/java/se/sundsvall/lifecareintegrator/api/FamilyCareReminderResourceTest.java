package se.sundsvall.lifecareintegrator.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.Reminder;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderChoice;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.RemindersResponse;
import se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareReminderResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 24;
	private static final long REMINDER_ID = 40;
	private static final String REMINDERS_PATH = "/{municipalityId}/family-care/services/{serviceId}/reminders";
	private static final String REMINDER_PATH = REMINDERS_PATH + "/{reminderId}";
	private static final Map<String, Object> PATH_VARIABLES = Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID);
	private static final Map<String, Object> REMINDER_PATH_VARIABLES = Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID, "reminderId", REMINDER_ID);

	@MockitoBean
	private FamilyCareReminderService reminderServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(reminderServiceMock);
	}

	@Test
	void getReminders() {
		// Mock
		final var reminders = RemindersResponse.create().withReminders(List.of(Reminder.create().withId(40).withDate(LocalDate.parse("2026-09-23")).withStatus("Ej påbörjad")));
		when(reminderServiceMock.getReminders(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(reminders);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(REMINDERS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(RemindersResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(reminders);
		verify(reminderServiceMock).getReminders(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void getReminderOptions() {
		// Mock
		final var options = ReminderOptions.create()
			.withPriorities(List.of(ReminderChoice.create().withCode(2).withText("Normal")))
			.withStatuses(List.of(ReminderChoice.create().withCode(3).withText("Ej påbörjad")))
			.withDefaultPriority(2)
			.withDefaultStatus(3);
		when(reminderServiceMock.getReminderOptions(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(options);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(REMINDERS_PATH + "/options").build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(ReminderOptions.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(options);
		verify(reminderServiceMock).getReminderOptions(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void createReminderAnsweredWithoutAnId() {
		// Mock
		final var request = CreateReminderRequest.create()
			.withPartyId("81471222-5798-11e9-ae24-57fa13b361e1")
			.withReminderDate(LocalDate.parse("2026-09-30"))
			.withText("Kontrollera hyran")
			.withPriority(2)
			.withStatus(3);
		when(reminderServiceMock.createReminder(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(Optional.empty());

		// Call
		webTestClient.post()
			.uri(builder -> builder.path(REMINDERS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/reminders")
			.expectBody().isEmpty();

		// Verification
		verify(reminderServiceMock).createReminder(MUNICIPALITY_ID, SERVICE_ID, request);
	}

	@Test
	void createReminder() {
		// Mock
		final var request = CreateReminderRequest.create()
			.withPartyId("81471222-5798-11e9-ae24-57fa13b361e1")
			.withReminderDate(LocalDate.parse("2026-09-30"))
			.withText("Kontrollera hyran")
			.withPriority(2)
			.withStatus(3);
		when(reminderServiceMock.createReminder(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(Optional.of(CreateResponse.create().withId(41)));

		// Call
		final var result = webTestClient.post()
			.uri(builder -> builder.path(REMINDERS_PATH).build(PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/reminders")
			.expectBody(CreateResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CreateResponse.create().withId(41));
		verify(reminderServiceMock).createReminder(MUNICIPALITY_ID, SERVICE_ID, request);
	}

	@Test
	void changeReminder() {
		// Mock
		final var request = ChangeReminderRequest.create()
			.withReminderDate(LocalDate.parse("2026-09-30"))
			.withText("Kontrollera hyran")
			.withPriority(2)
			.withStatus(2);

		// Call
		webTestClient.put()
			.uri(builder -> builder.path(REMINDER_PATH).build(REMINDER_PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		// Verification
		verify(reminderServiceMock).changeReminder(MUNICIPALITY_ID, SERVICE_ID, REMINDER_ID, request);
	}

	@Test
	void removeReminder() {
		// Call
		webTestClient.delete()
			.uri(builder -> builder.path(REMINDER_PATH).build(REMINDER_PATH_VARIABLES))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		// Verification
		verify(reminderServiceMock).removeReminder(MUNICIPALITY_ID, SERVICE_ID, REMINDER_ID);
	}
}
