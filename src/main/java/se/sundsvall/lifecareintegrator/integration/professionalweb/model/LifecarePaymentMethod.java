package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A payment method a service offers. */
public record LifecarePaymentMethod(Integer paymentCode, String payment, Boolean inUse, Boolean localNumberEnabled, Boolean localNumberMandatory) {
}
