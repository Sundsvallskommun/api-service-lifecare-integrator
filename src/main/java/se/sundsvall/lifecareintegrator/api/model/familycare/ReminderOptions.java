package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The priorities and statuses a reminder on a service can have in Lifecare, and the ones Lifecare proposes for a new one")
public class ReminderOptions {

	@ArraySchema(schema = @Schema(description = "The active priorities"))
	private List<ReminderChoice> priorities;

	@ArraySchema(schema = @Schema(description = "The active statuses"))
	private List<ReminderChoice> statuses;

	@Schema(description = "The priority Lifecare proposes for a new reminder", examples = "2")
	private Integer defaultPriority;

	@Schema(description = "The status Lifecare proposes for a new reminder", examples = "3")
	private Integer defaultStatus;

	public static ReminderOptions create() {
		return new ReminderOptions();
	}

	public List<ReminderChoice> getPriorities() {
		return priorities;
	}

	public void setPriorities(final List<ReminderChoice> priorities) {
		this.priorities = priorities;
	}

	public ReminderOptions withPriorities(final List<ReminderChoice> priorities) {
		this.priorities = priorities;
		return this;
	}

	public List<ReminderChoice> getStatuses() {
		return statuses;
	}

	public void setStatuses(final List<ReminderChoice> statuses) {
		this.statuses = statuses;
	}

	public ReminderOptions withStatuses(final List<ReminderChoice> statuses) {
		this.statuses = statuses;
		return this;
	}

	public Integer getDefaultPriority() {
		return defaultPriority;
	}

	public void setDefaultPriority(final Integer defaultPriority) {
		this.defaultPriority = defaultPriority;
	}

	public ReminderOptions withDefaultPriority(final Integer defaultPriority) {
		this.defaultPriority = defaultPriority;
		return this;
	}

	public Integer getDefaultStatus() {
		return defaultStatus;
	}

	public void setDefaultStatus(final Integer defaultStatus) {
		this.defaultStatus = defaultStatus;
	}

	public ReminderOptions withDefaultStatus(final Integer defaultStatus) {
		this.defaultStatus = defaultStatus;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ReminderOptions that = (ReminderOptions) o;
		return Objects.equals(priorities, that.priorities)
			&& Objects.equals(statuses, that.statuses)
			&& Objects.equals(defaultPriority, that.defaultPriority)
			&& Objects.equals(defaultStatus, that.defaultStatus);
	}

	@Override
	public int hashCode() {
		return Objects.hash(priorities, statuses, defaultPriority, defaultStatus);
	}

	@Override
	public String toString() {
		return "ReminderOptions{" +
			"priorities=" + priorities +
			", statuses=" + statuses +
			", defaultPriority=" + defaultPriority +
			", defaultStatus=" + defaultStatus +
			'}';
	}
}
