package se.sundsvall.lifecareintegrator.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import tools.jackson.databind.JsonNode;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.DELETE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYEE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DOCUMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.JOURNAL_NOTE_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.PAYMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.REMINDER_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toCreatedObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toJobStimulusObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toJsonNode;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toLatestCalculationObjects;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toLatestPaymentObjects;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toReadObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toReminderObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toReminderObjects;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceId;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;

@Service
public class ProfessionalWebService {

	static final String BODY_NOT_A_JSON_OBJECT = "The body must be a JSON object";
	static final String DOCUMENT_ID_MISMATCH = "The body's documentId must be %s";
	static final String REMINDER_ID_MISMATCH = "The body's reminderId must be %s";
	static final String SERVICE_ID_INVALID = "The body's serviceId must be one whole number, spelled serviceId";

	private static final String SERVICE_ID = "serviceId";

	private final ProfessionalWebIntegration integration;
	private final PartyIntegration partyIntegration;
	private final AccessLogService accessLogService;

	public ProfessionalWebService(final ProfessionalWebIntegration integration, final PartyIntegration partyIntegration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.partyIntegration = partyIntegration;
		this.accessLogService = accessLogService;
	}

	public byte[] getCalculationProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getCalculationProposal(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, CALCULATION_PROPOSAL)));
		return answer;
	}

	public byte[] getLatestCalculation(final String municipalityId, final long serviceId) {
		final var answer = integration.getLatestCalculation(serviceId);
		logReadsOfAnswer(municipalityId, answer, toLatestCalculationObjects(answer));
		return answer;
	}

	public byte[] getCalculation(final String municipalityId, final long calculationId) {
		final var answer = integration.getCalculation(calculationId);
		logReadsOfAnswer(municipalityId, answer, List.of(toReadObject(CALCULATION, calculationId, answer, node -> node.path("serviceId"))));
		return answer;
	}

	public byte[] getCalculationForEdit(final String municipalityId, final long calculationId) {
		final var answer = integration.getCalculationForEdit(calculationId);
		logReadsOfAnswer(municipalityId, answer, List.of(toReadObject(CALCULATION, calculationId, answer, node -> node.path("calculation").path("serviceId"))));
		return answer;
	}

	public byte[] placePersons(final byte[] body) {
		requireJsonObject(body);
		return integration.placePersons(body);
	}

	public byte[] getCalculationAmount(final byte[] body) {
		requireJsonObject(body);
		return integration.getCalculationAmount(body);
	}

	public byte[] getCalculationSharedCost(final byte[] body) {
		requireJsonObject(body);
		return integration.getCalculationSharedCost(body);
	}

	public byte[] getCalculationJobStimuli(final byte[] body) {
		requireJsonObject(body);
		return integration.getCalculationJobStimuli(body);
	}

	public Optional<byte[]> createCalculation(final String municipalityId, final long serviceId, final byte[] body) {
		requireJsonObject(body);
		final var answer = integration.createCalculation(serviceId, body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(CALCULATION, answer, "calculationId", serviceId));
		return toAnswer(answer);
	}

	public Optional<byte[]> updateCalculation(final String municipalityId, final long calculationId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireJsonObject(body));
		final var answer = integration.updateCalculation(calculationId, body);
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(CALCULATION, calculationId, toServiceId(request)));
		return toAnswer(answer);
	}

	public void deleteCalculation(final String municipalityId, final long calculationId) {
		integration.deleteCalculation(calculationId);
		accessLogService.logWrite(municipalityId, DELETE, toFamilyCareObject(CALCULATION, calculationId, null));
	}

	public byte[] getJobStimulus(final String municipalityId, final long serviceId) {
		final var answer = integration.getJobStimulus(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toJobStimulusObject(serviceId)));
		return answer;
	}

	public byte[] getJobStimulusEndDate(final LocalDate fromDate) {
		return integration.getJobStimulusEndDate(fromDate);
	}

	public Optional<byte[]> saveJobStimulus(final String municipalityId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireJsonObject(body));
		final var answer = integration.saveJobStimulus(body);
		accessLogService.logWrite(municipalityId, UPDATE, toJobStimulusObject(toServiceId(request)));
		return toAnswer(answer);
	}

	public byte[] getDecisionProposal(final String municipalityId, final long serviceId, final String amountType, final long calculationId) {
		final var answer = integration.getDecisionProposal(serviceId, amountType, calculationId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, DECISION_PROPOSAL)));
		return answer;
	}

	public byte[] getDecisionReasons(final long decisionCode) {
		return integration.getDecisionReasons(decisionCode);
	}

	public byte[] getDecision(final String municipalityId, final long decisionId) {
		final var answer = integration.getDecision(decisionId);
		logReadsOfAnswer(municipalityId, answer, List.of(toReadObject(DECISION, decisionId, answer, node -> node.path("serviceId"))));
		return answer;
	}

	public Optional<byte[]> createDecision(final String municipalityId, final long serviceId, final byte[] body) {
		requireJsonObject(body);
		final var answer = integration.createDecision(serviceId, body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(DECISION, answer, "decisionId", serviceId));
		return toAnswer(answer);
	}

	public Optional<byte[]> updateDecision(final String municipalityId, final long decisionId, final byte[] body) {
		requireJsonObject(body);
		final var answer = integration.updateDecision(decisionId, body);
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(DECISION, decisionId, null));
		return toAnswer(answer);
	}

	public byte[] getDocuments(final String municipalityId, final String partyId) {
		return integration.getDocuments(partyIntegration.getPersonNumber(municipalityId, partyId));
	}

	public byte[] getJournalNote(final String municipalityId, final long id) {
		final var answer = integration.getJournalNote(id);
		logReadsOfAnswer(municipalityId, answer, List.of(toFamilyCareObject(DOCUMENT, id, null)));
		return answer;
	}

	public byte[] getJournalNoteForEdit(final String municipalityId, final long id) {
		final var answer = integration.getJournalNoteForEdit(id);
		logReadsOfAnswer(municipalityId, answer, List.of(toFamilyCareObject(DOCUMENT, id, null)));
		return answer;
	}

	public byte[] getDocument(final String municipalityId, final long id) {
		final var answer = integration.getDocument(id);
		logReadsOfAnswer(municipalityId, answer, List.of(toFamilyCareObject(DOCUMENT, id, null)));
		return answer;
	}

	public byte[] getDocumentForEdit(final String municipalityId, final long id) {
		final var answer = integration.getDocumentForEdit(id);
		logReadsOfAnswer(municipalityId, answer, List.of(toFamilyCareObject(DOCUMENT, id, null)));
		return answer;
	}

	public byte[] getJournalNoteProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getJournalNoteProposal(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, JOURNAL_NOTE_PROPOSAL)));
		return answer;
	}

	public byte[] getDocumentProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getDocumentProposal(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, DOCUMENT_PROPOSAL)));
		return answer;
	}

	public Optional<byte[]> createJournalNote(final String municipalityId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireJsonObject(body));
		final var answer = integration.createJournalNote(body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(DOCUMENT, answer, "id", toServiceId(request)));
		return toAnswer(answer);
	}

	public Optional<byte[]> createDocument(final String municipalityId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireJsonObject(body));
		final var answer = integration.createDocument(body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(DOCUMENT, answer, "id", toServiceId(request)));
		return toAnswer(answer);
	}

	public Optional<byte[]> updateJournalNote(final String municipalityId, final long id, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireSameId(body, "documentId", id, DOCUMENT_ID_MISMATCH));
		final var answer = integration.updateJournalNote(body);
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(DOCUMENT, id, toServiceId(request)));
		return toAnswer(answer);
	}

	public Optional<byte[]> updateDocument(final String municipalityId, final long id, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireSameId(body, "documentId", id, DOCUMENT_ID_MISMATCH));
		final var answer = integration.updateDocument(body);
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(DOCUMENT, id, toServiceId(request)));
		return toAnswer(answer);
	}

	public byte[] getPaymentProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getPaymentProposal(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, PAYMENT_PROPOSAL)));
		return answer;
	}

	public byte[] getLatestPayments(final String municipalityId, final long serviceId) {
		final var answer = integration.getLatestPayments(serviceId);
		logReadsOfAnswer(municipalityId, answer, toLatestPaymentObjects(answer, serviceId));
		return answer;
	}

	public byte[] hasHousehold(final String municipalityId, final long serviceId, final LocalDate date) {
		final var answer = integration.hasHousehold(serviceId, date);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, HOUSEHOLD)));
		return answer;
	}

	public Optional<byte[]> createPayment(final String municipalityId, final long serviceId, final byte[] body) {
		requireJsonObject(body);
		final var answer = integration.createPayment(serviceId, body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(PAYMENT, answer, "paymentId", serviceId));
		return toAnswer(answer);
	}

	public Optional<byte[]> createPayee(final String municipalityId, final byte[] body) {
		requireJsonObject(body);
		final var answer = integration.createPayee(body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(PAYEE, answer, "payeeId", null));
		return toAnswer(answer);
	}

	public byte[] getCalculationPdf(final String municipalityId, final long calculationId) {
		final var pdf = integration.getCalculationPdf(calculationId);
		logReadsOfAnswer(municipalityId, pdf, List.of(toFamilyCareObject(CALCULATION, calculationId, null)));
		return pdf;
	}

	public byte[] getDecisionPdf(final String municipalityId, final long decisionId) {
		final var pdf = integration.getDecisionPdf(decisionId);
		logReadsOfAnswer(municipalityId, pdf, List.of(toFamilyCareObject(DECISION, decisionId, null)));
		return pdf;
	}

	public byte[] getDocumentPdf(final String municipalityId, final long documentId) {
		final var pdf = integration.getDocumentPdf(documentId);
		logReadsOfAnswer(municipalityId, pdf, List.of(toFamilyCareObject(DOCUMENT, documentId, null)));
		return pdf;
	}

	public byte[] listReminders(final String municipalityId, final long serviceId) {
		final var answer = integration.listReminders(serviceId);
		logReadsOfAnswer(municipalityId, answer, toReminderObjects(answer, serviceId));
		return answer;
	}

	public byte[] getReminderProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getReminderProposal(serviceId);
		logReadsOfAnswer(municipalityId, answer, List.of(toServiceObject(serviceId, REMINDER_PROPOSAL)));
		return answer;
	}

	public byte[] getReminder(final String municipalityId, final long reminderId) {
		final var answer = integration.getReminder(reminderId);
		logReadsOfAnswer(municipalityId, answer, List.of(toReminderObject(answer, reminderId)));
		return answer;
	}

	public Optional<byte[]> createReminder(final String municipalityId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireJsonObject(body));
		final var answer = integration.createReminder(body);
		accessLogService.logWrite(municipalityId, CREATE, toCreatedObject(REMINDER, answer, "reminderId", toServiceId(request)));
		return toAnswer(answer);
	}

	public void updateReminder(final String municipalityId, final long reminderId, final byte[] body) {
		final var request = requireServiceIdSpelledOnce(requireSameId(body, "reminderId", reminderId, REMINDER_ID_MISMATCH));
		integration.updateReminder(body);
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(REMINDER, reminderId, toServiceId(request)));
	}

	public void removeReminder(final String municipalityId, final long reminderId) {
		integration.removeReminder(reminderId);
		accessLogService.logWrite(municipalityId, DELETE, toFamilyCareObject(REMINDER, reminderId, null));
	}

	/** An empty answer gives nothing out, so it logs nothing. */
	private void logReadsOfAnswer(final String municipalityId, final byte[] answer, final List<AccessedObject> objects) {
		if (answer != null && answer.length > 0) {
			accessLogService.logReads(municipalityId, objects);
		}
	}

	private static JsonNode requireSameId(final byte[] body, final String field, final long id, final String mismatch) {
		final var object = requireJsonObject(body);
		if (hasFieldInOtherCase(object, field)) {
			throw Problem.valueOf(BAD_REQUEST, mismatch.formatted(id));
		}
		Optional.ofNullable(object.get(field))
			.filter(JsonNode::isIntegralNumber)
			.filter(JsonNode::canConvertToLong)
			.filter(bodyId -> bodyId.longValue() == id)
			.orElseThrow(() -> Problem.valueOf(BAD_REQUEST, mismatch.formatted(id)));
		return object;
	}

	/** A write logs the service its body names, so the serviceId must be one whole number in one spelling. */
	private static JsonNode requireServiceIdSpelledOnce(final JsonNode object) {
		if (hasFieldInOtherCase(object, SERVICE_ID) || !isWholeNumberOrAbsent(object.path(SERVICE_ID))) {
			throw Problem.valueOf(BAD_REQUEST, SERVICE_ID_INVALID);
		}
		return object;
	}

	private static boolean isWholeNumberOrAbsent(final JsonNode serviceId) {
		return serviceId.isMissingNode() || serviceId.isNull() || (serviceId.isIntegralNumber() && serviceId.canConvertToLong());
	}

	// Lifecare may read field names without regard to case, so a second spelling could name another object
	private static boolean hasFieldInOtherCase(final JsonNode object, final String field) {
		return object.propertyNames().stream()
			.anyMatch(name -> name.equalsIgnoreCase(field) && !name.equals(field));
	}

	private static JsonNode requireJsonObject(final byte[] body) {
		return toJsonNode(body)
			.filter(JsonNode::isObject)
			.orElseThrow(() -> Problem.valueOf(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT));
	}

	private static Optional<byte[]> toAnswer(final byte[] answer) {
		return Optional.ofNullable(answer)
			.filter(bytes -> bytes.length > 0);
	}

}
