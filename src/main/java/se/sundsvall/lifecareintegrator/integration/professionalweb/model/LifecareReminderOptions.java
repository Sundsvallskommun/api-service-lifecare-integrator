package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** The priorities, statuses and caseworkers a reminder can have, from Lifecare's proposal. */
public record LifecareReminderOptions(
	List<LifecareReminderCode> reminderPriorityTypes,
	List<LifecareReminderCode> reminderStatusTypes,
	List<LifecareReminderCaseworker> reminderCaseworkers) {
}
