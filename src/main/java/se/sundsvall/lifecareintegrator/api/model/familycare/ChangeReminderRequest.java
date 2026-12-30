package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A change to a reminder (bevakning) on a service in Lifecare. Its status is also how it is marked done")
public class ChangeReminderRequest {

	@Schema(description = "The reminder date. A changed date must be today or later; an unchanged one may be in the past", examples = "2026-09-30")
	@NotNull
	private LocalDate reminderDate;

	@Schema(description = "The reminder's text", examples = "Kontrollera hyran")
	@NotBlank
	@Size(max = 4000)
	private String text;

	@Schema(description = "The code of an active priority, from the reminder options", examples = "2")
	@NotNull
	private Integer priority;

	@Schema(description = "The code of an active status, from the reminder options", examples = "2")
	@NotNull
	private Integer status;

	public static ChangeReminderRequest create() {
		return new ChangeReminderRequest();
	}

	public LocalDate getReminderDate() {
		return reminderDate;
	}

	public void setReminderDate(final LocalDate reminderDate) {
		this.reminderDate = reminderDate;
	}

	public ChangeReminderRequest withReminderDate(final LocalDate reminderDate) {
		this.reminderDate = reminderDate;
		return this;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public ChangeReminderRequest withText(final String text) {
		this.text = text;
		return this;
	}

	public Integer getPriority() {
		return priority;
	}

	public void setPriority(final Integer priority) {
		this.priority = priority;
	}

	public ChangeReminderRequest withPriority(final Integer priority) {
		this.priority = priority;
		return this;
	}

	public Integer getStatus() {
		return status;
	}

	public void setStatus(final Integer status) {
		this.status = status;
	}

	public ChangeReminderRequest withStatus(final Integer status) {
		this.status = status;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ChangeReminderRequest that = (ChangeReminderRequest) o;
		return Objects.equals(reminderDate, that.reminderDate)
			&& Objects.equals(text, that.text)
			&& Objects.equals(priority, that.priority)
			&& Objects.equals(status, that.status);
	}

	@Override
	public int hashCode() {
		return Objects.hash(reminderDate, text, priority, status);
	}

	@Override
	public String toString() {
		return "ChangeReminderRequest{" +
			"reminderDate=" + reminderDate +
			", text='" + text + '\'' +
			", priority=" + priority +
			", status=" + status +
			'}';
	}
}
