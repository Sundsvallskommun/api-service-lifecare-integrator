package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "The content of one of a person's journal notes or documents in Lifecare")
public class RecordBody {

	@Schema(description = "The record's id in Lifecare", examples = "27")
	private Integer id;

	@Schema(description = "The record's content as HTML. Left out when Lifecare would not give it", examples = "<p>Hej</p>")
	private String content;

	public static RecordBody create() {
		return new RecordBody();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public RecordBody withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getContent() {
		return content;
	}

	public void setContent(final String content) {
		this.content = content;
	}

	public RecordBody withContent(final String content) {
		this.content = content;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RecordBody that = (RecordBody) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(content, that.content);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, content);
	}

	@Override
	public String toString() {
		return "RecordBody{" +
			"id=" + id +
			", content='" + content + '\'' +
			'}';
	}
}
