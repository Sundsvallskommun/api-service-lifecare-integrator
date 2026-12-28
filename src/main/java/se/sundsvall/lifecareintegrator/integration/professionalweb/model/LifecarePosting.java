package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.math.BigDecimal;
import java.util.Map;

/**
 * A posting row of a payment, with the purpose the amount is booked on.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecarePosting(
	Integer purpose,
	String purposeText,
	BigDecimal amount,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
