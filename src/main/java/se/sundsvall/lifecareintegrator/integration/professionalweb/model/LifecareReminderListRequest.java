package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * What Reminders/ListRemindersByServiceIdAndCaseworkerIds/ takes: the service, and the caseworkers whose reminders to
 * list, every caseworker's when empty.
 */
public record LifecareReminderListRequest(
	@JsonProperty("Id") long id,
	@JsonProperty("CaseworkerIds") List<String> caseworkerIds) {

	public static LifecareReminderListRequest toEveryCaseworkersReminders(final long serviceId) {
		return new LifecareReminderListRequest(serviceId, List.of());
	}
}
