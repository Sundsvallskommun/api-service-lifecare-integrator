package se.sundsvall.lifecareintegrator.service.reminder;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import se.sundsvall.lifecareintegrator.service.reminder.ReminderBodyBuilder.ReminderTarget;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.CREATE_BODY;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.UPDATE_BODY;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.read;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.reminder.ReminderFixtures.tree;

class ReminderBodyBuilderTest {

	private static final ReminderTarget TARGET = new ReminderTarget(7083, "IFO.Insats", 2, "TEST", "Test Handläggare", 3, "Manuell bevakning insats");

	private static ChangeReminderRequest change(final String date, final String text, final int status) {
		return ChangeReminderRequest.create().withReminderDate(LocalDate.parse(date)).withText(text).withPriority(2).withStatus(status);
	}

	@Test
	void buildCreatedGivesTheCapturedBody() {
		final var blank = read(PROPOSAL, LifecareReminderProposal.class).reminderForAdd();
		final var request = CreateReminderRequest.create().withReminderDate(LocalDate.parse("2026-09-30")).withText("Kontrollera hyran").withPriority(2).withStatus(3);

		final var body = ReminderBodyBuilder.buildCreated(blank, TARGET, "199001122390", "Jeppson, Test", request);

		assertThat(toTree(body)).isEqualTo(tree(CREATE_BODY));
		assertThat(blank.objectId()).isNull();
	}

	@Test
	void buildChangedGivesTheCapturedBodyWithTheWebAppsEditorFields() {
		final var current = read(FOR_EDIT, LifecareReminderForEdit.class).reminder();

		final var body = ReminderBodyBuilder.buildChanged(current, change("2026-09-23", "Hejsdfdsf", 3), false, "Normal", "Ej påbörjad");

		assertThat(toTree(body)).isEqualTo(tree(UPDATE_BODY));
	}

	@Test
	void buildChangedMarksTheDateDirtyAndSetsTheCodeTexts() {
		final var current = read(FOR_EDIT, LifecareReminderForEdit.class).reminder();

		final var body = ReminderBodyBuilder.buildChanged(current, change("2026-10-01", "Hej", 2), true, "Normal", "Klar");

		assertThat(body.isDateDirty()).isTrue();
		assertThat(body.reminderDate()).isEqualTo("2026-10-01");
		assertThat(body.status()).isEqualTo(2);
		assertThat(body.statusText()).isEqualTo("Klar");
	}

	@Test
	void buildChangedKeepsTheEditorFieldsTheReminderCarries() {
		final var current = read(FOR_EDIT, LifecareReminderForEdit.class, json -> ((ObjectNode) json.get("reminder")).put("flowable", false).put("recurringDays", 7)).reminder();

		final var body = ReminderBodyBuilder.buildChanged(current, change("2026-09-23", "Hej", 3), false, "Normal", "Ej påbörjad");

		assertThat(body.flowable()).isFalse();
		assertThat(body.recurringDays()).isEqualTo(7);
		assertThat(body.isRecurring()).isFalse();
		assertThat(body.coCaseworkerId()).isEmpty();
	}
}
