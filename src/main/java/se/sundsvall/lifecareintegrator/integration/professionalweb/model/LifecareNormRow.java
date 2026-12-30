package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A normintervall of a norm.
 *
 * @param name  the name with the monthly amount, e.g. Ensamstående 3940.00
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
@JsonInclude(NON_NULL)
@JsonPropertyOrder({
	"rowId", "name", "monthlyAmount"
})
public record LifecareNormRow(
	Integer rowId,
	String name,
	BigDecimal monthlyAmount,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
