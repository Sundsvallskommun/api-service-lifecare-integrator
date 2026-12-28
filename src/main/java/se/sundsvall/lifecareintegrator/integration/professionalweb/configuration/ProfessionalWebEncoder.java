package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import feign.RequestTemplate;
import feign.codec.Encoder;
import java.lang.reflect.Type;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends a body of bytes as it is and writes a typed Lifecare model as JSON. dept44's form encoder would post a byte[]
 * form as an empty one.
 */
class ProfessionalWebEncoder implements Encoder {

	private static final Encoder BYTES = new Encoder.Default();

	private final JsonMapper json;

	ProfessionalWebEncoder(final JsonMapper json) {
		this.json = json;
	}

	@Override
	public void encode(final Object object, final Type bodyType, final RequestTemplate template) {
		if (bodyType == byte[].class) {
			BYTES.encode(object, bodyType, template);
		} else {
			template.body(json.writeValueAsBytes(object), null);
		}
	}
}
