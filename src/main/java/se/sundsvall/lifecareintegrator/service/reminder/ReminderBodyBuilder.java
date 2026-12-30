package se.sundsvall.lifecareintegrator.service.reminder;

import java.util.Optional;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;

/**
 * Builds the bodies Lifecare's Reminders/CreateReminder and Reminders/UpdateReminder take, the way Lifecare's web app
 * does: the reminder Lifecare handed out with the caseworker's choices set, so nothing Lifecare's editor sends is lost.
 */
final class ReminderBodyBuilder {

	private ReminderBodyBuilder() {}

	/**
	 * What a new reminder is on and who it is for, resolved from Lifecare's proposal.
	 *
	 * @param objectType     the object type's id, such as 7083 for IFO.Insats
	 * @param objectId       the service's id
	 * @param caseworkerName the caseworker's name, their id when Lifecare gives no name
	 * @param type           the reminder type's id
	 */
	record ReminderTarget(int objectType, String objectTypeName, int objectId, String caseworkerId, String caseworkerName, int type, String typeText) {
	}

	/** The proposal's blank reminder, filled in. The priority's and status's texts stay as the blank has them. */
	static LifecareReminder buildCreated(final LifecareReminder blank, final ReminderTarget target, final String personId, final String personName,
		final CreateReminderRequest request) {
		return new LifecareReminder(blank.reminderId(), target.objectType(), target.objectTypeName(), target.objectId(), blank.mainObjectType(), blank.mainObjectId(),
			personId, personName, target.caseworkerId(), target.caseworkerName(), request.getReminderDate().toString(), request.getStatus(), blank.statusText(),
			request.getPriority(), blank.priorityText(), target.type(), target.typeText(), request.getText(), blank.flowable(), blank.isRecurring(), blank.recurringDays(),
			blank.coCaseworkerId(), blank.isDateDirty(), blank.other());
	}

	/**
	 * The reminder as its editor opened it, with the change and the editor's fields Lifecare's web app adds, taken from the
	 * reminder when it carries them. Who it is for is left as it is.
	 */
	static LifecareReminder buildChanged(final LifecareReminder current, final ChangeReminderRequest request, final boolean dateChanged,
		final String priorityText, final String statusText) {
		return new LifecareReminder(current.reminderId(), current.objectType(), current.objectTypeName(), current.objectId(), current.mainObjectType(),
			current.mainObjectId(), current.personId(), current.personName(), current.caseworkerId(), current.caseworkerName(), request.getReminderDate().toString(),
			request.getStatus(), statusText, request.getPriority(), priorityText, current.type(), current.typeText(), request.getText(),
			Optional.ofNullable(current.flowable()).orElse(true),
			Optional.ofNullable(current.isRecurring()).orElse(false),
			Optional.ofNullable(current.recurringDays()).orElse(0),
			Optional.ofNullable(current.coCaseworkerId()).orElse(""),
			dateChanged, current.other());
	}
}
