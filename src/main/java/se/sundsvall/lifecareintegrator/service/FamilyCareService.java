package se.sundsvall.lifecareintegrator.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.CalculationPersonRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CalculationProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.Caseworker;
import se.sundsvall.lifecareintegrator.api.model.familycare.Contact;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedActualisationResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedCalculationResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedDocumentResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedExecutionResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedInvestigationResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedPaymentResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedResourceAllocationResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PagedServiceResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PeriodParameters;
import se.sundsvall.lifecareintegrator.api.model.familycare.Person;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper;
import se.sundsvall.lifecareintegrator.service.mapper.ActualisationMapper;
import se.sundsvall.lifecareintegrator.service.mapper.CalculationMapper;
import se.sundsvall.lifecareintegrator.service.mapper.CaseDataMapper;
import se.sundsvall.lifecareintegrator.service.mapper.DocumentMapper;
import se.sundsvall.lifecareintegrator.service.mapper.PersonMapper;
import se.sundsvall.lifecareintegrator.service.mapper.ProposalMapper;
import se.sundsvall.lifecareintegrator.service.mapper.RequestMapper;
import se.sundsvall.lifecareintegrator.service.mapper.UserMapper;

import static java.util.Collections.emptyList;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.ACTUALISATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;

/**
 * All single-source family care (FC) operations. Every person-scoped operation resolves the public partyId to a person
 * number first — the person number is forwarded to FC but never exposed in the public API.
 */
@Service
public class FamilyCareService {

	private final PartyIntegration partyIntegration;
	private final FamilyCareIntegration familyCareIntegration;
	private final AccessLogService accessLogService;

	public FamilyCareService(final PartyIntegration partyIntegration, final FamilyCareIntegration familyCareIntegration, final AccessLogService accessLogService) {
		this.partyIntegration = partyIntegration;
		this.familyCareIntegration = familyCareIntegration;
		this.accessLogService = accessLogService;
	}

	public Person getPerson(final String municipalityId, final String partyId) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);
		final var person = PersonMapper.toPerson(familyCareIntegration.getPerson(personNumber));
		accessLogService.logReads(municipalityId, List.of(AccessedObject.toFamilyCarePerson(partyId)));
		return person;
	}

	public List<Contact> getContacts(final String municipalityId, final String partyId) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);
		final var contacts = PersonMapper.toContacts(familyCareIntegration.getContacts(personNumber));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toContactObjects(contacts, partyId));
		return contacts;
	}

	public PagedActualisationResponse getActualisations(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = ActualisationMapper.toActualisations(familyCareIntegration.getActualisations(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toActualisationObjects(response.actualisations(), parameters.getPartyId()));
		return response;
	}

	public PagedCalculationResponse getCalculations(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var calculations = familyCareIntegration.getCalculations(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending());
		final var partyIdsByPersonNumber = partyIntegration.getPartyIds(municipalityId, CalculationMapper.collectPersonNumbers(calculations));
		final var response = CalculationMapper.toCalculations(calculations, partyIdsByPersonNumber);
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toCalculationObjects(response.calculations(), parameters.getPartyId()));
		return response;
	}

	public PagedPaymentResponse getPayments(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = CaseDataMapper.toPayments(familyCareIntegration.getPayments(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toPaymentObjects(response.payments(), parameters.getPartyId()));
		return response;
	}

	public PagedInvestigationResponse getInvestigations(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = CaseDataMapper.toInvestigations(familyCareIntegration.getInvestigations(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toInvestigationObjects(response.investigations(), parameters.getPartyId()));
		return response;
	}

	public PagedServiceResponse getServices(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = CaseDataMapper.toCaseServices(familyCareIntegration.getServices(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toServiceObjects(response.services(), parameters.getPartyId()));
		return response;
	}

	public PagedExecutionResponse getExecutions(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = CaseDataMapper.toExecutions(familyCareIntegration.getExecutions(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toExecutionObjects(response.executions(), parameters.getPartyId()));
		return response;
	}

	public PagedResourceAllocationResponse getResourceAllocations(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		final var response = CaseDataMapper.toResourceAllocations(familyCareIntegration.getResourceAllocations(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toResourceAllocationObjects(response.resourceAllocations(), parameters.getPartyId()));
		return response;
	}

	public PagedDocumentResponse getDocuments(final String municipalityId, final PeriodParameters parameters) {
		final var window = DateWindow.of(parameters.getFrom(), parameters.getTo());
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, parameters.getPartyId());
		return DocumentMapper.toDocuments(familyCareIntegration.getDocuments(personNumber, window.start(), window.end(), parameters.getLimit(), parameters.getPage(), parameters.getAscending()));
	}

	public byte[] getDocumentContent(final String municipalityId, final String documentId) {
		final var content = familyCareIntegration.getDocumentContent(documentId);
		accessLogService.logReads(municipalityId, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, documentId, null, null, null)));
		return content;
	}

	public List<Caseworker> getUsers(final Integer limit, final Integer offset,
		final OffsetDateTime modifiedAfter, final OffsetDateTime modifiedBefore) {
		return UserMapper.toCaseworkers(familyCareIntegration.getUsers(limit, offset, modifiedAfter, modifiedBefore));
	}

	public ActualisationProposal getActualisationProposal(final String municipalityId, final String partyId) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);
		final var proposal = ProposalMapper.toActualisationProposal(familyCareIntegration.getActualisationProposal(personNumber));
		if (proposal != null) {
			accessLogService.logReads(municipalityId, List.of(AccessedObject.toFamilyCarePerson(partyId, ACTUALISATION_PROPOSAL)));
		}
		return proposal;
	}

	public Integer createActualisation(final String municipalityId, final CreateActualisationRequest request) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, request.getPartyId());
		final var actualisationId = familyCareIntegration.createActualisation(RequestMapper.toPostAktualiseringsBodyRequest(request, personNumber));
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(ACTUALISATION, actualisationId, request.getPartyId(), request.getServiceId()));
		return actualisationId;
	}

	public CalculationProposal getCalculationProposal(final String municipalityId, final String partyId) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);
		final var proposal = familyCareIntegration.getCalculationProposal(personNumber);
		final var partyIdsByPersonNumber = partyIntegration.getPartyIds(municipalityId, ProposalMapper.collectPersonNumbers(proposal));
		final var calculationProposal = ProposalMapper.toCalculationProposal(proposal, partyIdsByPersonNumber);
		if (calculationProposal != null) {
			accessLogService.logReads(municipalityId, List.of(AccessedObject.toFamilyCarePerson(partyId, CALCULATION_PROPOSAL)));
		}
		return calculationProposal;
	}

	public Integer createCalculation(final String municipalityId, final CreateCalculationRequest request) {
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, request.getPartyId());

		// Resolve all household member partyIds in one batch — all must resolve for the calculation to be valid
		final var memberPartyIds = Optional.ofNullable(request.getPersons()).orElse(emptyList()).stream()
			.map(CalculationPersonRequest::getPartyId)
			.distinct()
			.toList();
		final var personNumbersByPartyId = partyIntegration.getPersonNumbers(municipalityId, memberPartyIds);

		final var calculationId = familyCareIntegration.createCalculation(RequestMapper.toPostCalculationBodyRequest(request, personNumber, personNumbersByPartyId));
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(CALCULATION, calculationId, request.getPartyId(), request.getServiceId()));
		return calculationId;
	}

	public void addActualisationAttachment(final String municipalityId, final Integer actualisationId, final String documentType,
		final String senderType, final String title, final String senderName, final MultipartFile content) {
		familyCareIntegration.addActualisationAttachment(actualisationId, documentType, senderType, title, senderName, content);
		accessLogService.logWrite(municipalityId, UPDATE, new AccessedObject(FAMILY_CARE, ACTUALISATION, String.valueOf(actualisationId), null, null, null));
	}

	private static AccessedObject toCreatedObject(final AccessObjectType type, final Integer id, final String partyId, final Integer serviceId) {
		return new AccessedObject(FAMILY_CARE, type, Optional.ofNullable(id).map(String::valueOf).orElse(null), partyId, Optional.ofNullable(serviceId).map(String::valueOf).orElse(null), null);
	}
}
