package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** Lifecare's proposal for a new payment on a service (Payment/GetPaymentForCreate). */
public class LifecarePaymentForCreate {

	private LifecarePayment payment;

	private List<LifecarePayee> payees;

	private List<LifecarePaymentMethod> paymentMethods;

	private List<LifecarePaymentConcernMonth> paymentConcernMonths;

	private List<LifecareBalance> balances;

	public LifecarePayment getPayment() {
		return payment;
	}

	public void setPayment(final LifecarePayment payment) {
		this.payment = payment;
	}

	public List<LifecarePayee> getPayees() {
		return payees;
	}

	public void setPayees(final List<LifecarePayee> payees) {
		this.payees = payees;
	}

	public List<LifecarePaymentMethod> getPaymentMethods() {
		return paymentMethods;
	}

	public void setPaymentMethods(final List<LifecarePaymentMethod> paymentMethods) {
		this.paymentMethods = paymentMethods;
	}

	public List<LifecarePaymentConcernMonth> getPaymentConcernMonths() {
		return paymentConcernMonths;
	}

	public void setPaymentConcernMonths(final List<LifecarePaymentConcernMonth> paymentConcernMonths) {
		this.paymentConcernMonths = paymentConcernMonths;
	}

	public List<LifecareBalance> getBalances() {
		return balances;
	}

	public void setBalances(final List<LifecareBalance> balances) {
		this.balances = balances;
	}
}
