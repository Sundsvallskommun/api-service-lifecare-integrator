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
 * An income of a normberäkning, with an amount for the applicant and one for the co-applicant. A field Lifecare leaves
 * out is sent without it.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object. The applicant's note sits among them, as Lifecare answers it null, empty or
 *              not at all
 */
@JsonInclude(NON_NULL)
@JsonPropertyOrder({
	"calculationId", "serialNumber", "incomeType", "amountApplicant", "applicantSearchDate", "amountCoApplicant", "coApplicantSearchDate",
	"grossAmountApplicant", "grossAmountCoApplicant", "incomeCode"
})
public record LifecareCalculationIncome(
	Integer calculationId,
	Integer serialNumber,
	String incomeType,
	BigDecimal amountApplicant,
	String applicantSearchDate,
	BigDecimal amountCoApplicant,
	String coApplicantSearchDate,
	BigDecimal grossAmountApplicant,
	BigDecimal grossAmountCoApplicant,
	Integer incomeCode,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {

	public LifecareCalculationIncome withAmounts(final BigDecimal applicant, final BigDecimal coApplicant) {
		return new LifecareCalculationIncome(calculationId, serialNumber, incomeType, applicant, applicantSearchDate, coApplicant, coApplicantSearchDate,
			grossAmountApplicant, grossAmountCoApplicant, incomeCode, other);
	}

	public LifecareCalculationIncome withGrossAmounts(final BigDecimal applicant, final BigDecimal coApplicant) {
		return new LifecareCalculationIncome(calculationId, serialNumber, incomeType, amountApplicant, applicantSearchDate, amountCoApplicant,
			coApplicantSearchDate, applicant, coApplicant, incomeCode, other);
	}

	private static final String APPLICANT_NOTE = "applicantNote";

	public String applicantNote() {
		if (other.get(APPLICANT_NOTE) instanceof final String note) {
			return note;
		}
		return null;
	}

	public LifecareCalculationIncome withNoteAndDates(final String note, final String applicantDate, final String coApplicantDate) {
		final var changed = new LinkedHashMap<>(other);
		changed.put(APPLICANT_NOTE, note);
		return new LifecareCalculationIncome(calculationId, serialNumber, incomeType, amountApplicant, applicantDate, amountCoApplicant, coApplicantDate,
			grossAmountApplicant, grossAmountCoApplicant, incomeCode, changed);
	}

	public LifecareCalculationIncome withOther(final Map<String, Object> newOther) {
		return new LifecareCalculationIncome(calculationId, serialNumber, incomeType, amountApplicant, applicantSearchDate, amountCoApplicant,
			coApplicantSearchDate, grossAmountApplicant, grossAmountCoApplicant, incomeCode, newOther);
	}
}
