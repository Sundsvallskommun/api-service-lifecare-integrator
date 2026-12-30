package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;

/** Calculation/GetAmount's answer: the member's amount for the period. */
public record LifecareCalculatedAmount(BigDecimal amount) {
}
