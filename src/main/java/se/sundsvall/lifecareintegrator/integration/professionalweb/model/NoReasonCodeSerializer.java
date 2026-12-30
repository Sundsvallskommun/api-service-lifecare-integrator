package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

/** Lifecare's web app sends a decision without a reason with the reason code as an empty string. */
final class NoReasonCodeSerializer extends ValueSerializer<Object> {

	@Override
	public void serialize(final Object value, final JsonGenerator generator, final SerializationContext context) {
		generator.writeString("");
	}
}
