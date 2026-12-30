package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A member of a normberäkning. A field Lifecare leaves out is sent without it.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object. Three fields the methods read sit among them: the days in the household,
 *              which
 *              Lifecare's web app sends as text where Lifecare answers a number, the normintervall's name, which
 *              Lifecare
 *              answers as null or leaves out, and isBonusChild, which Lifecare answers as a boolean or ""
 */
@JsonInclude(NON_NULL)
@JsonPropertyOrder({
	"personId", "personKey", "name", "normRowId", "amount", "deviationFromDate", "deviationToDate", "included", "birthDate", "relationType"
})
public record LifecareCalculationPerson(
	String personId,
	Integer personKey,
	String name,
	Integer normRowId,
	BigDecimal amount,
	String deviationFromDate,
	String deviationToDate,
	Boolean included,
	String birthDate,
	Integer relationType,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {

	private static final String DEVIATION_DAYS = "deviationDays";
	private static final String NORM_ROW = "normRow";

	/** The member's days in the household, null when Lifecare has none. */
	public Integer deviationDays() {
		if (other.get(DEVIATION_DAYS) instanceof final Number days) {
			return days.intValue();
		}
		return null;
	}

	/** The name of the member's normintervall, null when Lifecare has none. */
	public String normRow() {
		if (other.get(NORM_ROW) instanceof final String normRow) {
			return normRow;
		}
		return null;
	}

	@JsonIgnore
	public boolean isBonusChild() {
		return Boolean.TRUE.equals(other.get("isBonusChild"));
	}

	/** The member with the days in the household, a number or, as the web app sends them, text. */
	public LifecareCalculationPerson withDeviationDays(final Object days) {
		return withOther(DEVIATION_DAYS, days);
	}

	/** The member on the normintervall, by id and name, and with the amount. */
	public LifecareCalculationPerson withPlacement(final Integer newNormRowId, final String normRow, final BigDecimal newAmount) {
		return withNormRowId(newNormRowId).withAmount(newAmount).withOther(NORM_ROW, normRow);
	}

	/**
	 * The member on the normintervall and with the amount Lifecare placed it on; what Lifecare left out it goes without.
	 */
	public LifecareCalculationPerson withPlacementOf(final LifecareCalculationPerson placement) {
		final var changed = new LinkedHashMap<>(other);
		if (placement.other().containsKey(NORM_ROW)) {
			changed.put(NORM_ROW, placement.other().get(NORM_ROW));
		} else {
			changed.remove(NORM_ROW);
		}
		return new LifecareCalculationPerson(personId, personKey, name, placement.normRowId(), placement.amount(), deviationFromDate, deviationToDate, included,
			birthDate, relationType, changed);
	}

	public LifecareCalculationPerson withIncluded(final Boolean newIncluded) {
		return new LifecareCalculationPerson(personId, personKey, name, normRowId, amount, deviationFromDate, deviationToDate, newIncluded, birthDate, relationType,
			other);
	}

	public LifecareCalculationPerson withNormRowId(final Integer newNormRowId) {
		return new LifecareCalculationPerson(personId, personKey, name, newNormRowId, amount, deviationFromDate, deviationToDate, included, birthDate, relationType,
			other);
	}

	public LifecareCalculationPerson withAmount(final BigDecimal newAmount) {
		return new LifecareCalculationPerson(personId, personKey, name, normRowId, newAmount, deviationFromDate, deviationToDate, included, birthDate, relationType,
			other);
	}

	public LifecareCalculationPerson withOther(final Map<String, Object> newOther) {
		return new LifecareCalculationPerson(personId, personKey, name, normRowId, amount, deviationFromDate, deviationToDate, included, birthDate, relationType,
			newOther);
	}

	private LifecareCalculationPerson withOther(final String field, final Object value) {
		final var changed = new LinkedHashMap<>(other);
		changed.put(field, value);
		return withOther(changed);
	}
}
