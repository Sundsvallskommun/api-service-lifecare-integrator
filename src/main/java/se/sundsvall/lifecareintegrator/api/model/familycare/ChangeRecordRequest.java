package se.sundsvall.lifecareintegrator.api.model.familycare;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A change to a journal note or document in Lifecare. Everything else on the record is kept as Lifecare has it")
public class ChangeRecordRequest {

	@Schema(description = "The record's content as HTML", examples = "<p>Hej</p>")
	@NotNull
	@Size(max = 1048576)
	private String content;

	@Schema(description = "The date the record documents. Kept as it is when left out", examples = "2026-09-23")
	private LocalDate occurenceDate;

	@Schema(description = "The time the record documents, HH:mm. Kept as it is when left out", examples = "09:02")
	@Pattern(regexp = "^\\d{2}:\\d{2}$", message = "must be HH:mm")
	private String time;

	@Schema(name = "protected", description = "Write-protects the record with this change, after which Lifecare allows no further change. Write protection is never taken off", examples = "false")
	@JsonProperty("protected")
	private Boolean writeProtected;

	public static ChangeRecordRequest create() {
		return new ChangeRecordRequest();
	}

	public String getContent() {
		return content;
	}

	public void setContent(final String content) {
		this.content = content;
	}

	public ChangeRecordRequest withContent(final String content) {
		this.content = content;
		return this;
	}

	public LocalDate getOccurenceDate() {
		return occurenceDate;
	}

	public void setOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
	}

	public ChangeRecordRequest withOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
		return this;
	}

	public String getTime() {
		return time;
	}

	public void setTime(final String time) {
		this.time = time;
	}

	public ChangeRecordRequest withTime(final String time) {
		this.time = time;
		return this;
	}

	public Boolean getWriteProtected() {
		return writeProtected;
	}

	public void setWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
	}

	public ChangeRecordRequest withWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ChangeRecordRequest that = (ChangeRecordRequest) o;
		return Objects.equals(content, that.content)
			&& Objects.equals(occurenceDate, that.occurenceDate)
			&& Objects.equals(time, that.time)
			&& Objects.equals(writeProtected, that.writeProtected);
	}

	@Override
	public int hashCode() {
		return Objects.hash(content, occurenceDate, time, writeProtected);
	}

	@Override
	public String toString() {
		return "ChangeRecordRequest{" +
			"content='" + content + '\'' +
			", occurenceDate=" + occurenceDate +
			", time='" + time + '\'' +
			", writeProtected=" + writeProtected +
			'}';
	}
}
