package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * Lifecare's proposal for a new reminder on a service (Reminders/GetProposalForService).
 *
 * @param reminderTypeObjects what a reminder can be on, each with the objects of that type and their reminder types
 * @param reminderForAdd      the blank reminder Lifecare's web app fills in and sends to Reminders/CreateReminder
 */
public record LifecareReminderProposal(
	List<LifecareReminderObjectType> reminderTypeObjects,
	LifecareReminderOptions options,
	LifecareReminder reminderForAdd) {
}
