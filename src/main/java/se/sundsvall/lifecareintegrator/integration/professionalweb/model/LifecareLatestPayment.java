package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;

/** A payment registered on a service (Payment/GetLatestPayments). */
public record LifecareLatestPayment(
	Integer paymentId,
	String payDate,
	String concernedMonth,
	BigDecimal amount,
	String accountNumber,
	String name,
	String paymentMethodText,
	String statusText,
	String cancellationDate) {
}
