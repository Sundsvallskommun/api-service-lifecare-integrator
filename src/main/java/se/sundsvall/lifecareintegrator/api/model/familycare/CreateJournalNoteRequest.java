package se.sundsvall.lifecareintegrator.api.model.familycare;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A journal note to create on a service in Lifecare")
public class CreateJournalNoteRequest {

	@Schema(description = "The code of an active note type, from the journal note types", examples = "1")
	@NotNull
	private Integer noteTypeCode;

	@Schema(description = "The note's content as HTML", examples = "<p>Hej</p>")
	@NotBlank
	@Size(max = 1048576)
	private String content;

	@Schema(description = "The note's title. The note type's name when left out", examples = "Telefonsamtal")
	@Size(max = 255)
	private String title;

	@Schema(name = "protected", description = "Whether the note is saved write-protected, after which it can no longer be changed. The note type's default when left out", examples = "false")
	@JsonProperty("protected")
	private Boolean writeProtected;

	@Schema(description = "The date the note documents. Lifecare proposes today when left out", examples = "2026-09-23")
	private LocalDate occurenceDate;

	@Schema(description = "The time the note documents, HH:mm. Lifecare takes the time of saving when left out", examples = "11:50")
	@Pattern(regexp = "^\\d{2}:\\d{2}$", message = "must be HH:mm")
	private String occurenceTime;

	public static CreateJournalNoteRequest create() {
		return new CreateJournalNoteRequest();
	}

	public Integer getNoteTypeCode() {
		return noteTypeCode;
	}

	public void setNoteTypeCode(final Integer noteTypeCode) {
		this.noteTypeCode = noteTypeCode;
	}

	public CreateJournalNoteRequest withNoteTypeCode(final Integer noteTypeCode) {
		this.noteTypeCode = noteTypeCode;
		return this;
	}

	public String getContent() {
		return content;
	}

	public void setContent(final String content) {
		this.content = content;
	}

	public CreateJournalNoteRequest withContent(final String content) {
		this.content = content;
		return this;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public CreateJournalNoteRequest withTitle(final String title) {
		this.title = title;
		return this;
	}

	public Boolean getWriteProtected() {
		return writeProtected;
	}

	public void setWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
	}

	public CreateJournalNoteRequest withWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
		return this;
	}

	public LocalDate getOccurenceDate() {
		return occurenceDate;
	}

	public void setOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
	}

	public CreateJournalNoteRequest withOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
		return this;
	}

	public String getOccurenceTime() {
		return occurenceTime;
	}

	public void setOccurenceTime(final String occurenceTime) {
		this.occurenceTime = occurenceTime;
	}

	public CreateJournalNoteRequest withOccurenceTime(final String occurenceTime) {
		this.occurenceTime = occurenceTime;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateJournalNoteRequest that = (CreateJournalNoteRequest) o;
		return Objects.equals(noteTypeCode, that.noteTypeCode)
			&& Objects.equals(content, that.content)
			&& Objects.equals(title, that.title)
			&& Objects.equals(writeProtected, that.writeProtected)
			&& Objects.equals(occurenceDate, that.occurenceDate)
			&& Objects.equals(occurenceTime, that.occurenceTime);
	}

	@Override
	public int hashCode() {
		return Objects.hash(noteTypeCode, content, title, writeProtected, occurenceDate, occurenceTime);
	}

	@Override
	public String toString() {
		return "CreateJournalNoteRequest{" +
			"noteTypeCode=" + noteTypeCode +
			", content='" + content + '\'' +
			", title='" + title + '\'' +
			", writeProtected=" + writeProtected +
			", occurenceDate=" + occurenceDate +
			", occurenceTime='" + occurenceTime + '\'' +
			'}';
	}
}
