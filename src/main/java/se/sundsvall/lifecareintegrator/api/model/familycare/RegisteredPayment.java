package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "A payment registered on a service in Lifecare")
public class RegisteredPayment {

	@Schema(description = "The payment's id in Lifecare", examples = "6")
	private Integer id;

	@Schema(description = "The payment date, yyyy-MM-dd", examples = "2026-09-21")
	private String payDate;

	@Schema(description = "The month the payment concerns, yyyy-MM", examples = "2026-09")
	private String concernedMonth;

	@Schema(description = "The amount", examples = "3000")
	private BigDecimal amount;

	@Schema(description = "The name the payment is paid to", examples = "Anna Andersson")
	private String recipient;

	@Schema(description = "The payment method's name", examples = "Bankgiro via Plusgiro")
	private String paymentMethod;

	@Schema(description = "Whether the payment is cancelled", examples = "false")
	private Boolean cancelled;

	@Schema(description = "The payment's status as Lifecare names it", examples = "Utbetald")
	private String status;

	public static RegisteredPayment create() {
		return new RegisteredPayment();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public RegisteredPayment withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getPayDate() {
		return payDate;
	}

	public void setPayDate(final String payDate) {
		this.payDate = payDate;
	}

	public RegisteredPayment withPayDate(final String payDate) {
		this.payDate = payDate;
		return this;
	}

	public String getConcernedMonth() {
		return concernedMonth;
	}

	public void setConcernedMonth(final String concernedMonth) {
		this.concernedMonth = concernedMonth;
	}

	public RegisteredPayment withConcernedMonth(final String concernedMonth) {
		this.concernedMonth = concernedMonth;
		return this;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public RegisteredPayment withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	public String getRecipient() {
		return recipient;
	}

	public void setRecipient(final String recipient) {
		this.recipient = recipient;
	}

	public RegisteredPayment withRecipient(final String recipient) {
		this.recipient = recipient;
		return this;
	}

	public String getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(final String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public RegisteredPayment withPaymentMethod(final String paymentMethod) {
		this.paymentMethod = paymentMethod;
		return this;
	}

	public Boolean getCancelled() {
		return cancelled;
	}

	public void setCancelled(final Boolean cancelled) {
		this.cancelled = cancelled;
	}

	public RegisteredPayment withCancelled(final Boolean cancelled) {
		this.cancelled = cancelled;
		return this;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(final String status) {
		this.status = status;
	}

	public RegisteredPayment withStatus(final String status) {
		this.status = status;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RegisteredPayment that = (RegisteredPayment) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(payDate, that.payDate)
			&& Objects.equals(concernedMonth, that.concernedMonth)
			&& Objects.equals(amount, that.amount)
			&& Objects.equals(recipient, that.recipient)
			&& Objects.equals(paymentMethod, that.paymentMethod)
			&& Objects.equals(cancelled, that.cancelled)
			&& Objects.equals(status, that.status);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, payDate, concernedMonth, amount, recipient, paymentMethod, cancelled, status);
	}

	@Override
	public String toString() {
		return "RegisteredPayment{" +
			"id=" + id +
			", payDate='" + payDate + '\'' +
			", concernedMonth='" + concernedMonth + '\'' +
			", amount=" + amount +
			", recipient='" + recipient + '\'' +
			", paymentMethod='" + paymentMethod + '\'' +
			", cancelled=" + cancelled +
			", status='" + status + '\'' +
			'}';
	}
}
