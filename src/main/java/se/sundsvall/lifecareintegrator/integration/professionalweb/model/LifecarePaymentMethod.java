package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A payment method a service offers. */
public class LifecarePaymentMethod {

	private Integer paymentCode;

	private String payment;

	private Boolean inUse;

	private Boolean localNumberEnabled;

	private Boolean localNumberMandatory;

	public Integer getPaymentCode() {
		return paymentCode;
	}

	public void setPaymentCode(final Integer paymentCode) {
		this.paymentCode = paymentCode;
	}

	public String getPayment() {
		return payment;
	}

	public void setPayment(final String payment) {
		this.payment = payment;
	}

	public Boolean getInUse() {
		return inUse;
	}

	public void setInUse(final Boolean inUse) {
		this.inUse = inUse;
	}

	public Boolean getLocalNumberEnabled() {
		return localNumberEnabled;
	}

	public void setLocalNumberEnabled(final Boolean localNumberEnabled) {
		this.localNumberEnabled = localNumberEnabled;
	}

	public Boolean getLocalNumberMandatory() {
		return localNumberMandatory;
	}

	public void setLocalNumberMandatory(final Boolean localNumberMandatory) {
		this.localNumberMandatory = localNumberMandatory;
	}
}
