package se.sundsvall.lifecareintegrator.service.reminder;

import generated.se.sundsvall.familycare.PersonBasedPersonDTO;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.Reminder;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.configuration.ClockConfiguration.STOCKHOLM;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.DELETE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.REMINDER_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.NOT_ON_SERVICE;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.NO_CASEWORKER;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.NO_MANUAL_REMINDER;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.NO_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.NO_REMINDER_FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.PAST_DATE;
import static se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService.UNKNOWN_CODE;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.CREATE_BODY;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.LIST;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.UPDATE_BODY;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.read;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.tree;

@ExtendWith(MockitoExtension.class)
class FamilyCareReminderServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 2;
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_NUMBER = "199001122390";

	/** Today is pinned so the dates below stay in the future however long the tests live. */
	private static final Clock TODAY = Clock.fixed(LocalDateTime.of(2026, Month.SEPTEMBER, 23, 0, 30).atZone(STOCKHOLM).toInstant(), STOCKHOLM);

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private FamilyCareIntegration familyCareIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<LifecareReminder> bodyCaptor;

	private FamilyCareReminderService service;

	@BeforeEach
	void setUp() {
		service = new FamilyCareReminderService(integrationMock, partyIntegrationMock, familyCareIntegrationMock, accessLogServiceMock, TODAY);
	}

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(integrationMock, partyIntegrationMock, familyCareIntegrationMock, accessLogServiceMock);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	private static AccessedObject createdReminderObject(final String reminderId) {
		return new AccessedObject(FAMILY_CARE, REMINDER, reminderId, PARTY_ID, "2", null);
	}

	private static AccessedObject reminderObject(final String reminderId) {
		return new AccessedObject(FAMILY_CARE, REMINDER, reminderId, null, "2", null);
	}

	private static CreateReminderRequest createRequest(final String date) {
		return CreateReminderRequest.create().withPartyId(PARTY_ID).withReminderDate(LocalDate.parse(date)).withText("Kontrollera hyran").withPriority(2).withStatus(3);
	}

	private static ChangeReminderRequest changeRequest(final String date) {
		return ChangeReminderRequest.create().withReminderDate(LocalDate.parse(date)).withText("Hejsdfdsf").withPriority(2).withStatus(3);
	}

	private void givenProposal() {
		when(integrationMock.getReminderProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSAL, LifecareReminderProposal.class)));
	}

	private void givenProposal(final Consumer<ObjectNode> change) {
		when(integrationMock.getReminderProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSAL, LifecareReminderProposal.class, change)));
	}

	private void givenList() {
		when(integrationMock.getRemindersForService(SERVICE_ID)).thenReturn(Optional.of(read(LIST, LifecareReminderList.class)));
	}

	/** The service's list before the create, then with reminder 41 added. */
	private void givenListGainingReminder41() {
		when(integrationMock.getRemindersForService(SERVICE_ID)).thenReturn(
			Optional.of(read(LIST, LifecareReminderList.class)),
			Optional.of(read(LIST, LifecareReminderList.class, json -> ((ArrayNode) json.get("reminders")).addObject().put("reminderId", 41))));
	}

	private void givenPerson() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPerson(PERSON_NUMBER)).thenReturn(Optional.of(new PersonBasedPersonDTO().name("Jeppson, Test")));
	}

	@Test
	void getRemindersAnswersTheRemindersAndLogsEachRead() {
		givenList();

		final var reminders = service.getReminders(MUNICIPALITY_ID, SERVICE_ID).getReminders();

		assertThat(reminders).extracting(Reminder::getId).containsExactly(40, 39);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(reminderObject("39"), reminderObject("40")));
	}

	@Test
	void getRemindersOnAnEmptyAnswerLogsNothing() {
		when(integrationMock.getRemindersForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertThat(service.getReminders(MUNICIPALITY_ID, SERVICE_ID).getReminders()).isEmpty();
		verify(integrationMock).getRemindersForService(SERVICE_ID);
	}

	@Test
	void getReminderOptionsAnswersTheOptionsAndLogsTheProposalRead() {
		givenProposal();

		final var options = service.getReminderOptions(MUNICIPALITY_ID, SERVICE_ID);

		assertThat(options.getDefaultPriority()).isEqualTo(2);
		assertThat(options.getPriorities()).hasSize(2);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "2", null, "2", REMINDER_PROPOSAL)));
	}

	@Test
	void getReminderOptionsWithoutAProposal() {
		when(integrationMock.getReminderProposalForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getReminderOptions(MUNICIPALITY_ID, SERVICE_ID)), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderPutsItOnTheServiceForThePersonAndAnswersTheNewId() {
		givenProposal();
		givenPerson();
		givenListGainingReminder41();

		assertThat(service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))).contains(CreateResponse.create().withId(41));

		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(integrationMock).createReminder(bodyCaptor.capture());
		verify(integrationMock, times(2)).getRemindersForService(SERVICE_ID);
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(tree(CREATE_BODY));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, createdReminderObject("41"));
	}

	@Test
	void createReminderTakesTodayAndAPersonFamilyCareDoesNotHave() {
		givenProposal();
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPerson(PERSON_NUMBER)).thenReturn(Optional.empty());
		givenListGainingReminder41();

		service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-23"));

		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(integrationMock).createReminder(bodyCaptor.capture());
		verify(integrationMock, times(2)).getRemindersForService(SERVICE_ID);
		assertThat(bodyCaptor.getValue().personName()).isEmpty();
		assertThat(bodyCaptor.getValue().reminderDate()).isEqualTo("2026-09-23");
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, createdReminderObject("41"));
	}

	@Test
	void createReminderTakesTheCaseworkerIdWhenLifecareGivesNoName() {
		givenProposal(json -> ((ObjectNode) json.get("options")).putArray("reminderCaseworkers"));
		givenPerson();
		givenListGainingReminder41();

		service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"));

		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(integrationMock).createReminder(bodyCaptor.capture());
		verify(integrationMock, times(2)).getRemindersForService(SERVICE_ID);
		assertThat(bodyCaptor.getValue().caseworkerName()).isEqualTo("TEST");
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, createdReminderObject("41"));
	}

	@Test
	void createReminderPassesLifecaresRefusalOn() {
		givenProposal();
		givenPerson();
		givenList();
		final var refusal = Problem.valueOf(UNPROCESSABLE_CONTENT, "Bevakningsdatum saknas");
		doThrow(refusal).when(integrationMock).createReminder(any(LifecareReminder.class));

		assertThat(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30")))).isSameAs(refusal);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).createReminder(any(LifecareReminder.class));
	}

	@Test
	void createReminderWithoutOneNewReminderOnTheServiceAnswersNoId() {
		givenProposal();
		givenPerson();
		givenList();

		assertThat(service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))).isEmpty();
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(integrationMock).createReminder(any(LifecareReminder.class));
		verify(integrationMock, times(2)).getRemindersForService(SERVICE_ID);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, createdReminderObject(null));
	}

	@Test
	void createReminderRefusesADateInThePast() {
		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-22"))), UNPROCESSABLE_CONTENT, PAST_DATE);
	}

	@Test
	void createReminderWithoutAProposal() {
		when(integrationMock.getReminderProposalForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderOnAProposalWithoutABlankReminder() {
		givenProposal(json -> json.remove("reminderForAdd"));

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), BAD_GATEWAY, NO_PROPOSAL);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesAServiceWithoutACaseworker() {
		givenProposal(json -> ((ObjectNode) json.get("reminderTypeObjects").get(1).get("associations").get(0)).put("caseworkerId", ""));

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), UNPROCESSABLE_CONTENT, NO_CASEWORKER);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesWhenLifecareOffersNoServiceObjectType() {
		givenProposal(json -> ((ObjectNode) json.get("reminderTypeObjects").get(1)).put("text", "IFO.Beslut"));

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesWhenTheServiceIsNotAmongTheAssociations() {
		givenProposal(json -> ((ObjectNode) json.get("reminderForAdd")).put("mainObjectId", "99"));

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesWhenTheManualTypeIsInactive() {
		givenProposal(json -> ((ObjectNode) json.get("reminderTypeObjects").get(1).get("associations").get(0).get("reminderTypes").get(0)).put("isActive", false));

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30"))), UNPROCESSABLE_CONTENT, NO_MANUAL_REMINDER);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesAnInactivePriority() {
		givenProposal();

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30").withPriority(5))), UNPROCESSABLE_CONTENT, UNKNOWN_CODE);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void createReminderRefusesAnUnknownStatus() {
		givenProposal();

		assertProblem(catchThrowable(() -> service.createReminder(MUNICIPALITY_ID, SERVICE_ID, createRequest("2026-09-30").withStatus(9))), UNPROCESSABLE_CONTENT, UNKNOWN_CODE);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void changeReminderSavesTheChangeAndLogsTheUpdate() {
		givenList();
		when(integrationMock.getReminderForEdit(40)).thenReturn(Optional.of(read(FOR_EDIT, LifecareReminderForEdit.class)));
		givenProposal();

		service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 40, changeRequest("2026-09-23"));

		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).getReminderForEdit(40);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(integrationMock).updateReminder(bodyCaptor.capture());
		assertThat(toTree(bodyCaptor.getValue())).isEqualTo(tree(UPDATE_BODY));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, reminderObject("40"));
	}

	@Test
	void changeReminderMarksAnOverdueReminderDoneWithoutTouchingItsDate() {
		givenList();
		when(integrationMock.getReminderForEdit(40))
			.thenReturn(Optional.of(read(FOR_EDIT, LifecareReminderForEdit.class, json -> ((ObjectNode) json.get("reminder")).put("reminderDate", "2026-09-01"))));
		givenProposal();

		service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 40, changeRequest("2026-09-01").withStatus(2));

		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).getReminderForEdit(40);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
		verify(integrationMock).updateReminder(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().statusText()).isEqualTo("Klar");
		assertThat(bodyCaptor.getValue().isDateDirty()).isFalse();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, reminderObject("40"));
	}

	@Test
	void changeReminderRefusesMovingTheDateIntoThePast() {
		givenList();
		when(integrationMock.getReminderForEdit(40)).thenReturn(Optional.of(read(FOR_EDIT, LifecareReminderForEdit.class)));

		assertProblem(catchThrowable(() -> service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 40, changeRequest("2026-09-01"))), UNPROCESSABLE_CONTENT, PAST_DATE);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).getReminderForEdit(40);
	}

	@Test
	void changeReminderRefusesAnInactivePriority() {
		givenList();
		when(integrationMock.getReminderForEdit(40)).thenReturn(Optional.of(read(FOR_EDIT, LifecareReminderForEdit.class)));
		givenProposal();

		assertProblem(catchThrowable(() -> service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 40, changeRequest("2026-09-23").withPriority(5))), UNPROCESSABLE_CONTENT,
			UNKNOWN_CODE);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).getReminderForEdit(40);
		verify(integrationMock).getReminderProposalForService(SERVICE_ID);
	}

	@Test
	void changeReminderAnsweredWithoutTheReminder() {
		givenList();
		when(integrationMock.getReminderForEdit(40)).thenReturn(Optional.of(new LifecareReminderForEdit(null)));

		assertProblem(catchThrowable(() -> service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 40, changeRequest("2026-09-23"))), BAD_GATEWAY,
			NO_REMINDER_FOR_EDIT.formatted(40));
		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).getReminderForEdit(40);
	}

	@Test
	void changeReminderRefusesAReminderNotOnTheService() {
		givenList();

		assertProblem(catchThrowable(() -> service.changeReminder(MUNICIPALITY_ID, SERVICE_ID, 99, changeRequest("2026-09-30"))), NOT_FOUND, NOT_ON_SERVICE);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
	}

	@Test
	void removeReminderRemovesItAndLogsTheDelete() {
		givenList();

		service.removeReminder(MUNICIPALITY_ID, SERVICE_ID, 40);

		verify(integrationMock).getRemindersForService(SERVICE_ID);
		verify(integrationMock).removeReminder(40);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, DELETE, reminderObject("40"));
	}

	@Test
	void removeReminderRefusesAReminderOnAServiceWithoutReminders() {
		when(integrationMock.getRemindersForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.removeReminder(MUNICIPALITY_ID, SERVICE_ID, 40)), NOT_FOUND, NOT_ON_SERVICE);
		verify(integrationMock).getRemindersForService(SERVICE_ID);
	}
}
