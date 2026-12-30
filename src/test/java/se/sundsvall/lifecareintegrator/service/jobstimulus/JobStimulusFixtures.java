package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.MapperFeature.SORT_CREATOR_PROPERTIES_FIRST;

/** Lifecare captures (made-up persons) read the way the integration reads them. */
final class JobStimulusFixtures {

	static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.disable(SORT_CREATOR_PROPERTIES_FIRST)
		.build();

	/** GetJobStimulusForService on a service without a co-applicant, 2026-09-24. */
	static final String CURRENT = "job-stimulus-for-service.json";
	/** The SaveJobStimulus body Lifecare's web app sent adding 2028-01-15 to 2030-01-14 to {@link #CURRENT}, 2026-09-24. */
	static final String CURRENT_SAVED = "job-stimulus-save.json";
	/** GetJobStimulusForService on a service with a co-applicant, 2026-09-30. */
	static final String WITH_CO_APPLICANT = "job-stimulus-with-co-applicant.json";
	/**
	 * The SaveJobStimulus body Lifecare's web app sent adding the co-applicant's first period to
	 * {@link #WITH_CO_APPLICANT}, 2026-09-30.
	 */
	static final String WITH_CO_APPLICANT_SAVED = "job-stimulus-save-co-applicant.json";

	private JobStimulusFixtures() {}

	static LifecareJobStimulus jobStimulus(final String fixture) {
		return JSON.readValue(readFixture(fixture), LifecareJobStimulus.class);
	}

	/** {@link #jobStimulus(String)} with its JSON changed first. */
	static LifecareJobStimulus jobStimulus(final String fixture, final Consumer<ObjectNode> change) {
		final var json = (ObjectNode) JSON.readTree(readFixture(fixture));
		change.accept(json);
		return JSON.treeToValue(json, LifecareJobStimulus.class);
	}

	static JsonNode tree(final String fixture) {
		return JSON.readTree(readFixture(fixture));
	}

	static JsonNode toTree(final Object value) {
		return JSON.readTree(JSON.writeValueAsString(value));
	}

	private static byte[] readFixture(final String name) {
		try (InputStream stream = JobStimulusFixtures.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
