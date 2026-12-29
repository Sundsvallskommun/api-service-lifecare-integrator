package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** A service's reminders, as Reminders/ListRemindersByServiceId answers them. */
public record LifecareReminderList(List<LifecareListedReminder> reminders) {
}
