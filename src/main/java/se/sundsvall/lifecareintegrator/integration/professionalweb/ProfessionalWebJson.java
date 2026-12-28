package se.sundsvall.lifecareintegrator.integration.professionalweb;

import java.util.List;
import java.util.Optional;
import tools.jackson.databind.json.JsonMapper;

import static tools.jackson.core.StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN;
import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;

/**
 * Lifecare's JSON read into and written from the typed models. A decimal keeps Lifecare's spelling, also in a field
 * no model types, and is written without exponent, as Lifecare's web app writes it.
 */
final class ProfessionalWebJson {

	private static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.enable(USE_BIG_DECIMAL_FOR_FLOATS)
		.enable(WRITE_BIGDECIMAL_AS_PLAIN)
		.build();

	private ProfessionalWebJson() {}

	/** The answer as the type, empty when Lifecare answered no body. */
	static <T> Optional<T> read(final byte[] json, final Class<T> type) {
		return Optional.ofNullable(json)
			.filter(bytes -> bytes.length > 0)
			.map(bytes -> JSON.readValue(bytes, type));
	}

	/** The answer as a list of the type, empty when Lifecare answered no body. */
	static <T> List<T> readList(final byte[] json, final Class<T> type) {
		return Optional.ofNullable(json)
			.filter(bytes -> bytes.length > 0)
			.<List<T>>map(bytes -> JSON.readValue(bytes, JSON.getTypeFactory().constructCollectionType(List.class, type)))
			.orElse(List.of());
	}

	static byte[] toBytes(final Object value) {
		return JSON.writeValueAsBytes(value);
	}
}
