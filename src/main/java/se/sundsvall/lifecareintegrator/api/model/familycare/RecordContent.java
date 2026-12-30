package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A journal note or document with its content, as Lifecare opens it to edit")
public class RecordContent {

	@Schema(description = "The record's id in Lifecare", examples = "27")
	private Integer id;

	@Schema(description = "The record's title, empty when Lifecare gives none", examples = "Journalanteckning")
	private String title;

	@Schema(description = "The record's content as HTML, empty when Lifecare gives none", examples = "<p>Hej</p>")
	private String content;

	@Schema(description = "The date the record documents, empty when Lifecare gives none", examples = "2026-09-23")
	private String occurenceDate;

	@Schema(description = "The time the record documents, empty when Lifecare gives none", examples = "09:02")
	private String time;

	@Schema(description = "Whether the record can still be changed: it is neither write-protected nor locked", examples = "true")
	private Boolean editable;

	public static RecordContent create() {
		return new RecordContent();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public RecordContent withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public RecordContent withTitle(final String title) {
		this.title = title;
		return this;
	}

	public String getContent() {
		return content;
	}

	public void setContent(final String content) {
		this.content = content;
	}

	public RecordContent withContent(final String content) {
		this.content = content;
		return this;
	}

	public String getOccurenceDate() {
		return occurenceDate;
	}

	public void setOccurenceDate(final String occurenceDate) {
		this.occurenceDate = occurenceDate;
	}

	public RecordContent withOccurenceDate(final String occurenceDate) {
		this.occurenceDate = occurenceDate;
		return this;
	}

	public String getTime() {
		return time;
	}

	public void setTime(final String time) {
		this.time = time;
	}

	public RecordContent withTime(final String time) {
		this.time = time;
		return this;
	}

	public Boolean getEditable() {
		return editable;
	}

	public void setEditable(final Boolean editable) {
		this.editable = editable;
	}

	public RecordContent withEditable(final Boolean editable) {
		this.editable = editable;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RecordContent that = (RecordContent) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(title, that.title)
			&& Objects.equals(content, that.content)
			&& Objects.equals(occurenceDate, that.occurenceDate)
			&& Objects.equals(time, that.time)
			&& Objects.equals(editable, that.editable);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, title, content, occurenceDate, time, editable);
	}

	@Override
	public String toString() {
		return "RecordContent{" +
			"id=" + id +
			", title='" + title + '\'' +
			", content='" + content + '\'' +
			", occurenceDate='" + occurenceDate + '\'' +
			", time='" + time + '\'' +
			", editable=" + editable +
			'}';
	}
}
