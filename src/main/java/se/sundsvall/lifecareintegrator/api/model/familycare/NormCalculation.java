package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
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

	@Schema(description = "Lifecare's summary of the calculation")
	private NormCalculationSummary summary;

	@Schema(description = "The household's members")
	private List<NormCalculationMember> members;

	@Schema(description = "The incomes")
	private List<NormCalculationIncome> incomes;

	@Schema(description = "The expenses (utgifter)")
	private List<NormCalculationExpense> expenses;

	@Schema(description = "The special expenses (levnadskostnader i övrigt)")
	private List<NormCalculationExpense> specialExpenses;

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

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculation that = (NormCalculation) o;
		return Objects.equals(calculationId, that.calculationId)
			&& Objects.equals(serviceId, that.serviceId)
			&& Objects.equals(normName, that.normName)
			&& Objects.equals(date, that.date)
			&& Objects.equals(startDate, that.startDate)
			&& Objects.equals(endDate, that.endDate)
			&& Objects.equals(finalized, that.finalized)
			&& Objects.equals(updated, that.updated)
			&& Objects.equals(customHouseholdSize, that.customHouseholdSize)
			&& Objects.equals(householdSize, that.householdSize)
			&& Objects.equals(summary, that.summary)
			&& Objects.equals(members, that.members)
			&& Objects.equals(incomes, that.incomes)
			&& Objects.equals(expenses, that.expenses)
			&& Objects.equals(specialExpenses, that.specialExpenses);
	}

	@Override
	public int hashCode() {
		return Objects.hash(calculationId, serviceId, normName, date, startDate, endDate, finalized, updated, customHouseholdSize, householdSize, summary, members, incomes, expenses, specialExpenses);
	}

	@Override
	public String toString() {
		return "NormCalculation{" +
			"calculationId=" + calculationId +
			", serviceId=" + serviceId +
			", normName='" + normName + '\'' +
			", date=" + date +
			", startDate=" + startDate +
			", endDate=" + endDate +
			", finalized=" + finalized +
			", updated='" + updated + '\'' +
			", customHouseholdSize=" + customHouseholdSize +
			", householdSize=" + householdSize +
			", summary=" + summary +
			", members=" + members +
			", incomes=" + incomes +
			", expenses=" + expenses +
			", specialExpenses=" + specialExpenses +
			'}';
	}
}
