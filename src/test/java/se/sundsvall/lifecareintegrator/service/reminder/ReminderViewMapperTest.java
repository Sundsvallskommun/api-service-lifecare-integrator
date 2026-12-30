package se.sundsvall.lifecareintegrator.service.reminder;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.Reminder;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderChoice;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.LIST;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.read;

class ReminderViewMapperTest {

	@Test
	void toRemindersListsSoonestFirstWithoutThePersonnummer() {
		final var reminders = ReminderViewMapper.toReminders(read(LIST, LifecareReminderList.class));

		assertThat(reminders).extracting(Reminder::getId).containsExactly(40, 39);
		assertThat(reminders.getFirst()).isEqualTo(Reminder.create()
			.withId(40)
			.withDate(LocalDate.parse("2026-09-23"))
			.withStatus("Ej påbörjad")
			.withStatusCode(3)
			.withPriority("Normal")
			.withPriorityCode(2)
			.withType("Manuell bevakning insats")
			.withObjectType("IFO.Insats")
			.withText("Hej")
			.withCaseworker("Test Handläggare")
			.withCaseworkerId("TEST"));
		assertThat(reminders.get(1)).satisfies(reminder -> {
			assertThat(reminder.getType()).isEmpty();
			assertThat(reminder.getText()).isEmpty();
			assertThat(reminder.getObjectType()).isEmpty();
			assertThat(reminder.getCaseworker()).isEqualTo("TEST");
		});
		assertThat(reminders.toString()).doesNotContain("199001122390");
	}

	@Test
	void toRemindersPutsAReminderWithoutADateLast() {
		final var list = read(LIST, LifecareReminderList.class, json -> ((ObjectNode) json.get("reminders").get(1)).put("reminderDate", ""));

		assertThat(ReminderViewMapper.toReminders(list)).extracting(Reminder::getId, Reminder::getDate)
			.containsExactly(tuple(39, LocalDate.parse("2026-10-01")), tuple(40, null));
	}

	@Test
	void toRemindersOnAnAnswerWithoutReminders() {
		assertThat(ReminderViewMapper.toReminders(new LifecareReminderList(null))).isEmpty();
	}

	@Test
	void toReminderOptionsOffersTheActiveCodesAndProposesTheDefaults() {
		final var options = ReminderViewMapper.toReminderOptions(read(PROPOSAL, LifecareReminderProposal.class));

		assertThat(options.getPriorities()).extracting(ReminderChoice::getCode, ReminderChoice::getText)
			.containsExactly(tuple(1, "Hög"), tuple(2, "Normal"));
		assertThat(options.getStatuses()).extracting(ReminderChoice::getCode).containsExactly(2, 3);
		assertThat(options.getDefaultPriority()).isEqualTo(2);
		assertThat(options.getDefaultStatus()).isEqualTo(3);
	}

	@Test
	void toReminderOptionsOnAProposalWithoutOptionsOrBlank() {
		final var options = ReminderViewMapper.toReminderOptions(new LifecareReminderProposal(List.of(), null, null));

		assertThat(options.getPriorities()).isEmpty();
		assertThat(options.getStatuses()).isEmpty();
		assertThat(options.getDefaultPriority()).isNull();
		assertThat(options.getDefaultStatus()).isNull();
	}
}
