package se.sundsvall.lifecareintegrator.integration.db.model;

/**
 * The id namespace an object's id is unique within, which is the care area of the call that gave the object out.
 * FamilyCare and ProfessionalWeb read the same family care data with the same ids, so both log under
 * {@code FAMILY_CARE} and an object's history stays under one key whichever API read it. SoL and LSS have ids of their
 * own, so elderly care is split.
 */
public enum AccessSource {
	FAMILY_CARE,
	ELDERLY_CARE_SOL,
	ELDERLY_CARE_LSS
}
