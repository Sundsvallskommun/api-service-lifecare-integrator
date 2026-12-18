package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "Lifecare's summary of a normberäkning, every amount positive except the result")
public class NormCalculationSummary {

	@Schema(description = "The incomes", examples = "5000")
	private BigDecimal income;

	@Schema(description = "The incomes jobbstimulans applies to", examples = "5000")
	private BigDecimal jobStimulus;

	@Schema(description = "What jobbstimulans takes off the incomes", examples = "1250")
	private BigDecimal jobStimulusDeduction;

	@Schema(description = "The norm amount", examples = "3940")
	private BigDecimal norm;

	@Schema(description = "The members' own costs", examples = "3940")
	private BigDecimal familyCost;

	@Schema(description = "The household's shared costs", examples = "1523")
	private BigDecimal commonHouseholdCost;

	@Schema(description = "The expenses", examples = "6500")
	private BigDecimal expenses;

	@Schema(description = "Lifecare's sum", examples = "11963")
	private BigDecimal sum;

	@Schema(description = "The special expenses", examples = "0")
	private BigDecimal specialExpenses;

	@Schema(description = "The result: negative is a deficit", examples = "-8213")
	private BigDecimal result;

	public static NormCalculationSummary create() {
		return new NormCalculationSummary();
	}

	public BigDecimal getIncome() {
		return income;
	}

	public void setIncome(final BigDecimal income) {
		this.income = income;
	}

	public NormCalculationSummary withIncome(final BigDecimal income) {
		this.income = income;
		return this;
	}

	public BigDecimal getJobStimulus() {
		return jobStimulus;
	}

	public void setJobStimulus(final BigDecimal jobStimulus) {
		this.jobStimulus = jobStimulus;
	}

	public NormCalculationSummary withJobStimulus(final BigDecimal jobStimulus) {
		this.jobStimulus = jobStimulus;
		return this;
	}

	public BigDecimal getJobStimulusDeduction() {
		return jobStimulusDeduction;
	}

	public void setJobStimulusDeduction(final BigDecimal jobStimulusDeduction) {
		this.jobStimulusDeduction = jobStimulusDeduction;
	}

	public NormCalculationSummary withJobStimulusDeduction(final BigDecimal jobStimulusDeduction) {
		this.jobStimulusDeduction = jobStimulusDeduction;
		return this;
	}

	public BigDecimal getNorm() {
		return norm;
	}

	public void setNorm(final BigDecimal norm) {
		this.norm = norm;
	}

	public NormCalculationSummary withNorm(final BigDecimal norm) {
		this.norm = norm;
		return this;
	}

	public BigDecimal getFamilyCost() {
		return familyCost;
	}

	public void setFamilyCost(final BigDecimal familyCost) {
		this.familyCost = familyCost;
	}

	public NormCalculationSummary withFamilyCost(final BigDecimal familyCost) {
		this.familyCost = familyCost;
		return this;
	}

	public BigDecimal getCommonHouseholdCost() {
		return commonHouseholdCost;
	}

	public void setCommonHouseholdCost(final BigDecimal commonHouseholdCost) {
		this.commonHouseholdCost = commonHouseholdCost;
	}

	public NormCalculationSummary withCommonHouseholdCost(final BigDecimal commonHouseholdCost) {
		this.commonHouseholdCost = commonHouseholdCost;
		return this;
	}

	public BigDecimal getExpenses() {
		return expenses;
	}

	public void setExpenses(final BigDecimal expenses) {
		this.expenses = expenses;
	}

	public NormCalculationSummary withExpenses(final BigDecimal expenses) {
		this.expenses = expenses;
		return this;
	}

	public BigDecimal getSum() {
		return sum;
	}

	public void setSum(final BigDecimal sum) {
		this.sum = sum;
	}

	public NormCalculationSummary withSum(final BigDecimal sum) {
		this.sum = sum;
		return this;
	}

	public BigDecimal getSpecialExpenses() {
		return specialExpenses;
	}

	public void setSpecialExpenses(final BigDecimal specialExpenses) {
		this.specialExpenses = specialExpenses;
	}

	public NormCalculationSummary withSpecialExpenses(final BigDecimal specialExpenses) {
		this.specialExpenses = specialExpenses;
		return this;
	}

	public BigDecimal getResult() {
		return result;
	}

	public void setResult(final BigDecimal result) {
		this.result = result;
	}

	public NormCalculationSummary withResult(final BigDecimal result) {
		this.result = result;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationSummary that = (NormCalculationSummary) o;
		return Objects.equals(income, that.income)
			&& Objects.equals(jobStimulus, that.jobStimulus)
			&& Objects.equals(jobStimulusDeduction, that.jobStimulusDeduction)
			&& Objects.equals(norm, that.norm)
			&& Objects.equals(familyCost, that.familyCost)
			&& Objects.equals(commonHouseholdCost, that.commonHouseholdCost)
			&& Objects.equals(expenses, that.expenses)
			&& Objects.equals(sum, that.sum)
			&& Objects.equals(specialExpenses, that.specialExpenses)
			&& Objects.equals(result, that.result);
	}

	@Override
	public int hashCode() {
		return Objects.hash(income, jobStimulus, jobStimulusDeduction, norm, familyCost, commonHouseholdCost, expenses, sum, specialExpenses, result);
	}

	@Override
	public String toString() {
		return "NormCalculationSummary{" +
			"income=" + income +
			", jobStimulus=" + jobStimulus +
			", jobStimulusDeduction=" + jobStimulusDeduction +
			", norm=" + norm +
			", familyCost=" + familyCost +
			", commonHouseholdCost=" + commonHouseholdCost +
			", expenses=" + expenses +
			", sum=" + sum +
			", specialExpenses=" + specialExpenses +
			", result=" + result +
			'}';
	}
}
