package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;

/** A posting row of a payment, with the purpose the amount is booked on. */
public class LifecarePosting extends LifecareObject {

	private Integer purpose;

	private String purposeText;

	private BigDecimal amount;

	public Integer getPurpose() {
		return purpose;
	}

	public void setPurpose(final Integer purpose) {
		this.purpose = purpose;
	}

	public String getPurposeText() {
		return purposeText;
	}

	public void setPurposeText(final String purposeText) {
		this.purposeText = purposeText;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}
}
