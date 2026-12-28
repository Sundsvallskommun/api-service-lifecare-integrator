package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.math.BigDecimal;
import java.util.Map;

/**
 * A balance on a service, also sent as the payment's balance.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecareBalance(
	Integer id,
	Integer ownerId,
	String name,
	BigDecimal approvedAmount,
	BigDecimal bookedAmount,
	BigDecimal balanceAmount,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
