package se.sundsvall.lifecareintegrator.integration.professionalweb;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebPrintProperties;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareAmountRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculatedAmount;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionReason;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimuliMarking;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimuliRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePlacement;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePlacementRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecordList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderList;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderRemoval;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareSharedCostRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebBusinessTypes.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebBusinessTypes.DECISION;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebBusinessTypes.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderListRequest.toEveryCaseworkersReminders;

@Component
public class ProfessionalWebIntegration {

	static final String NO_PERSON = "Lifecare named no person for the service";
	static final String NOT_A_PDF = "Lifecare answered the print with something that is not a PDF";
	static final String NOT_AN_ATTACHED_PDF = "Lifecare answered the attached file with something that is not a PDF";
	static final String ASKED_AGAIN = "Lifecare asked the print's parameter questions again after they were answered";

	/** Lifecare's web app lists a service's calculations without an investigation. */
	private static final long NO_INVESTIGATION = 0;

	/** Lifecare's web app always asks for a new proposal, never for a stored one. */
	private static final int NEW_PROPOSAL = 0;

	/** The print container's owner for a calculation, as Lifecare's web app asks for it. */
	private static final String TEMPLATE_ID = "templateId";
	private static final String CALCULATION_OWNER_TYPE = "BERAK";
	private static final String CALCULATION_OWNER_CODE = "999999999";
	/** A decision print names the decision as a business object; asked for by decisionId Lifecare answers 500. */
	private static final String DECISION_BUSINESS_TYPE = "4";
	private static final byte[] PDF_SIGNATURE = "%PDF".getBytes(US_ASCII);

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final ProfessionalWebClient client;
	private final ProfessionalWebPrintProperties printProperties;

	public ProfessionalWebIntegration(final ProfessionalWebClient client, final ProfessionalWebPrintProperties printProperties) {
		this.client = client;
		this.printProperties = printProperties;
	}

	public byte[] getCalculationProposal(final long serviceId) {
		return client.getCalculationProposalForService(SERVICE, serviceId);
	}

	public byte[] getLatestCalculation(final long serviceId) {
		return client.listCalculations(SERVICE, serviceId, NO_INVESTIGATION, serviceId, true);
	}

	public List<LifecareListedCalculation> getLatestCalculationList(final long serviceId) {
		return client.readCalculations(SERVICE, serviceId, NO_INVESTIGATION, serviceId, true);
	}

	public byte[] getCalculation(final long calculationId) {
		return client.getCalculation(CALCULATION, calculationId);
	}

	public byte[] getCalculationForEdit(final long calculationId) {
		return client.getCalculationForEdit(CALCULATION, calculationId);
	}

	public byte[] placePersons(final byte[] body) {
		return client.placePersons(body);
	}

	public byte[] getCalculationAmount(final byte[] body) {
		return client.getCalculationAmount(body);
	}

	public byte[] getCalculationSharedCost(final byte[] body) {
		return client.getCalculationSharedCost(body);
	}

	public byte[] getCalculationJobStimuli(final byte[] body) {
		return client.getJobStimuliForCalculation(body);
	}

	public byte[] createCalculation(final long serviceId, final byte[] body) {
		return client.createCalculation(SERVICE, serviceId, body);
	}

	public byte[] updateCalculation(final long calculationId, final byte[] body) {
		return client.updateCalculation(CALCULATION, calculationId, body);
	}

	public Optional<LifecareCalculationForEdit> getCalculationProposalForService(final long serviceId) {
		return client.readCalculationProposalForService(SERVICE, serviceId);
	}

	public Optional<LifecareCalculation> getSavedCalculation(final long calculationId) {
		return client.readCalculation(CALCULATION, calculationId);
	}

	public Optional<LifecareCalculationForEdit> getCalculationToEdit(final long calculationId) {
		return client.readCalculationForEdit(CALCULATION, calculationId);
	}

	public Optional<LifecarePlacement> getPlacement(final LifecarePlacementRequest request) {
		return client.readPlacement(request);
	}

	public Optional<LifecareCalculatedAmount> getCalculatedAmount(final LifecareAmountRequest request) {
		return client.readCalculatedAmount(request);
	}

	public Optional<BigDecimal> getSharedCost(final LifecareSharedCostRequest request) {
		return client.readSharedCost(request);
	}

	public Optional<LifecareJobStimuliMarking> getJobStimuliMarking(final LifecareJobStimuliRequest request) {
		return client.readJobStimuliForCalculation(request);
	}

	public Optional<LifecareCreatedCalculation> createCalculation(final long serviceId, final LifecareCalculation calculation) {
		return client.submitCalculation(SERVICE, serviceId, calculation);
	}

	public void updateCalculation(final long calculationId, final LifecareCalculation calculation) {
		client.submitCalculationUpdate(CALCULATION, calculationId, calculation);
	}

	public void deleteCalculation(final long calculationId) {
		client.deleteCalculation(CALCULATION, calculationId, new byte[0]);
	}

	public byte[] getJobStimulus(final long serviceId) {
		return client.getJobStimulusForService(SERVICE, serviceId);
	}

	public byte[] getJobStimulusEndDate(final LocalDate fromDate) {
		return client.getJobStimulusToDate(fromDate.toString());
	}

	public byte[] saveJobStimulus(final byte[] body) {
		return client.saveJobStimulus(body);
	}

	public Optional<LifecareJobStimulus> getJobStimulusForService(final long serviceId) {
		return client.readJobStimulusForService(SERVICE, serviceId);
	}

	public Optional<String> getJobStimulusToDate(final LocalDate fromDate) {
		return client.readJobStimulusToDate(fromDate.toString());
	}

	public Optional<LifecareJobStimulus> saveJobStimulus(final LifecareJobStimulus jobStimulus) {
		return client.submitJobStimulus(jobStimulus);
	}

	public byte[] getDecisionProposal(final long serviceId, final String amountType, final long calculationId) {
		return client.getDecisionProposalForService(SERVICE, serviceId, amountType, calculationId, NEW_PROPOSAL);
	}

	public byte[] getDecisionReasons(final long decisionCode) {
		return client.getMappedDecisionReasons(decisionCode);
	}

	public byte[] getDecision(final long decisionId) {
		return client.getDecision(DECISION, decisionId);
	}

	public byte[] createDecision(final long serviceId, final byte[] body) {
		return client.createDecision(SERVICE, serviceId, body);
	}

	public byte[] updateDecision(final long decisionId, final byte[] body) {
		return client.updateDecision(DECISION, decisionId, body);
	}

	public Optional<LifecareDecisionProposal> getProposalForService(final long serviceId, final String amountType, final long calculationId) {
		return client.readDecisionProposalForService(SERVICE, serviceId, amountType, calculationId, NEW_PROPOSAL);
	}

	public List<LifecareDecisionReason> getDecisionReasonList(final long decisionCode) {
		return client.readMappedDecisionReasons(decisionCode);
	}

	public Optional<LifecareDecision> getSavedDecision(final long decisionId) {
		return client.readDecision(DECISION, decisionId);
	}

	public Optional<LifecareCreatedDecision> createDecision(final long serviceId, final LifecareDecision decision) {
		return client.submitDecision(SERVICE, serviceId, decision);
	}

	public void updateDecision(final long decisionId, final LifecareDecision decision) {
		client.submitDecisionUpdate(DECISION, decisionId, decision);
	}

	public byte[] getDocuments(final String personNumber) {
		return client.getDocumentsListForClient(personNumber);
	}

	public byte[] getJournalNote(final long id) {
		return client.getJournalNoteWithContent(id, true, false);
	}

	public byte[] getJournalNoteForEdit(final long id) {
		return client.getJournalNoteWithContent(id, false, true);
	}

	public byte[] getDocument(final long id) {
		return client.getDocumentWithContent(id, true, false);
	}

	public byte[] getDocumentForEdit(final long id) {
		return client.getDocumentWithContent(id, false, true);
	}

	public byte[] getJournalNoteProposal(final long serviceId) {
		return client.getNoteProposalForService(serviceId);
	}

	public byte[] getDocumentProposal(final long serviceId) {
		return client.getDocumentProposalForService(serviceId);
	}

	public byte[] createJournalNote(final byte[] body) {
		return client.createJournalNote(body);
	}

	public byte[] createDocument(final byte[] body) {
		return client.createDocument(body);
	}

	public byte[] updateJournalNote(final byte[] body) {
		return client.updateJournalNote(body);
	}

	public byte[] updateDocument(final byte[] body) {
		return client.updateDocument(body);
	}

	public Optional<LifecareRecordList> getRecordsForPerson(final String personNumber) {
		return client.readDocumentsListForClient(personNumber);
	}

	public Optional<LifecareRecord> getJournalNoteToShow(final long id) {
		return client.readJournalNoteWithContent(id, true, false);
	}

	public Optional<LifecareRecord> getJournalNoteToEdit(final long id) {
		return client.readJournalNoteWithContent(id, false, true);
	}

	public Optional<LifecareRecord> getDocumentToShow(final long id) {
		return client.readDocumentWithContent(id, true, false);
	}

	public Optional<LifecareRecord> getDocumentToEdit(final long id) {
		return client.readDocumentWithContent(id, false, true);
	}

	public Optional<LifecareNoteProposal> getNoteProposalForService(final long serviceId) {
		return client.readNoteProposalForService(serviceId);
	}

	public Optional<LifecareDocumentProposal> getDocumentProposalForService(final long serviceId) {
		return client.readDocumentProposalForService(serviceId);
	}

	public Optional<LifecareListedRecord> createJournalNote(final LifecareRecord journalNote) {
		return client.submitJournalNote(journalNote);
	}

	public Optional<LifecareListedRecord> createDocument(final LifecareRecord document) {
		return client.submitDocument(document);
	}

	public void updateJournalNote(final LifecareRecord journalNote) {
		client.submitJournalNoteUpdate(journalNote);
	}

	public void updateDocument(final LifecareRecord document) {
		client.submitDocumentUpdate(document);
	}

	public byte[] getPaymentProposal(final long serviceId) {
		return client.getPaymentForCreate(SERVICE, serviceId);
	}

	public byte[] getLatestPayments(final long serviceId) {
		return client.getLatestPayments(SERVICE, serviceId);
	}

	public byte[] hasHousehold(final long serviceId, final LocalDate date) {
		final var personId = findPersonId(client.getPaymentForCreate(SERVICE, serviceId))
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_PERSON));
		return client.hasHouseholdThisDate(personId, date.toString());
	}

	public byte[] createPayment(final long serviceId, final byte[] body) {
		return client.createPayment(SERVICE, serviceId, body);
	}

	public Optional<LifecarePaymentForCreate> getPaymentForCreate(final long serviceId) {
		return client.readPaymentForCreate(SERVICE, serviceId);
	}

	public List<LifecareLatestPayment> getLatestPaymentList(final long serviceId) {
		return client.readLatestPayments(SERVICE, serviceId);
	}

	public boolean hasHouseholdThisDate(final String personId, final String date) {
		return client.readHasHouseholdThisDate(personId, date).orElse(false);
	}

	public Optional<LifecareCreatedPayment> createPayment(final long serviceId, final LifecarePayment payment) {
		return client.submitPayment(SERVICE, serviceId, payment);
	}

	public byte[] createPayee(final byte[] body) {
		return client.createPayee(body);
	}

	public byte[] getAttachedPdf(final long documentId) {
		final var file = client.getAttachedPdf(documentId);
		if (!isPdf(file)) {
			throw Problem.valueOf(BAD_GATEWAY, NOT_AN_ATTACHED_PDF);
		}
		return file;
	}

	public byte[] getCalculationPdf(final long calculationId) {
		final var query = new LinkedHashMap<String, String>();
		query.put(TEMPLATE_ID, printProperties.calculationTemplateId());
		query.put("ownerType", CALCULATION_OWNER_TYPE);
		query.put("ownerCode", CALCULATION_OWNER_CODE);
		query.put("objectId", String.valueOf(calculationId));
		return print("PrintContainer", query);
	}

	public byte[] getDecisionPdf(final long decisionId) {
		final var query = new LinkedHashMap<String, String>();
		query.put(TEMPLATE_ID, printProperties.decisionTemplateId());
		query.put("businessType", DECISION_BUSINESS_TYPE);
		query.put("businessId", String.valueOf(decisionId));
		query.put("hideRevisions", "true");
		return print("PrintDecision", query);
	}

	public byte[] getDocumentPdf(final long documentId) {
		final var query = new LinkedHashMap<String, String>();
		query.put(TEMPLATE_ID, printProperties.documentTemplateId());
		query.put("documentId", String.valueOf(documentId));
		query.put("hideRevisions", "true");
		return print("PrintDocument", query);
	}

	public byte[] listReminders(final long serviceId) {
		return client.listRemindersByServiceId(toEveryCaseworkersReminders(serviceId));
	}

	public byte[] getReminderProposal(final long serviceId) {
		return client.getReminderProposalForService(serviceId);
	}

	public byte[] getReminder(final long reminderId) {
		return client.getReminderEditComposite(reminderId, false);
	}

	public byte[] createReminder(final byte[] body) {
		return client.createReminder(body);
	}

	public void updateReminder(final byte[] body) {
		client.updateReminder(body);
	}

	public Optional<LifecareReminderList> getRemindersForService(final long serviceId) {
		return client.readRemindersByServiceId(toEveryCaseworkersReminders(serviceId));
	}

	public Optional<LifecareReminderProposal> getReminderProposalForService(final long serviceId) {
		return client.readReminderProposalForService(serviceId);
	}

	public Optional<LifecareReminderForEdit> getReminderForEdit(final long reminderId) {
		return client.readReminderEditComposite(reminderId, false);
	}

	public void createReminder(final LifecareReminder reminder) {
		client.submitReminder(reminder);
	}

	public void updateReminder(final LifecareReminder reminder) {
		client.submitReminderUpdate(reminder);
	}

	public void removeReminder(final long reminderId) {
		client.removeReminder(new LifecareReminderRemoval(reminderId));
	}

	// The person Lifecare's own payment form asks about is the one its underlag names in payment.susPersonId
	private static Optional<String> findPersonId(final byte[] paymentForCreate) {
		return parse(paymentForCreate)
			.map(underlag -> underlag.path("payment").path("susPersonId"))
			.filter(JsonNode::isValueNode)
			.filter(personId -> !personId.isNull())
			.map(JsonNode::asString)
			.filter(StringUtils::hasText);
	}

	private static Optional<JsonNode> parse(final byte[] body) {
		try {
			return Optional.ofNullable(JSON.readTree(body));
		} catch (final JacksonException _) {
			return Optional.empty();
		}
	}

	private byte[] print(final String print, final Map<String, String> query) {
		final var answer = client.renderPrint(print, query);
		if (isPdf(answer)) {
			return answer;
		}
		final var form = ProfessionalWebParameterForm.answerWithDefaults(answer)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NOT_A_PDF));
		final var rendered = client.submitPrintParameters(print, query, form);
		if (isPdf(rendered)) {
			return rendered;
		}
		if (ProfessionalWebParameterForm.isParameterQuestions(rendered)) {
			throw Problem.valueOf(BAD_GATEWAY, ASKED_AGAIN);
		}
		throw Problem.valueOf(BAD_GATEWAY, NOT_A_PDF);
	}

	private static boolean isPdf(final byte[] answer) {
		return answer != null && answer.length >= PDF_SIGNATURE.length
			&& Arrays.equals(answer, 0, PDF_SIGNATURE.length, PDF_SIGNATURE, 0, PDF_SIGNATURE.length);
	}
}
