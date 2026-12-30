package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * An expense or a special expense of a normberäkning. A field Lifecare leaves out is sent without it.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object. The note sits among them, as Lifecare answers it null, empty or not at all
 */
@JsonInclude(NON_NULL)
@JsonPropertyOrder({
	"expenseCode", "expenseType", "appliedAmount", "approvedAmount"
})
public record LifecareCalculationExpense(
	Integer expenseCode,
	String expenseType,
	BigDecimal appliedAmount,
	BigDecimal approvedAmount,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {

	private static final String NOTE = "note";

	public String note() {
		if (other.get(NOTE) instanceof final String note) {
			return note;
		}
		return null;
	}

	public LifecareCalculationExpense withEntries(final BigDecimal applied, final BigDecimal approved, final String newNote) {
		final var changed = new LinkedHashMap<>(other);
		changed.put(NOTE, newNote);
		return new LifecareCalculationExpense(expenseCode, expenseType, applied, approved, changed);
	}

	public LifecareCalculationExpense withOther(final Map<String, Object> newOther) {
		return new LifecareCalculationExpense(expenseCode, expenseType, appliedAmount, approvedAmount, newOther);
	}
}
