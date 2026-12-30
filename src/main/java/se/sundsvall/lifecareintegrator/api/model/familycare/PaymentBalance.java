package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "A balance of a service")
public class PaymentBalance {

	@Schema(description = "The balance's name", examples = "Ek. Bistånd")
	private String name;

	@Schema(description = "The amount decided", examples = "4000")
	private BigDecimal approvedAmount;

	@Schema(description = "The amount paid or on its way", examples = "1000")
	private BigDecimal bookedAmount;

	@Schema(description = "The amount left to pay", examples = "3000")
	private BigDecimal balanceAmount;

	public static PaymentBalance create() {
		return new PaymentBalance();
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public PaymentBalance withName(final String name) {
		this.name = name;
		return this;
	}

	public BigDecimal getApprovedAmount() {
		return approvedAmount;
	}

	public void setApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
	}

	public PaymentBalance withApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
		return this;
	}

	public BigDecimal getBookedAmount() {
		return bookedAmount;
	}

	public void setBookedAmount(final BigDecimal bookedAmount) {
		this.bookedAmount = bookedAmount;
	}

	public PaymentBalance withBookedAmount(final BigDecimal bookedAmount) {
		this.bookedAmount = bookedAmount;
		return this;
	}

	public BigDecimal getBalanceAmount() {
		return balanceAmount;
	}

	public void setBalanceAmount(final BigDecimal balanceAmount) {
		this.balanceAmount = balanceAmount;
	}

	public PaymentBalance withBalanceAmount(final BigDecimal balanceAmount) {
		this.balanceAmount = balanceAmount;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentBalance that = (PaymentBalance) o;
		return Objects.equals(name, that.name)
			&& Objects.equals(approvedAmount, that.approvedAmount)
			&& Objects.equals(bookedAmount, that.bookedAmount)
			&& Objects.equals(balanceAmount, that.balanceAmount);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, approvedAmount, bookedAmount, balanceAmount);
	}

	@Override
	public String toString() {
		return "PaymentBalance{" +
			"name='" + name + '\'' +
			", approvedAmount=" + approvedAmount +
			", bookedAmount=" + bookedAmount +
			", balanceAmount=" + balanceAmount +
			'}';
	}
}
