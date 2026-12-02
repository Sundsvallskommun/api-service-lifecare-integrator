package se.sundsvall.lifecareintegrator.integration.db.model;

/** What a read of a service or a person actually showed, when it was not the object itself. */
public enum AccessView {
	ACTUALISATION_PROPOSAL,
	CALCULATION_PROPOSAL,
	DECISION_PROPOSAL,
	DOCUMENT_PROPOSAL,
	HOUSEHOLD,
	JOURNAL_NOTE_PROPOSAL,
	PAYMENT_PROPOSAL,
	REMINDER_PROPOSAL
}
