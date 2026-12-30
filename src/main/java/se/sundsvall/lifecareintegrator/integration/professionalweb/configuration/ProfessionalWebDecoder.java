package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import feign.Response;
import feign.Util;
import feign.codec.Decoder;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.Optional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Answers bytes as they came and reads a typed Lifecare model from JSON. An answer without a body, or with JSON null,
 * is the type's empty value: nothing, an empty list or false.
 */
class ProfessionalWebDecoder implements Decoder {

	private final JsonMapper json;

	ProfessionalWebDecoder(final JsonMapper json) {
		this.json = json;
	}

	@Override
	public Object decode(final Response response, final Type type) throws IOException {
		final var body = readBody(response);
		if (type == byte[].class) {
			return body;
		}
		return Optional.of(body)
			.filter(bytes -> bytes.length > 0)
			.map(bytes -> json.readValue(bytes, json.getTypeFactory().constructType(type)))
			.orElseGet(() -> Util.emptyValueOf(type));
	}

	private static byte[] readBody(final Response response) throws IOException {
		if (response.body() == null) {
			return new byte[0];
		}
		try (InputStream stream = response.body().asInputStream()) {
			return stream.readAllBytes();
		}
	}
}
