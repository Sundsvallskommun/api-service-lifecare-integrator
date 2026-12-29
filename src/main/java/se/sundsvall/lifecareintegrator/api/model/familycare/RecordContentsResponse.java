package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The contents of a person's journal notes or documents in Lifecare, written under the areas asked for")
public class RecordContentsResponse {

	@ArraySchema(schema = @Schema(description = "The contents, in Lifecare's order, of the records with written content: forms and PDF files are left out"))
	private List<RecordBody> contents;

	public static RecordContentsResponse create() {
		return new RecordContentsResponse();
	}

	public List<RecordBody> getContents() {
		return contents;
	}

	public void setContents(final List<RecordBody> contents) {
		this.contents = contents;
	}

	public RecordContentsResponse withContents(final List<RecordBody> contents) {
		this.contents = contents;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RecordContentsResponse that = (RecordContentsResponse) o;
		return Objects.equals(contents, that.contents);
	}

	@Override
	public int hashCode() {
		return Objects.hash(contents);
	}

	@Override
	public String toString() {
		return "RecordContentsResponse{" +
			"contents=" + contents +
			'}';
	}
}
