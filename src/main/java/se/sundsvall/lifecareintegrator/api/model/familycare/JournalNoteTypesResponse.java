package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The types a new journal note on a service can have in Lifecare")
public class JournalNoteTypesResponse {

	@ArraySchema(schema = @Schema(description = "The active note types, in Lifecare's order"))
	private List<JournalNoteType> noteTypes;

	public static JournalNoteTypesResponse create() {
		return new JournalNoteTypesResponse();
	}

	public List<JournalNoteType> getNoteTypes() {
		return noteTypes;
	}

	public void setNoteTypes(final List<JournalNoteType> noteTypes) {
		this.noteTypes = noteTypes;
	}

	public JournalNoteTypesResponse withNoteTypes(final List<JournalNoteType> noteTypes) {
		this.noteTypes = noteTypes;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final JournalNoteTypesResponse that = (JournalNoteTypesResponse) o;
		return Objects.equals(noteTypes, that.noteTypes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(noteTypes);
	}

	@Override
	public String toString() {
		return "JournalNoteTypesResponse{" +
			"noteTypes=" + noteTypes +
			'}';
	}
}
