package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "Values to start a new payment from")
public class PaymentProposal {

	@Schema(description = "Lifecare's proposed payment date, yyyy-MM-dd", examples = "2026-09-21")
	private String paymentDate;

	@Schema(description = "What is left on the balances, when it is above 0", examples = "3000")
	private BigDecimal amount;

	@Schema(description = "The active payee whose account the service's latest payment that stands was paid to", examples = "2")
	private Integer payeeId;

	public static PaymentProposal create() {
		return new PaymentProposal();
	}

	public String getPaymentDate() {
		return paymentDate;
	}

	public void setPaymentDate(final String paymentDate) {
		this.paymentDate = paymentDate;
	}

	public PaymentProposal withPaymentDate(final String paymentDate) {
		this.paymentDate = paymentDate;
		return this;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public PaymentProposal withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	public Integer getPayeeId() {
		return payeeId;
	}

	public void setPayeeId(final Integer payeeId) {
		this.payeeId = payeeId;
	}

	public PaymentProposal withPayeeId(final Integer payeeId) {
		this.payeeId = payeeId;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentProposal that = (PaymentProposal) o;
		return Objects.equals(paymentDate, that.paymentDate)
			&& Objects.equals(amount, that.amount)
			&& Objects.equals(payeeId, that.payeeId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(paymentDate, amount, payeeId);
	}

	@Override
	public String toString() {
		return "PaymentProposal{" +
			"paymentDate='" + paymentDate + '\'' +
			", amount=" + amount +
			", payeeId=" + payeeId +
			'}';
	}
}
