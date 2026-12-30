package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.util.Map;

/**
 * A person a payment concerns.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecarePaymentPerson(
	String name,
	String personIdFormatted,
	String personIdAndName,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
