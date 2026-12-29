package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A priority or status a reminder can have in Lifecare")
public class ReminderChoice {

	@Schema(description = "The code, given as priority or status", examples = "2")
	private Integer code;

	@Schema(description = "The text", examples = "Normal")
	private String text;

	public static ReminderChoice create() {
		return new ReminderChoice();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public ReminderChoice withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public ReminderChoice withText(final String text) {
		this.text = text;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ReminderChoice that = (ReminderChoice) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(text, that.text);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, text);
	}

	@Override
	public String toString() {
		return "ReminderChoice{" +
			"code=" + code +
			", text='" + text + '\'' +
			'}';
	}
}
