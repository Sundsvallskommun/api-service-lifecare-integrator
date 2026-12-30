package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * The norm of a normberäkning: its normintervall and its gemensamma kostnader by household size.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
@JsonInclude(NON_NULL)
public record LifecareNorm(
	List<LifecareNormRow> rows,
	List<LifecareNormShared> shared,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
