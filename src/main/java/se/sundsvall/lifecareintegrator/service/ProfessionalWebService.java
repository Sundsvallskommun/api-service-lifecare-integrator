package se.sundsvall.lifecareintegrator.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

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
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.PAYMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.REMINDER_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toCreatedObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toJobStimulusObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toLatestPaymentObjects;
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

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final ProfessionalWebIntegration integration;
	private final PartyIntegration partyIntegration;
	private final AccessLogService accessLogService;

	public ProfessionalWebService(final ProfessionalWebIntegration integration, final PartyIntegration partyIntegration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.partyIntegration = partyIntegration;
		this.accessLogService = accessLogService;
	}

	public byte[] getCalculationProposal(final long serviceId) {
		return integration.getCalculationProposal(serviceId);
	}

	public byte[] getLatestCalculation(final long serviceId) {
		return integration.getLatestCalculation(serviceId);
	}

	public byte[] getCalculation(final long calculationId) {
		return integration.getCalculation(calculationId);
	}

	public byte[] getCalculationForEdit(final long calculationId) {
		return integration.getCalculationForEdit(calculationId);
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

	public Optional<byte[]> createCalculation(final long serviceId, final byte[] body) {
		requireJsonObject(body);
		return toAnswer(integration.createCalculation(serviceId, body));
	}

	public Optional<byte[]> updateCalculation(final long calculationId, final byte[] body) {
		requireJsonObject(body);
		return toAnswer(integration.updateCalculation(calculationId, body));
	}

	public void deleteCalculation(final long calculationId) {
		integration.deleteCalculation(calculationId);
	}

	public byte[] getJobStimulus(final String municipalityId, final long serviceId) {
		final var answer = integration.getJobStimulus(serviceId);
		accessLogService.logReads(municipalityId, List.of(toJobStimulusObject(serviceId)));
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
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, DECISION_PROPOSAL)));
		return answer;
	}

	public byte[] getDecisionReasons(final long decisionCode) {
		return integration.getDecisionReasons(decisionCode);
	}

	public byte[] getDecision(final String municipalityId, final long decisionId) {
		final var answer = integration.getDecision(decisionId);
		accessLogService.logReads(municipalityId, List.of(toFamilyCareObject(DECISION, decisionId, null)));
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

	public byte[] getJournalNote(final long id) {
		return integration.getJournalNote(id);
	}

	public byte[] getJournalNoteForEdit(final long id) {
		return integration.getJournalNoteForEdit(id);
	}

	public byte[] getDocument(final long id) {
		return integration.getDocument(id);
	}

	public byte[] getDocumentForEdit(final long id) {
		return integration.getDocumentForEdit(id);
	}

	public byte[] getJournalNoteProposal(final long serviceId) {
		return integration.getJournalNoteProposal(serviceId);
	}

	public byte[] getDocumentProposal(final long serviceId) {
		return integration.getDocumentProposal(serviceId);
	}

	public Optional<byte[]> createJournalNote(final byte[] body) {
		requireJsonObject(body);
		return toAnswer(integration.createJournalNote(body));
	}

	public Optional<byte[]> createDocument(final byte[] body) {
		requireJsonObject(body);
		return toAnswer(integration.createDocument(body));
	}

	public Optional<byte[]> updateJournalNote(final long id, final byte[] body) {
		requireSameId(body, "documentId", id, DOCUMENT_ID_MISMATCH);
		return toAnswer(integration.updateJournalNote(body));
	}

	public Optional<byte[]> updateDocument(final long id, final byte[] body) {
		requireSameId(body, "documentId", id, DOCUMENT_ID_MISMATCH);
		return toAnswer(integration.updateDocument(body));
	}

	public byte[] getPaymentProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getPaymentProposal(serviceId);
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, PAYMENT_PROPOSAL)));
		return answer;
	}

	public byte[] getLatestPayments(final String municipalityId, final long serviceId) {
		final var answer = integration.getLatestPayments(serviceId);
		accessLogService.logReads(municipalityId, toLatestPaymentObjects(answer, serviceId));
		return answer;
	}

	public byte[] hasHousehold(final String municipalityId, final long serviceId, final LocalDate date) {
		final var answer = integration.hasHousehold(serviceId, date);
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, HOUSEHOLD)));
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
		accessLogService.logReads(municipalityId, List.of(toFamilyCareObject(CALCULATION, calculationId, null)));
		return pdf;
	}

	public byte[] getDecisionPdf(final String municipalityId, final long decisionId) {
		final var pdf = integration.getDecisionPdf(decisionId);
		accessLogService.logReads(municipalityId, List.of(toFamilyCareObject(DECISION, decisionId, null)));
		return pdf;
	}

	public byte[] getDocumentPdf(final String municipalityId, final long documentId) {
		final var pdf = integration.getDocumentPdf(documentId);
		accessLogService.logReads(municipalityId, List.of(toFamilyCareObject(DOCUMENT, documentId, null)));
		return pdf;
	}

	public byte[] listReminders(final String municipalityId, final long serviceId) {
		final var answer = integration.listReminders(serviceId);
		accessLogService.logReads(municipalityId, toReminderObjects(answer, serviceId));
		return answer;
	}

	public byte[] getReminderProposal(final String municipalityId, final long serviceId) {
		final var answer = integration.getReminderProposal(serviceId);
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, REMINDER_PROPOSAL)));
		return answer;
	}

	public byte[] getReminder(final String municipalityId, final long reminderId) {
		final var answer = integration.getReminder(reminderId);
		accessLogService.logReads(municipalityId, List.of(toReminderObject(answer, reminderId)));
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
		return serviceId.isMissingNode() || serviceId.isNull() || serviceId.isIntegralNumber();
	}

	// Lifecare may read field names without regard to case, so a second spelling could name another object
	private static boolean hasFieldInOtherCase(final JsonNode object, final String field) {
		return object.propertyNames().stream()
			.anyMatch(name -> name.equalsIgnoreCase(field) && !name.equals(field));
	}

	private static JsonNode requireJsonObject(final byte[] body) {
		return parse(body)
			.filter(JsonNode::isObject)
			.orElseThrow(() -> Problem.valueOf(BAD_REQUEST, BODY_NOT_A_JSON_OBJECT));
	}

	private static Optional<byte[]> toAnswer(final byte[] answer) {
		return Optional.ofNullable(answer)
			.filter(bytes -> bytes.length > 0);
	}

	private static Optional<JsonNode> parse(final byte[] body) {
		try {
			return Optional.ofNullable(JSON.readTree(body));
		} catch (final JacksonException _) {
			return Optional.empty();
		}
	}
}
