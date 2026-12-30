package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A norm's gemensamma kostnader for a household size.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
@JsonInclude(NON_NULL)
public record LifecareNormShared(
	Integer noOfMembers,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
