package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "A normberäkning to create in Lifecare from business values and catalogue names. The service places the members on the norm and counts the amounts.")
public class CreateNormCalculationRequest {

	@Schema(description = "The norm's name in Lifecare's catalogue, compared trimmed and ignoring case. Left out, Lifecare's proposed norm is kept", examples = "Riksnorm")
	private String normName;

	@Schema(description = "The first day of the period", examples = "2026-05-01")
	@NotNull
	@DateTimeFormat(iso = DATE)
	private LocalDate fromDate;

	@Schema(description = "The last day of the period", examples = "2026-05-31")
	@NotNull
	@DateTimeFormat(iso = DATE)
	private LocalDate toDate;

	@Schema(description = "Whether the household has a size of its own instead of the members counted", examples = "false")
	private Boolean customHouseholdSize;

	@Schema(description = "The household's own size, required when customHouseholdSize is true", examples = "3")
	@Positive
	private Integer householdSize;

	@Schema(description = "The household's members, matched on Lifecare's members by person")
	@NotEmpty
	@Valid
	private List<NormCalculationMemberRequest> members;

	@Schema(description = "The incomes. Rows of the same type are added together")
	@Valid
	private List<NormCalculationIncomeRequest> incomes;

	@Schema(description = "The expenses (utgifter). Rows of the same type are added together")
	@Valid
	private List<NormCalculationExpenseRequest> expenses;

	@Schema(description = "The special expenses (levnadskostnader i övrigt). Rows of the same type are added together")
	@Valid
	private List<NormCalculationExpenseRequest> specialExpenses;

	@Schema(description = "Whether to save the calculation as final, after which Lifecare allows no change", examples = "false")
	private Boolean finalize;

	public static CreateNormCalculationRequest create() {
		return new CreateNormCalculationRequest();
	}

	public String getNormName() {
		return normName;
	}

	public void setNormName(final String normName) {
		this.normName = normName;
	}

	public CreateNormCalculationRequest withNormName(final String normName) {
		this.normName = normName;
		return this;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public void setFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
	}

	public CreateNormCalculationRequest withFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
		return this;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public void setToDate(final LocalDate toDate) {
		this.toDate = toDate;
	}

	public CreateNormCalculationRequest withToDate(final LocalDate toDate) {
		this.toDate = toDate;
		return this;
	}

	public Boolean getCustomHouseholdSize() {
		return customHouseholdSize;
	}

	public void setCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
	}

	public CreateNormCalculationRequest withCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
		return this;
	}

	public Integer getHouseholdSize() {
		return householdSize;
	}

	public void setHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
	}

	public CreateNormCalculationRequest withHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
		return this;
	}

	public List<NormCalculationMemberRequest> getMembers() {
		return members;
	}

	public void setMembers(final List<NormCalculationMemberRequest> members) {
		this.members = members;
	}

	public CreateNormCalculationRequest withMembers(final List<NormCalculationMemberRequest> members) {
		this.members = members;
		return this;
	}

	public List<NormCalculationIncomeRequest> getIncomes() {
		return incomes;
	}

	public void setIncomes(final List<NormCalculationIncomeRequest> incomes) {
		this.incomes = incomes;
	}

	public CreateNormCalculationRequest withIncomes(final List<NormCalculationIncomeRequest> incomes) {
		this.incomes = incomes;
		return this;
	}

	public List<NormCalculationExpenseRequest> getExpenses() {
		return expenses;
	}

	public void setExpenses(final List<NormCalculationExpenseRequest> expenses) {
		this.expenses = expenses;
	}

	public CreateNormCalculationRequest withExpenses(final List<NormCalculationExpenseRequest> expenses) {
		this.expenses = expenses;
		return this;
	}

	public List<NormCalculationExpenseRequest> getSpecialExpenses() {
		return specialExpenses;
	}

	public void setSpecialExpenses(final List<NormCalculationExpenseRequest> specialExpenses) {
		this.specialExpenses = specialExpenses;
	}

	public CreateNormCalculationRequest withSpecialExpenses(final List<NormCalculationExpenseRequest> specialExpenses) {
		this.specialExpenses = specialExpenses;
		return this;
	}

	public Boolean getFinalize() {
		return finalize;
	}

	public void setFinalize(final Boolean finalize) {
		this.finalize = finalize;
	}

	public CreateNormCalculationRequest withFinalize(final Boolean finalize) {
		this.finalize = finalize;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateNormCalculationRequest that = (CreateNormCalculationRequest) o;
		return Objects.equals(normName, that.normName)
			&& Objects.equals(fromDate, that.fromDate)
			&& Objects.equals(toDate, that.toDate)
			&& Objects.equals(customHouseholdSize, that.customHouseholdSize)
			&& Objects.equals(householdSize, that.householdSize)
			&& Objects.equals(members, that.members)
			&& Objects.equals(incomes, that.incomes)
			&& Objects.equals(expenses, that.expenses)
			&& Objects.equals(specialExpenses, that.specialExpenses)
			&& Objects.equals(finalize, that.finalize);
	}

	@Override
	public int hashCode() {
		return Objects.hash(normName, fromDate, toDate, customHouseholdSize, householdSize, members, incomes, expenses, specialExpenses, finalize);
	}

	@Override
	public String toString() {
		return "CreateNormCalculationRequest{" +
			"normName='" + normName + '\'' +
			", fromDate=" + fromDate +
			", toDate=" + toDate +
			", customHouseholdSize=" + customHouseholdSize +
			", householdSize=" + householdSize +
			", members=" + members +
			", incomes=" + incomes +
			", expenses=" + expenses +
			", specialExpenses=" + specialExpenses +
			", finalize=" + finalize +
			'}';
	}
}
