package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import se.sundsvall.lifecareintegrator.api.model.common.Decision;
import se.sundsvall.lifecareintegrator.api.model.familycare.Actualisation;
import se.sundsvall.lifecareintegrator.api.model.familycare.Calculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.CalculationPerson;
import se.sundsvall.lifecareintegrator.api.model.familycare.CaseService;
import se.sundsvall.lifecareintegrator.api.model.familycare.Contact;
import se.sundsvall.lifecareintegrator.api.model.familycare.Execution;
import se.sundsvall.lifecareintegrator.api.model.familycare.FamilyCareDecisionDetails;
import se.sundsvall.lifecareintegrator.api.model.familycare.Investigation;
import se.sundsvall.lifecareintegrator.api.model.familycare.Payment;
import se.sundsvall.lifecareintegrator.api.model.familycare.RelatedPerson;
import se.sundsvall.lifecareintegrator.api.model.familycare.ResourceAllocation;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.LAW_SOL;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.SOURCE_FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.EXECUTION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.INVESTIGATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.RESOURCE_ALLOCATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_LSS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_SOL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

/**
 * Turns what a family care or elderly care read gives out into the objects the access log records. Every object
 * carries the partyId of the person the read asked for.
 */
public final class AccessedObjectMapper {

	private AccessedObjectMapper() {}

	public static List<AccessedObject> toAccessedObjects(final List<Decision> decisions, final String partyId) {
		return decisions.stream()
			.flatMap(decision -> toAccessedObjects(decision, partyId))
			.toList();
	}

	/** SFB decisions come from the LSS source, so every elderly care decision that is not SoL is LSS. */
	static Stream<AccessedObject> toAccessedObjects(final Decision decision, final String partyId) {
		final var details = Optional.ofNullable(decision.getFamilyCareDetails());
		final var serviceId = details.map(FamilyCareDecisionDetails::getServiceId).map(String::valueOf).orElse(null);
		final var decisionObject = new AccessedObject(toAccessSource(decision), DECISION, decision.getDecisionId(), partyId, serviceId, null);
		final var persons = details.map(FamilyCareDecisionDetails::getPersons).orElse(List.of()).stream()
			.map(RelatedPerson::getPartyId)
			.filter(Objects::nonNull)
			.map(personPartyId -> toPerson(personPartyId, partyId));
		return Stream.concat(Stream.of(decisionObject), persons);
	}

	public static List<AccessedObject> toActualisationObjects(final List<Actualisation> actualisations, final String partyId) {
		return actualisations.stream()
			.map(actualisation -> toFamilyCareObject(ACTUALISATION, actualisation.getId(), partyId, actualisation.getServiceId()))
			.toList();
	}

	public static List<AccessedObject> toCalculationObjects(final List<Calculation> calculations, final String partyId) {
		return calculations.stream()
			.flatMap(calculation -> Stream.concat(
				Stream.of(toFamilyCareObject(CALCULATION, calculation.getId(), partyId, calculation.getServiceId())),
				calculation.getPersons().stream()
					.map(CalculationPerson::getPartyId)
					.filter(Objects::nonNull)
					.map(personPartyId -> toPerson(personPartyId, partyId))))
			.toList();
	}

	public static List<AccessedObject> toPaymentObjects(final List<Payment> payments, final String partyId) {
		return payments.stream()
			.map(payment -> toFamilyCareObject(PAYMENT, payment.getId(), partyId, payment.getServiceId()))
			.toList();
	}

	public static List<AccessedObject> toInvestigationObjects(final List<Investigation> investigations, final String partyId) {
		return investigations.stream()
			.map(investigation -> toFamilyCareObject(INVESTIGATION, investigation.getId(), partyId, null))
			.toList();
	}

	public static List<AccessedObject> toServiceObjects(final List<CaseService> services, final String partyId) {
		return services.stream()
			.map(service -> toFamilyCareObject(SERVICE, service.getId(), partyId, service.getId()))
			.toList();
	}

	public static List<AccessedObject> toExecutionObjects(final List<Execution> executions, final String partyId) {
		return executions.stream()
			.map(execution -> toFamilyCareObject(EXECUTION, execution.getId(), partyId, null))
			.toList();
	}

	public static List<AccessedObject> toResourceAllocationObjects(final List<ResourceAllocation> resourceAllocations, final String partyId) {
		return resourceAllocations.stream()
			.map(resourceAllocation -> toFamilyCareObject(RESOURCE_ALLOCATION, resourceAllocation.getId(), partyId, resourceAllocation.getServiceId()))
			.toList();
	}

	public static List<AccessedObject> toContactObjects(final List<Contact> contacts, final String partyId) {
		return contacts.stream()
			.map(contact -> new AccessedObject(FAMILY_CARE, CONTACT, contact.getId(), partyId, null, null))
			.toList();
	}

	private static AccessSource toAccessSource(final Decision decision) {
		if (SOURCE_FAMILY_CARE.equals(decision.getSource())) {
			return FAMILY_CARE;
		}
		if (LAW_SOL.equals(decision.getLaw())) {
			return ELDERLY_CARE_SOL;
		}
		return ELDERLY_CARE_LSS;
	}

	private static AccessedObject toFamilyCareObject(final AccessObjectType type, final Integer id, final String partyId, final Integer serviceId) {
		return new AccessedObject(FAMILY_CARE, type, String.valueOf(id), partyId, Optional.ofNullable(serviceId).map(String::valueOf).orElse(null), null);
	}

	private static AccessedObject toPerson(final String personPartyId, final String partyId) {
		return new AccessedObject(FAMILY_CARE, PERSON, personPartyId, partyId, null, null);
	}
}
