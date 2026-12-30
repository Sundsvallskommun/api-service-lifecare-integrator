package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Objects;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;

@Schema(description = "A reminder (bevakning) to create on a service in Lifecare, for the service's own caseworker")
public class CreateReminderRequest {

	@Schema(description = "The party id of the person the reminder is for", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	@NotNull
	@ValidUuid
	private String partyId;

	@Schema(description = "The reminder date, today or later", examples = "2026-09-30")
	@NotNull
	private LocalDate reminderDate;

	@Schema(description = "The reminder's text", examples = "Kontrollera hyran")
	@NotBlank
	@Size(max = 4000)
	private String text;

	@Schema(description = "The code of an active priority, from the reminder options", examples = "2")
	@NotNull
	private Integer priority;

	@Schema(description = "The code of an active status, from the reminder options", examples = "3")
	@NotNull
	private Integer status;

	public static CreateReminderRequest create() {
		return new CreateReminderRequest();
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public CreateReminderRequest withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public LocalDate getReminderDate() {
		return reminderDate;
	}

	public void setReminderDate(final LocalDate reminderDate) {
		this.reminderDate = reminderDate;
	}

	public CreateReminderRequest withReminderDate(final LocalDate reminderDate) {
		this.reminderDate = reminderDate;
		return this;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public CreateReminderRequest withText(final String text) {
		this.text = text;
		return this;
	}

	public Integer getPriority() {
		return priority;
	}

	public void setPriority(final Integer priority) {
		this.priority = priority;
	}

	public CreateReminderRequest withPriority(final Integer priority) {
		this.priority = priority;
		return this;
	}

	public Integer getStatus() {
		return status;
	}

	public void setStatus(final Integer status) {
		this.status = status;
	}

	public CreateReminderRequest withStatus(final Integer status) {
		this.status = status;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateReminderRequest that = (CreateReminderRequest) o;
		return Objects.equals(partyId, that.partyId)
			&& Objects.equals(reminderDate, that.reminderDate)
			&& Objects.equals(text, that.text)
			&& Objects.equals(priority, that.priority)
			&& Objects.equals(status, that.status);
	}

	@Override
	public int hashCode() {
		return Objects.hash(partyId, reminderDate, text, priority, status);
	}

	@Override
	public String toString() {
		return "CreateReminderRequest{" +
			"partyId='" + partyId + '\'' +
			", reminderDate=" + reminderDate +
			", text='" + text + '\'' +
			", priority=" + priority +
			", status=" + status +
			'}';
	}
}
