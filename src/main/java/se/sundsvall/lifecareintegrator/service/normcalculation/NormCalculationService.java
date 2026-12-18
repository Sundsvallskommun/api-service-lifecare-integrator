package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.DraftPerson;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationCounting.asObject;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationCounting.read;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationCounting.toBytes;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.applyDraft;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.withDays;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integer;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integerOrNull;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.householdSizeOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.householdSizeOfSaved;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withEnteredIncomes;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withJobStimulusIncomes;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toNormCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toPersonNumbers;

/**
 * A normberäkning created from business values. The service makes the calls Lifecare's web app makes to save one: it
 * places the members on the norm, has Lifecare count the amounts and jobbstimulans, and sends the body the way the web
 * app does.
 */
@Service
public class NormCalculationService {

	static final String CREATE_UNANSWERED = "Lifecare did not answer when the calculation was saved. Check in Lifecare whether it exists before saving again";
	static final String CREATED_WITHOUT_ID = "Lifecare saved the calculation but answered without its id. Check in Lifecare before saving again";

	private static final Logger LOG = LoggerFactory.getLogger(NormCalculationService.class);
	private static final ZoneId SWEDISH_TIME = ZoneId.of("Europe/Stockholm");
	private static final Set<HttpStatus> LIFECARE_REFUSALS = Set.of(BAD_REQUEST, FORBIDDEN, NOT_FOUND, UNPROCESSABLE_CONTENT);
	private static final String CALCULATION_FIELD = "calculation";
	private static final String INCOME_TYPES = "incomeTypes";

	private final ProfessionalWebIntegration integration;
	private final CalculationCounting counting;
	private final PartyIntegration partyIntegration;
	private final AccessLogService accessLogService;

	public NormCalculationService(final ProfessionalWebIntegration integration, final CalculationCounting counting, final PartyIntegration partyIntegration,
		final AccessLogService accessLogService) {
		this.integration = integration;
		this.counting = counting;
		this.partyIntegration = partyIntegration;
		this.accessLogService = accessLogService;
	}

	public NormCalculation createCalculation(final String municipalityId, final long serviceId, final CreateNormCalculationRequest request) {
		final var persons = toDraftPersons(municipalityId, request.getMembers());
		final var proposal = read(integration.getCalculationProposal(serviceId));
		final var jobStimulus = read(integration.getJobStimulus(serviceId));

		final var base = asObject(proposal.path(CALCULATION_FIELD));
		final var filled = applyDraft(base, request, persons, proposal, LocalDate.now(SWEDISH_TIME));
		final var dated = withDays(filled, persons, findPreviousCalculation(serviceId, request.getFromDate()));
		final var calculation = withJobStimulusIncomes(counting.withCountedDays(counting.placeAndMark(dated, jobStimulus)), proposal.path(INCOME_TYPES));
		final var household = householdSizeOf(calculation, request.getCustomHouseholdSize(), request.getHouseholdSize());

		final var created = createInLifecare(serviceId, CalculationBodyBuilder.create(calculation, household));
		final var calculationId = Optional.ofNullable(integerOrNull(created, "calculationId"))
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, CREATED_WITHOUT_ID));
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(CALCULATION, calculationId, findApplicantPartyId(request), (int) serviceId));

		if (Boolean.TRUE.equals(request.getFinalize())) {
			// Lifecare sets final only on a saved calculation, so the new one is saved again as final.
			return saveAsFinal(municipalityId, calculationId);
		}
		return toView(municipalityId, created);
	}

	/**
	 * Saves the new calculation again as final, the way Lifecare's web app saves one: read for edit, place the members and
	 * mark jobbstimulans, count jobbstimulans on the incomes from the amounts as entered, then Calculation/Update.
	 */
	private NormCalculation saveAsFinal(final String municipalityId, final long calculationId) {
		final var forEdit = read(integration.getCalculationForEdit(calculationId));
		final var saved = asObject(forEdit.path(CALCULATION_FIELD));
		final var jobStimulus = read(integration.getJobStimulus(integer(saved, "serviceId")));
		final var types = forEdit.path(INCOME_TYPES);

		final var placed = counting.placeAndMark(withEnteredIncomes(saved, types), jobStimulus);
		final var calculation = withJobStimulusIncomes(placed, types);

		final var body = CalculationBodyBuilder.update(calculation, householdSizeOfSaved(calculation), true);
		final var answer = read(integration.updateCalculation(calculationId, toBytes(body)));
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(CALCULATION, calculationId, toServiceId(saved)));
		return toView(municipalityId, answer);
	}

	/** A create is never retried: a call Lifecare never answered may still have saved the calculation. */
	private JsonNode createInLifecare(final long serviceId, final ObjectNode body) {
		try {
			return read(integration.createCalculation(serviceId, toBytes(body)));
		} catch (final RuntimeException e) {
			if (e instanceof final ThrowableProblem problem && LIFECARE_REFUSALS.contains(problem.getStatus())) {
				throw e;
			}
			LOG.warn("Calculation/Create on service {} got no answer ({})", serviceId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, CREATE_UNANSWERED);
		}
	}

	private JsonNode findPreviousCalculation(final long serviceId, final LocalDate periodStart) {
		final var listed = read(integration.getLatestCalculation(serviceId));
		return PreviousCalculationPicker.pick(listed, periodStart.toString())
			.flatMap(previous -> Optional.ofNullable(integerOrNull(previous, "calculationId")))
			.map(previousId -> read(integration.getCalculation(previousId)))
			.orElseGet(MissingNode::getInstance);
	}

	private List<DraftPerson> toDraftPersons(final String municipalityId, final List<NormCalculationMemberRequest> members) {
		final var personNumbers = partyIntegration.getPersonNumbers(municipalityId, members.stream().map(NormCalculationMemberRequest::getPartyId).distinct().toList());
		return members.stream().map(member -> new DraftPerson(member, personNumbers.get(member.getPartyId()))).toList();
	}

	private NormCalculation toView(final String municipalityId, final JsonNode calculation) {
		return toNormCalculation(calculation, partyIntegration.getPartyIds(municipalityId, toPersonNumbers(calculation)));
	}

	private static String findApplicantPartyId(final CreateNormCalculationRequest request) {
		return request.getMembers().stream()
			.filter(member -> Boolean.TRUE.equals(member.getApplicant()))
			.map(NormCalculationMemberRequest::getPartyId)
			.findFirst()
			.orElse(null);
	}

	private static String toServiceId(final JsonNode calculation) {
		return Optional.ofNullable(integerOrNull(calculation, "serviceId")).map(String::valueOf).orElse(null);
	}
}
