package se.sundsvall.lifecareintegrator.service.reminder;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.util.StringUtils;
import se.sundsvall.lifecareintegrator.api.model.familycare.Reminder;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderChoice;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderOptions;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderCode;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderOptions;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;

import static java.util.Comparator.nullsLast;

/** Maps Lifecare's reminder answers onto the service's models, without the personnummer Lifecare puts on a reminder. */
final class ReminderViewMapper {

	private ReminderViewMapper() {}

	/** The reminders soonest first, those without a date last. */
	static List<Reminder> toReminders(final LifecareReminderList list) {
		return orEmpty(list.reminders()).stream()
			.map(ReminderViewMapper::toReminder)
			.sorted(Comparator.comparing(Reminder::getDate, nullsLast(Comparator.naturalOrder())))
			.toList();
	}

	private static Reminder toReminder(final LifecareListedReminder reminder) {
		return Reminder.create()
			.withId(reminder.reminderId())
			.withDate(toLocalDate(reminder.reminderDate()))
			.withStatus(toText(reminder.statusText()))
			.withStatusCode(reminder.status())
			.withPriority(toText(reminder.priorityText()))
			.withPriorityCode(reminder.priority())
			.withType(toText(reminder.typeText()))
			.withObjectType(toText(reminder.objectTypeName()))
			.withText(toText(reminder.text()))
			.withCaseworker(Optional.ofNullable(reminder.caseworkerName())
				.or(() -> Optional.ofNullable(reminder.caseworkerId()))
				.orElse(""))
			.withCaseworkerId(toText(reminder.caseworkerId()));
	}

	/** The active priorities and statuses, and the ones Lifecare proposes for a new reminder. */
	static ReminderOptions toReminderOptions(final LifecareReminderProposal proposal) {
		final var options = Optional.ofNullable(proposal.options());
		final var blank = Optional.ofNullable(proposal.reminderForAdd());
		return ReminderOptions.create()
			.withPriorities(toChoices(options.map(LifecareReminderOptions::reminderPriorityTypes).orElse(null)))
			.withStatuses(toChoices(options.map(LifecareReminderOptions::reminderStatusTypes).orElse(null)))
			.withDefaultPriority(blank.map(LifecareReminder::priority).orElse(null))
			.withDefaultStatus(blank.map(LifecareReminder::status).orElse(null));
	}

	private static List<ReminderChoice> toChoices(final List<LifecareReminderCode> codes) {
		return orEmpty(codes).stream()
			.filter(code -> Boolean.TRUE.equals(code.isActive()))
			.map(code -> ReminderChoice.create()
				.withCode(code.code())
				.withText(code.text()))
			.toList();
	}

	static <T> List<T> orEmpty(final List<T> list) {
		return Optional.ofNullable(list).orElse(List.of());
	}

	private static String toText(final String text) {
		return Optional.ofNullable(text).orElse("");
	}

	private static LocalDate toLocalDate(final String date) {
		return Optional.ofNullable(date)
			.filter(StringUtils::hasText)
			.map(LocalDate::parse)
			.orElse(null);
	}
}
