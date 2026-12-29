package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A reminder as Lifecare hands it out, the blank one of a proposal or one for edit, and as Reminders/CreateReminder and
 * Reminders/UpdateReminder take it back. The editor's fields, flowable to isDateDirty, are set only on an update, and
 * sent without them otherwise.
 *
 * @param objectId a number on a new reminder, as Lifecare's web app sends it, and a string on one handed out for edit
 * @param other    Lifecare's fields this model does not type, sent back unchanged because Lifecare's CreateReminder and
 *                 UpdateReminder overwrite the whole object
 */
public record LifecareReminder(
	Integer reminderId,
	Integer objectType,
	String objectTypeName,
	Object objectId,
	Integer mainObjectType,
	String mainObjectId,
	String personId,
	String personName,
	String caseworkerId,
	String caseworkerName,
	String reminderDate,
	Integer status,
	String statusText,
	Integer priority,
	String priorityText,
	Integer type,
	String typeText,
	String text,
	@JsonInclude(NON_NULL) Boolean flowable,
	@JsonInclude(NON_NULL) @JsonProperty("isRecurring") Boolean isRecurring,
	@JsonInclude(NON_NULL) Integer recurringDays,
	@JsonInclude(NON_NULL) String coCaseworkerId,
	@JsonInclude(NON_NULL) @JsonProperty("isDateDirty") Boolean isDateDirty,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
