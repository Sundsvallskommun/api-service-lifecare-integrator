package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * An object a reminder can be on.
 *
 * @param key the object's id, as the blank reminder's mainObjectId names it
 */
public record LifecareReminderAssociation(
	String key,
	String caseworkerId,
	List<LifecareReminderType> reminderTypes) {
}
