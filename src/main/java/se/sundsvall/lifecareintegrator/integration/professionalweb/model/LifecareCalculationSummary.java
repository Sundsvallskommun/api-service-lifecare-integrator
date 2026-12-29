package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * The summering Lifecare counts on a saved normberäkning. Lifecare signs what reduces the result negative.
 *
 * @param expences Lifecare's spelling
 * @param other    Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *                 overwrite the whole object
 */
@JsonInclude(NON_NULL)
public record LifecareCalculationSummary(
	BigDecimal income,
	BigDecimal jobStimulus,
	BigDecimal jobStimulusDeduction,
	BigDecimal norm,
	BigDecimal familyCost,
	BigDecimal commonHouseholdCost,
	BigDecimal expences,
	BigDecimal sum,
	BigDecimal specialPurpose,
	BigDecimal balance,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
