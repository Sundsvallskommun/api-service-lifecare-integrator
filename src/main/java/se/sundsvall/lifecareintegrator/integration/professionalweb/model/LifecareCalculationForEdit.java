package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * A normberäkning with what it may name, as Calculation/GetCalculationForEdit hands it out for edit and
 * Calculation/GetProposalService proposes a new one.
 */
public record LifecareCalculationForEdit(
	LifecareCalculation calculation,
	List<LifecareCatalogueNorm> norms,
	List<LifecareCalculationType> incomeTypes,
	List<LifecareCalculationType> expenseTypes,
	List<LifecareCalculationType> specialExpenseTypes) {
}
