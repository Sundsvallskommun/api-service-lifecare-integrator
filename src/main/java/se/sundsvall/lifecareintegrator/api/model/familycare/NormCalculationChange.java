package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import java.util.Objects;

@Schema(description = "At most one change to a normberäkning. Without one the calculation is counted and saved again")
public class NormCalculationChange {

	@Schema(description = "A change to the norm or household size")
	@Valid
	private NormCalculationHeaderChange header;

	@Schema(description = "An income row to add, change or remove")
	@Valid
	private NormCalculationIncomeChange income;

	@Schema(description = "An expense row to add, change or remove")
	@Valid
	private NormCalculationExpenseChange expense;

	@Schema(description = "A change to a member's days and norm row")
	@Valid
	private NormCalculationMemberChange member;

	@Schema(description = "Whether to save the calculation as final, after which Lifecare allows no change", examples = "false")
	private Boolean finalize;

	public static NormCalculationChange create() {
		return new NormCalculationChange();
	}

	public NormCalculationHeaderChange getHeader() {
		return header;
	}

	public void setHeader(final NormCalculationHeaderChange header) {
		this.header = header;
	}

	public NormCalculationChange withHeader(final NormCalculationHeaderChange header) {
		this.header = header;
		return this;
	}

	public NormCalculationIncomeChange getIncome() {
		return income;
	}

	public void setIncome(final NormCalculationIncomeChange income) {
		this.income = income;
	}

	public NormCalculationChange withIncome(final NormCalculationIncomeChange income) {
		this.income = income;
		return this;
	}

	public NormCalculationExpenseChange getExpense() {
		return expense;
	}

	public void setExpense(final NormCalculationExpenseChange expense) {
		this.expense = expense;
	}

	public NormCalculationChange withExpense(final NormCalculationExpenseChange expense) {
		this.expense = expense;
		return this;
	}

	public NormCalculationMemberChange getMember() {
		return member;
	}

	public void setMember(final NormCalculationMemberChange member) {
		this.member = member;
	}

	public NormCalculationChange withMember(final NormCalculationMemberChange member) {
		this.member = member;
		return this;
	}

	public Boolean getFinalize() {
		return finalize;
	}

	public void setFinalize(final Boolean finalize) {
		this.finalize = finalize;
	}

	public NormCalculationChange withFinalize(final Boolean finalize) {
		this.finalize = finalize;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationChange that = (NormCalculationChange) o;
		return Objects.equals(header, that.header)
			&& Objects.equals(income, that.income)
			&& Objects.equals(expense, that.expense)
			&& Objects.equals(member, that.member)
			&& Objects.equals(finalize, that.finalize);
	}

	@Override
	public int hashCode() {
		return Objects.hash(header, income, expense, member, finalize);
	}

	@Override
	public String toString() {
		return "NormCalculationChange{" +
			"header=" + header +
			", income=" + income +
			", expense=" + expense +
			", member=" + member +
			", finalize=" + finalize +
			'}';
	}
}
