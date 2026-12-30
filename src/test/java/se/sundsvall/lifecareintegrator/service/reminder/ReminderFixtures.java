package se.sundsvall.lifecareintegrator.service.reminder;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.MapperFeature.SORT_CREATOR_PROPERTIES_FIRST;

/** Lifecare captures of its own web app (test persons), 2026-09-23, read the way the integration reads them. */
final class ReminderFixtures {

	static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.disable(SORT_CREATOR_PROPERTIES_FIRST)
		.build();

	/** Reminders/GetProposalForService on service 2, trimmed. */
	static final String PROPOSAL = "reminder-proposal.json";
	/** Reminders/GetReminderEditComposite on reminder 40 of service 2, trimmed to the reminder. */
	static final String FOR_EDIT = "reminder-for-edit.json";
	/**
	 * Reminders/ListRemindersByServiceIdAndCaseworkerIds/ on service 2, a reminder on a decision and one on the service.
	 */
	static final String LIST = "reminder-list.json";
	/** The CreateReminder body Lifecare's web app sent for 2026-09-30 from {@link #PROPOSAL}. */
	static final String CREATE_BODY = "reminder-create.json";
	/** The UpdateReminder body Lifecare's web app sent changing the text of {@link #FOR_EDIT}. */
	static final String UPDATE_BODY = "reminder-update.json";

	private ReminderFixtures() {}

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
		try (InputStream stream = ReminderFixtures.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
