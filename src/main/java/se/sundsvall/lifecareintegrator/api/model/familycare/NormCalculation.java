package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "A normberäkning as Lifecare holds and counts it")
public class NormCalculation {

	@Schema(description = "The calculation's id in Lifecare", examples = "54321")
	private Integer calculationId;

	@Schema(description = "The service (insats) the calculation is on", examples = "24")
	private Integer serviceId;

	@Schema(description = "The norm's id in Lifecare", examples = "6")
	private Integer normId;

	@Schema(description = "The norm's name", examples = "Riksnorm")
	private String normName;

	@Schema(description = "The calculation date", examples = "2026-05-02")
	@DateTimeFormat(iso = DATE)
	private LocalDate date;

	@Schema(description = "The first day of the period", examples = "2026-05-01")
	@DateTimeFormat(iso = DATE)
	private LocalDate startDate;

	@Schema(description = "The last day of the period", examples = "2026-05-31")
	@DateTimeFormat(iso = DATE)
	private LocalDate endDate;

	@Schema(description = "Whether the calculation is saved as final", examples = "false")
	private Boolean finalized;

	@Schema(description = "When Lifecare last saved the calculation, as Lifecare writes it", examples = "2026-05-02T10:15:00")
	private String updated;

	@Schema(description = "Whether the household has a size of its own", examples = "false")
	private Boolean customHouseholdSize;

	@Schema(description = "The household size the shared costs are counted on", examples = "3")
	private Integer householdSize;

	@Schema(description = "Whether the applicant has jobbstimulans in the period", examples = "false")
	private Boolean applicantJobStimulus;

	@Schema(description = "Whether the co-applicant has jobbstimulans in the period", examples = "false")
	private Boolean coApplicantJobStimulus;

	@Schema(description = "What Lifecare counts as the shared costs of a household of the size", examples = "2030")
	private BigDecimal amountForHouseholdSize;

	@Schema(description = "The household's share of the shared costs Lifecare counted, by the members in the household", examples = "1015")
	private BigDecimal commonHouseholdCost;

	@Schema(description = "The sum of the incomes Lifecare counted", examples = "5600")
	private BigDecimal incomeSum;

	@Schema(description = "The sum of the expenses Lifecare counted", examples = "5000")
	private BigDecimal expenseSum;

	@Schema(description = "The sum of the special expenses Lifecare counted", examples = "300")
	private BigDecimal specialExpenseSum;

	@Schema(description = "Lifecare's summary of the calculation. Absent when Lifecare gives none, as for a calculation read to be changed")
	private NormCalculationSummary summary;

	@Schema(description = "The household's members")
	private List<NormCalculationMember> members;

	@Schema(description = "The incomes")
	private List<NormCalculationIncome> incomes;

	@Schema(description = "The expenses (utgifter)")
	private List<NormCalculationExpense> expenses;

	@Schema(description = "The special expenses (levnadskostnader i övrigt)")
	private List<NormCalculationExpense> specialExpenses;

	@Schema(description = "What a change may name: the norms, norm rows and types Lifecare offers. Absent in the answer to a create")
	private NormCalculationCatalogue catalogue;

	public static NormCalculation create() {
		return new NormCalculation();
	}

	public Integer getCalculationId() {
		return calculationId;
	}

	public void setCalculationId(final Integer calculationId) {
		this.calculationId = calculationId;
	}

	public NormCalculation withCalculationId(final Integer calculationId) {
		this.calculationId = calculationId;
		return this;
	}

	public Integer getServiceId() {
		return serviceId;
	}

	public void setServiceId(final Integer serviceId) {
		this.serviceId = serviceId;
	}

	public NormCalculation withServiceId(final Integer serviceId) {
		this.serviceId = serviceId;
		return this;
	}

	public Integer getNormId() {
		return normId;
	}

	public void setNormId(final Integer normId) {
		this.normId = normId;
	}

	public NormCalculation withNormId(final Integer normId) {
		this.normId = normId;
		return this;
	}

	public String getNormName() {
		return normName;
	}

	public void setNormName(final String normName) {
		this.normName = normName;
	}

	public NormCalculation withNormName(final String normName) {
		this.normName = normName;
		return this;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(final LocalDate date) {
		this.date = date;
	}

	public NormCalculation withDate(final LocalDate date) {
		this.date = date;
		return this;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(final LocalDate startDate) {
		this.startDate = startDate;
	}

	public NormCalculation withStartDate(final LocalDate startDate) {
		this.startDate = startDate;
		return this;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public void setEndDate(final LocalDate endDate) {
		this.endDate = endDate;
	}

	public NormCalculation withEndDate(final LocalDate endDate) {
		this.endDate = endDate;
		return this;
	}

	public Boolean getFinalized() {
		return finalized;
	}

	public void setFinalized(final Boolean finalized) {
		this.finalized = finalized;
	}

	public NormCalculation withFinalized(final Boolean finalized) {
		this.finalized = finalized;
		return this;
	}

	public String getUpdated() {
		return updated;
	}

	public void setUpdated(final String updated) {
		this.updated = updated;
	}

	public NormCalculation withUpdated(final String updated) {
		this.updated = updated;
		return this;
	}

	public Boolean getCustomHouseholdSize() {
		return customHouseholdSize;
	}

	public void setCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
	}

	public NormCalculation withCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
		return this;
	}

	public Integer getHouseholdSize() {
		return householdSize;
	}

	public void setHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
	}

	public NormCalculation withHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
		return this;
	}

	public Boolean getApplicantJobStimulus() {
		return applicantJobStimulus;
	}

	public void setApplicantJobStimulus(final Boolean applicantJobStimulus) {
		this.applicantJobStimulus = applicantJobStimulus;
	}

	public NormCalculation withApplicantJobStimulus(final Boolean applicantJobStimulus) {
		this.applicantJobStimulus = applicantJobStimulus;
		return this;
	}

	public Boolean getCoApplicantJobStimulus() {
		return coApplicantJobStimulus;
	}

	public void setCoApplicantJobStimulus(final Boolean coApplicantJobStimulus) {
		this.coApplicantJobStimulus = coApplicantJobStimulus;
	}

	public NormCalculation withCoApplicantJobStimulus(final Boolean coApplicantJobStimulus) {
		this.coApplicantJobStimulus = coApplicantJobStimulus;
		return this;
	}

	public BigDecimal getAmountForHouseholdSize() {
		return amountForHouseholdSize;
	}

	public void setAmountForHouseholdSize(final BigDecimal amountForHouseholdSize) {
		this.amountForHouseholdSize = amountForHouseholdSize;
	}

	public NormCalculation withAmountForHouseholdSize(final BigDecimal amountForHouseholdSize) {
		this.amountForHouseholdSize = amountForHouseholdSize;
		return this;
	}

	public BigDecimal getCommonHouseholdCost() {
		return commonHouseholdCost;
	}

	public void setCommonHouseholdCost(final BigDecimal commonHouseholdCost) {
		this.commonHouseholdCost = commonHouseholdCost;
	}

	public NormCalculation withCommonHouseholdCost(final BigDecimal commonHouseholdCost) {
		this.commonHouseholdCost = commonHouseholdCost;
		return this;
	}

	public BigDecimal getIncomeSum() {
		return incomeSum;
	}

	public void setIncomeSum(final BigDecimal incomeSum) {
		this.incomeSum = incomeSum;
	}

	public NormCalculation withIncomeSum(final BigDecimal incomeSum) {
		this.incomeSum = incomeSum;
		return this;
	}

	public BigDecimal getExpenseSum() {
		return expenseSum;
	}

	public void setExpenseSum(final BigDecimal expenseSum) {
		this.expenseSum = expenseSum;
	}

	public NormCalculation withExpenseSum(final BigDecimal expenseSum) {
		this.expenseSum = expenseSum;
		return this;
	}

	public BigDecimal getSpecialExpenseSum() {
		return specialExpenseSum;
	}

	public void setSpecialExpenseSum(final BigDecimal specialExpenseSum) {
		this.specialExpenseSum = specialExpenseSum;
	}

	public NormCalculation withSpecialExpenseSum(final BigDecimal specialExpenseSum) {
		this.specialExpenseSum = specialExpenseSum;
		return this;
	}

	public NormCalculationSummary getSummary() {
		return summary;
	}

	public void setSummary(final NormCalculationSummary summary) {
		this.summary = summary;
	}

	public NormCalculation withSummary(final NormCalculationSummary summary) {
		this.summary = summary;
		return this;
	}

	public List<NormCalculationMember> getMembers() {
		return members;
	}

	public void setMembers(final List<NormCalculationMember> members) {
		this.members = members;
	}

	public NormCalculation withMembers(final List<NormCalculationMember> members) {
		this.members = members;
		return this;
	}

	public List<NormCalculationIncome> getIncomes() {
		return incomes;
	}

	public void setIncomes(final List<NormCalculationIncome> incomes) {
		this.incomes = incomes;
	}

	public NormCalculation withIncomes(final List<NormCalculationIncome> incomes) {
		this.incomes = incomes;
		return this;
	}

	public List<NormCalculationExpense> getExpenses() {
		return expenses;
	}

	public void setExpenses(final List<NormCalculationExpense> expenses) {
		this.expenses = expenses;
	}

	public NormCalculation withExpenses(final List<NormCalculationExpense> expenses) {
		this.expenses = expenses;
		return this;
	}

	public List<NormCalculationExpense> getSpecialExpenses() {
		return specialExpenses;
	}

	public void setSpecialExpenses(final List<NormCalculationExpense> specialExpenses) {
		this.specialExpenses = specialExpenses;
	}

	public NormCalculation withSpecialExpenses(final List<NormCalculationExpense> specialExpenses) {
		this.specialExpenses = specialExpenses;
		return this;
	}

	public NormCalculationCatalogue getCatalogue() {
		return catalogue;
	}

	public void setCatalogue(final NormCalculationCatalogue catalogue) {
		this.catalogue = catalogue;
	}

	public NormCalculation withCatalogue(final NormCalculationCatalogue catalogue) {
		this.catalogue = catalogue;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculation that = (NormCalculation) o;
		return Objects.equals(calculationId, that.calculationId)
			&& Objects.equals(serviceId, that.serviceId)
			&& Objects.equals(normId, that.normId)
			&& Objects.equals(normName, that.normName)
			&& Objects.equals(date, that.date)
			&& Objects.equals(startDate, that.startDate)
			&& Objects.equals(endDate, that.endDate)
			&& Objects.equals(finalized, that.finalized)
			&& Objects.equals(updated, that.updated)
			&& Objects.equals(customHouseholdSize, that.customHouseholdSize)
			&& Objects.equals(householdSize, that.householdSize)
			&& Objects.equals(applicantJobStimulus, that.applicantJobStimulus)
			&& Objects.equals(coApplicantJobStimulus, that.coApplicantJobStimulus)
			&& Objects.equals(amountForHouseholdSize, that.amountForHouseholdSize)
			&& Objects.equals(commonHouseholdCost, that.commonHouseholdCost)
			&& Objects.equals(incomeSum, that.incomeSum)
			&& Objects.equals(expenseSum, that.expenseSum)
			&& Objects.equals(specialExpenseSum, that.specialExpenseSum)
			&& Objects.equals(summary, that.summary)
			&& Objects.equals(members, that.members)
			&& Objects.equals(incomes, that.incomes)
			&& Objects.equals(expenses, that.expenses)
			&& Objects.equals(specialExpenses, that.specialExpenses)
			&& Objects.equals(catalogue, that.catalogue);
	}

	@Override
	public int hashCode() {
		return Objects.hash(calculationId, serviceId, normId, normName, date, startDate, endDate, finalized, updated, customHouseholdSize, householdSize, applicantJobStimulus, coApplicantJobStimulus, amountForHouseholdSize, commonHouseholdCost, incomeSum,
			expenseSum, specialExpenseSum, summary, members, incomes,
			expenses, specialExpenses, catalogue);
	}

	@Override
	public String toString() {
		return "NormCalculation{" +
			"calculationId=" + calculationId +
			", serviceId=" + serviceId +
			", normId=" + normId +
			", normName='" + normName + '\'' +
			", date=" + date +
			", startDate=" + startDate +
			", endDate=" + endDate +
			", finalized=" + finalized +
			", updated='" + updated + '\'' +
			", customHouseholdSize=" + customHouseholdSize +
			", householdSize=" + householdSize +
			", applicantJobStimulus=" + applicantJobStimulus +
			", coApplicantJobStimulus=" + coApplicantJobStimulus +
			", amountForHouseholdSize=" + amountForHouseholdSize +
			", commonHouseholdCost=" + commonHouseholdCost +
			", incomeSum=" + incomeSum +
			", expenseSum=" + expenseSum +
			", specialExpenseSum=" + specialExpenseSum +
			", summary=" + summary +
			", members=" + members +
			", incomes=" + incomes +
			", expenses=" + expenses +
			", specialExpenses=" + specialExpenses +
			", catalogue=" + catalogue +
			'}';
	}
}
