package se.sundsvall.lifecareintegrator.integration.db.model;

/** The care area of the call that gave the object out. FamilyCare and ProfessionalWeb share {@code FAMILY_CARE}. */
public enum AccessSource {
	FAMILY_CARE,
	ELDERLY_CARE_SOL,
	ELDERLY_CARE_LSS
}
