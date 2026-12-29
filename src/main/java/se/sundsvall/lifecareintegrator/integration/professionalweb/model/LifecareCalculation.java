package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS;
import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

/**
 * A normberäkning as Lifecare proposes it and reads it, and as Calculation/Create and Calculation/Update take it. A
 * field Lifecare leaves out is sent without it, one it answers as null is sent as null. The fields go in Lifecare's
 * order, the ones this model does not type after them.
 *
 * @param investigationId typed only to keep its place among Lifecare's fields
 * @param other           Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and
 *                        Update overwrite the whole object
 */
@JsonInclude(NON_NULL)
@JsonPropertyOrder({
	"calculationId", "serviceId", "investigationId", "normId", "normText", "date", "startDate", "endDate", "calculationSummary", "calculationPersons",
	"calculationIncomes", "calculationExpenses", "calculationSpecialExpenses", "householdSize", "hasCustomHouseholdSize", "isFinalized", "updateTimestamp",
	"norm", "amountForHouseholdSize", "commonHouseholdCost", "sumInk", "sumUtg", "sumSpec", "hasApplicantJobStimuli", "hasCoApplicantJobStimuli"
})
public record LifecareCalculation(
	Integer calculationId,
	Integer serviceId,
	Integer investigationId,
	Integer normId,
	@JsonInclude(ALWAYS) String normText,
	String date,
	String startDate,
	String endDate,
	@JsonInclude(ALWAYS) LifecareCalculationSummary calculationSummary,
	List<LifecareCalculationPerson> calculationPersons,
	List<LifecareCalculationIncome> calculationIncomes,
	List<LifecareCalculationExpense> calculationExpenses,
	List<LifecareCalculationExpense> calculationSpecialExpenses,
	Integer householdSize,
	Boolean hasCustomHouseholdSize,
	@JsonProperty("isFinalized") Boolean isFinalized,
	String updateTimestamp,
	LifecareNorm norm,
	BigDecimal amountForHouseholdSize,
	BigDecimal commonHouseholdCost,
	BigDecimal sumInk,
	BigDecimal sumUtg,
	BigDecimal sumSpec,
	Boolean hasApplicantJobStimuli,
	Boolean hasCoApplicantJobStimuli,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {

	public LifecareCalculation withNorm(final Integer newNormId, final String newNormText) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, newNormId, newNormText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withPeriod(final String newDate, final String newStartDate, final String newEndDate) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, newDate, newStartDate, newEndDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withPersons(final List<LifecareCalculationPerson> persons) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, persons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withIncomes(final List<LifecareCalculationIncome> incomes) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			incomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withExpenses(final List<LifecareCalculationExpense> expenses, final List<LifecareCalculationExpense> specialExpenses) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, expenses, specialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withHouseholdSize(final Integer size, final Boolean custom) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, size, custom, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withFinalized(final Boolean finalized) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, finalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withNorm(final LifecareNorm newNorm) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, newNorm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withSharedCost(final BigDecimal amount, final BigDecimal share) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amount, share, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, other);
	}

	public LifecareCalculation withJobStimuli(final Boolean applicant, final Boolean coApplicant) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, applicant, coApplicant, other);
	}

	public LifecareCalculation withOther(final Map<String, Object> newOther) {
		return new LifecareCalculation(calculationId, serviceId, investigationId, normId, normText, date, startDate, endDate, calculationSummary, calculationPersons,
			calculationIncomes, calculationExpenses, calculationSpecialExpenses, householdSize, hasCustomHouseholdSize, isFinalized, updateTimestamp, norm,
			amountForHouseholdSize, commonHouseholdCost, sumInk, sumUtg, sumSpec, hasApplicantJobStimuli, hasCoApplicantJobStimuli, newOther);
	}
}
