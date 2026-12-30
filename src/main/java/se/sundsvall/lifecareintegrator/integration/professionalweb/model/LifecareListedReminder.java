package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/**
 * A reminder in the answer of Reminders/ListRemindersByServiceIdAndCaseworkerIds/. The personnummer Lifecare puts on it
 * is not read.
 */
public record LifecareListedReminder(
	Integer reminderId,
	String reminderDate,
	Integer status,
	String statusText,
	Integer priority,
	String priorityText,
	String typeText,
	String objectTypeName,
	String text,
	String caseworkerId,
	String caseworkerName) {
}
