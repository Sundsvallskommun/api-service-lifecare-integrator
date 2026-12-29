package se.sundsvall.lifecareintegrator.service.record;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.MapperFeature.SORT_CREATOR_PROPERTIES_FIRST;

/**
 * Lifecare's journal note and document answers, read the way the integration reads them. The proposal's blank note and
 * the create answer are captures of Lifecare's web app (test persons); the rest is hand-written after them and
 * caremanagement's tests.
 */
final class RecordFixtures {

	static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.disable(SORT_CREATOR_PROPERTIES_FIRST)
		.build();

	/** Document/GetDocumentsListForClient: under EK the journal notes 1 and 7 and the documents 2, 3 and 4. */
	static final String LIST = "record-list.json";
	/** Document/GetNoteProposalForService, with the captured blank note. */
	static final String PROPOSED_NOTE = "record-note-proposal.json";
	/** Document/GetDocumentProposalForService. */
	static final String PROPOSED_DOCUMENT = "record-document-proposal.json";
	/** Document/CreateJournalNote's captured answer, a row of the list for note 27. */
	static final String CREATED = "record-created.json";
	/** Document/GetJournalNoteWithContent for edit, journal note 7 of {@link #LIST}. */
	static final String FOR_EDIT = "record-for-edit.json";

	private RecordFixtures() {}

	static <T> T read(final String fixture, final Class<T> type) {
		return JSON.readValue(readFixture(fixture), type);
	}

	/** {@link #read(String, Class)} with its JSON changed first. */
	static <T> T read(final String fixture, final Class<T> type, final Consumer<ObjectNode> change) {
		final var json = (ObjectNode) JSON.readTree(readFixture(fixture));
		change.accept(json);
		return JSON.treeToValue(json, type);
	}

	static JsonNode tree(final String fixture) {
		return JSON.readTree(readFixture(fixture));
	}

	static JsonNode toTree(final Object value) {
		return JSON.readTree(JSON.writeValueAsString(value));
	}

	private static byte[] readFixture(final String name) {
		try (InputStream stream = RecordFixtures.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
