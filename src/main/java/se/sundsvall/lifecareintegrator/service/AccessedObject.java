package se.sundsvall.lifecareintegrator.service;

import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessView;

import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

/**
 * A Lifecare object that a call gave out or changed, as it is written to the access log.
 *
 * @param source    the care area of the call
 * @param type      the kind of object
 * @param objectId  the object's id in Lifecare, or the partyId for a person
 * @param partyId   the person the data is about, when the call names them
 * @param serviceId the service the object belongs to, when known
 * @param view      what a read of a service or person showed, when it was not the object itself
 */
public record AccessedObject(AccessSource source, AccessObjectType type, String objectId, String partyId, String serviceId, AccessView view) {

	public static AccessedObject toFamilyCarePerson(final String partyId) {
		return toFamilyCarePerson(partyId, null);
	}

	public static AccessedObject toFamilyCarePerson(final String partyId, final AccessView view) {
		return new AccessedObject(FAMILY_CARE, PERSON, partyId, partyId, null, view);
	}
}
