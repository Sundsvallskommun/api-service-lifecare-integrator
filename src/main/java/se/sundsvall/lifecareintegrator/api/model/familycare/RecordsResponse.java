package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "A person's journal notes and documents in Lifecare, written under the areas asked for")
public class RecordsResponse {

	@ArraySchema(schema = @Schema(description = "The journal notes, in Lifecare's order"))
	private List<RecordSummary> journalNotes;

	@ArraySchema(schema = @Schema(description = "The documents, in Lifecare's order"))
	private List<RecordSummary> documents;

	public static RecordsResponse create() {
		return new RecordsResponse();
	}

	public List<RecordSummary> getJournalNotes() {
		return journalNotes;
	}

	public void setJournalNotes(final List<RecordSummary> journalNotes) {
		this.journalNotes = journalNotes;
	}

	public RecordsResponse withJournalNotes(final List<RecordSummary> journalNotes) {
		this.journalNotes = journalNotes;
		return this;
	}

	public List<RecordSummary> getDocuments() {
		return documents;
	}

	public void setDocuments(final List<RecordSummary> documents) {
		this.documents = documents;
	}

	public RecordsResponse withDocuments(final List<RecordSummary> documents) {
		this.documents = documents;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RecordsResponse that = (RecordsResponse) o;
		return Objects.equals(journalNotes, that.journalNotes)
			&& Objects.equals(documents, that.documents);
	}

	@Override
	public int hashCode() {
		return Objects.hash(journalNotes, documents);
	}

	@Override
	public String toString() {
		return "RecordsResponse{" +
			"journalNotes=" + journalNotes +
			", documents=" + documents +
			'}';
	}
}
