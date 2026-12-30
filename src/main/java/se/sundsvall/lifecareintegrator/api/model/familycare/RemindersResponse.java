package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The reminders (bevakningar) on a service in Lifecare")
public class RemindersResponse {

	@ArraySchema(schema = @Schema(description = "The reminders on the service and on what is under it, soonest first, those without a date last"))
	private List<Reminder> reminders;

	public static RemindersResponse create() {
		return new RemindersResponse();
	}

	public List<Reminder> getReminders() {
		return reminders;
	}

	public void setReminders(final List<Reminder> reminders) {
		this.reminders = reminders;
	}

	public RemindersResponse withReminders(final List<Reminder> reminders) {
		this.reminders = reminders;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RemindersResponse that = (RemindersResponse) o;
		return Objects.equals(reminders, that.reminders);
	}

	@Override
	public int hashCode() {
		return Objects.hash(reminders);
	}

	@Override
	public String toString() {
		return "RemindersResponse{" +
			"reminders=" + reminders +
			'}';
	}
}
