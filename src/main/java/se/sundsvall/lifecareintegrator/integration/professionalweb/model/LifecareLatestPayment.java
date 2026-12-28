package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;

/** A payment registered on a service (Payment/GetLatestPayments). */
public class LifecareLatestPayment {

	private Integer paymentId;

	private String payDate;

	private String concernedMonth;

	private BigDecimal amount;

	private String accountNumber;

	private String name;

	private String paymentMethodText;

	private String statusText;

	private String cancellationDate;

	public Integer getPaymentId() {
		return paymentId;
	}

	public void setPaymentId(final Integer paymentId) {
		this.paymentId = paymentId;
	}

	public String getPayDate() {
		return payDate;
	}

	public void setPayDate(final String payDate) {
		this.payDate = payDate;
	}

	public String getConcernedMonth() {
		return concernedMonth;
	}

	public void setConcernedMonth(final String concernedMonth) {
		this.concernedMonth = concernedMonth;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public void setAccountNumber(final String accountNumber) {
		this.accountNumber = accountNumber;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getPaymentMethodText() {
		return paymentMethodText;
	}

	public void setPaymentMethodText(final String paymentMethodText) {
		this.paymentMethodText = paymentMethodText;
	}

	public String getStatusText() {
		return statusText;
	}

	public void setStatusText(final String statusText) {
		this.statusText = statusText;
	}

	public String getCancellationDate() {
		return cancellationDate;
	}

	public void setCancellationDate(final String cancellationDate) {
		this.cancellationDate = cancellationDate;
	}
}
