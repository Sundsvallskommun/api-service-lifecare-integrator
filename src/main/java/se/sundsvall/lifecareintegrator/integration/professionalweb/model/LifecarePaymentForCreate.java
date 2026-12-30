package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** Lifecare's proposal for a new payment on a service (Payment/GetPaymentForCreate). */
public record LifecarePaymentForCreate(
	LifecarePayment payment,
	List<LifecarePayee> payees,
	List<LifecarePaymentMethod> paymentMethods,
	List<LifecarePaymentConcernMonth> paymentConcernMonths,
	List<LifecareBalance> balances) {
}
