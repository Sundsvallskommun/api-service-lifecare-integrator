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
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;
import se.sundsvall.lifecareintegrator.api.model.familycare.Payment;
import se.sundsvall.lifecareintegrator.api.model.familycare.RelatedPerson;
import se.sundsvall.lifecareintegrator.api.model.familycare.ResourceAllocation;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessView;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static java.util.Collections.emptyList;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.LAW_SOL;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.SOURCE_FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.EXECUTION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.INVESTIGATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.RESOURCE_ALLOCATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_LSS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_SOL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.service.mapper.MapperUtil.toStringValue;

/**
 * Turns what a call gives out or changes into the objects the access log records. The family care and elderly care
 * objects carry the partyId of the person the read asked for. The objects a ProfessionalWeb call names by id carry
 * none, and their ids are read by {@link ProfessionalWebObjectMapper}.
 */
public final class AccessedObjectMapper {

	private static final String ROLE_APPLICANT = "applicant";

	private AccessedObjectMapper() {}

	public static List<AccessedObject> toDecisionObjects(final List<Decision> decisions, final String partyId) {
		return decisions.stream()
			.flatMap(decision -> toDecisionAndPersonObjects(decision, partyId))
			.toList();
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
				Optional.ofNullable(calculation.getPersons()).orElse(emptyList()).stream()
					.map(CalculationPerson::getPartyId)
					.filter(Objects::nonNull)
					.map(personPartyId -> toPersonObject(personPartyId, partyId, null))))
			.toList();
	}

	/** A normberäkning, logged on its applicant: the member with the role applicant. */
	public static AccessedObject toNormCalculationObject(final NormCalculation calculation) {
		return toFamilyCareObject(CALCULATION, calculation.getCalculationId(), findApplicantPartyId(calculation), calculation.getServiceId());
	}

	/** The normberäkning's members its answer names by partyId. */
	public static List<AccessedObject> toNormCalculationMemberObjects(final NormCalculation calculation) {
		final var applicantPartyId = findApplicantPartyId(calculation);
		return Optional.ofNullable(calculation.getMembers()).orElse(emptyList()).stream()
			.map(NormCalculationMember::getPartyId)
			.filter(Objects::nonNull)
			.map(personPartyId -> toPersonObject(personPartyId, applicantPartyId, null))
			.toList();
	}

	private static String findApplicantPartyId(final NormCalculation calculation) {
		return Optional.ofNullable(calculation.getMembers()).orElse(emptyList()).stream()
			.filter(member -> ROLE_APPLICANT.equals(member.getRole()))
			.map(NormCalculationMember::getPartyId)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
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

	public static AccessedObject toDocumentObject(final String documentId) {
		return new AccessedObject(FAMILY_CARE, DOCUMENT, documentId, null, null, null);
	}

	public static AccessedObject toFamilyCareObject(final AccessObjectType type, final Number id, final String partyId, final Number serviceId) {
		return new AccessedObject(FAMILY_CARE, type, toIdText(id), partyId, toIdText(serviceId), null);
	}

	private static String toIdText(final Number id) {
		return Optional.ofNullable(id).map(String::valueOf).orElse(null);
	}

	/** An object a ProfessionalWeb call names by its id, which names no person. */
	public static AccessedObject toFamilyCareObject(final AccessObjectType type, final long id, final String serviceId) {
		return new AccessedObject(FAMILY_CARE, type, String.valueOf(id), null, serviceId, null);
	}

	/**
	 * @param personPartyId the person whose data the answer gives out
	 * @param partyId       the person the call asked for
	 * @param view          what a proposal showed, or {@code null} when the person's own data was read
	 */
	public static AccessedObject toPersonObject(final String personPartyId, final String partyId, final AccessView view) {
		return new AccessedObject(FAMILY_CARE, PERSON, personPartyId, partyId, null, view);
	}

	private static Stream<AccessedObject> toDecisionAndPersonObjects(final Decision decision, final String partyId) {
		final var details = Optional.ofNullable(decision.getFamilyCareDetails());
		final var serviceId = toStringValue(details.map(FamilyCareDecisionDetails::getServiceId).orElse(null));
		final var decisionObject = new AccessedObject(toAccessSource(decision), DECISION, decision.getDecisionId(), partyId, serviceId, null);
		final var persons = details.map(FamilyCareDecisionDetails::getPersons).orElse(emptyList()).stream()
			.map(RelatedPerson::getPartyId)
			.filter(Objects::nonNull)
			.map(personPartyId -> toPersonObject(personPartyId, partyId, null));
		return Stream.concat(Stream.of(decisionObject), persons);
	}

	/** SFB decisions come from the LSS source, so every elderly care decision that is not SoL is LSS. */
	private static AccessSource toAccessSource(final Decision decision) {
		if (SOURCE_FAMILY_CARE.equals(decision.getSource())) {
			return FAMILY_CARE;
		}
		if (LAW_SOL.equals(decision.getLaw())) {
			return ELDERLY_CARE_SOL;
		}
		return ELDERLY_CARE_LSS;
	}
}
