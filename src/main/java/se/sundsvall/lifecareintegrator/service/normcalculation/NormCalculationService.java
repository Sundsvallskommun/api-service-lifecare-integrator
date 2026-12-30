package se.sundsvall.lifecareintegrator.service.normcalculation;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculationsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogue;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.DraftPerson;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.DELETE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toNormCalculationMemberObjects;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toNormCalculationObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationCounting.NO_CALCULATION;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.applyDraft;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.withDays;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.householdSizeOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.householdSizeOfSaved;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.listOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withEnteredIncomes;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withJobStimulusIncomes;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeExpense;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeHeader;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeIncome;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeMember;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toCatalogue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toLatestNormCalculations;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toNormCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toPersonNumbers;

/**
 * A normberäkning created from business values, read, and changed one row at a time. The service makes the calls
 * Lifecare's web app makes to save one: it places the members on the norm, has Lifecare count the amounts, shared costs
 * and jobbstimulans, and sends the body the way the web app does.
 */
@Service
public class NormCalculationService {

	static final String CREATE_UNANSWERED = "Lifecare did not confirm the calculation was saved. Check in Lifecare whether it exists before saving again";
	static final String FINALIZED = "The calculation is saved as final in Lifecare and cannot be changed";
	static final String MORE_THAN_ONE_CHANGE = "Give at most one of header, income, expense and member";
	static final String SAVED_BUT_UNFINISHED = "Lifecare saved the calculation with id %s, but it could not be finished. Read it with that id before saving again";
	static final String CREATED_WITHOUT_ID = "Lifecare saved the calculation but answered without its id. Check in Lifecare before saving again";

	private static final Logger LOG = LoggerFactory.getLogger(NormCalculationService.class);
	private static final ZoneId SWEDISH_TIME = ZoneId.of("Europe/Stockholm");
	private static final Set<HttpStatus> LIFECARE_REFUSALS = Set.of(BAD_REQUEST, FORBIDDEN, NOT_FOUND, UNPROCESSABLE_CONTENT);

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
		if (Boolean.TRUE.equals(request.getCustomHouseholdSize()) && request.getHouseholdSize() == null) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, CalculationRowChanges.NO_HOUSEHOLD_SIZE);
		}
		final var persons = toDraftPersons(municipalityId, request.getMembers());
		final var proposal = integration.getCalculationProposalForService(serviceId);
		final var jobStimulus = readJobStimulus(serviceId);

		final var forCreate = requireCalculation(proposal);
		final var base = forCreate.calculation();
		final var filled = applyDraft(base, request, persons, forCreate, LocalDate.now(SWEDISH_TIME));
		final var dated = withDays(filled, persons, findPreviousCalculation(serviceId, request.getFromDate()));
		final var keepPlacements = Objects.equals(filled.normId(), base.normId());
		final var calculation = withJobStimulusIncomes(counting.withCountedDays(counting.placeAndMark(dated, jobStimulus, keepPlacements)), listOf(forCreate.incomeTypes()));
		final var household = householdSizeOf(calculation, request.getCustomHouseholdSize(), request.getHouseholdSize());

		final var calculationId = createInLifecare(serviceId, CalculationBodyBuilder.create(calculation, household))
			.map(LifecareCreatedCalculation::calculationId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, CREATED_WITHOUT_ID));
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(CALCULATION, calculationId, findApplicantPartyId(request), (int) serviceId));

		try {
			return answerCreated(municipalityId, calculationId, Boolean.TRUE.equals(request.getFinalize()));
		} catch (final RuntimeException e) {
			LOG.warn("Calculation {} was created on service {} but could not be finished ({})", calculationId, serviceId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, SAVED_BUT_UNFINISHED.formatted(calculationId));
		}
	}

	/** Lifecare sets final only on a saved calculation, so a new one to be final is saved again as final. */
	private NormCalculation answerCreated(final String municipalityId, final int calculationId, final boolean finalize) {
		if (finalize) {
			return changeCalculation(municipalityId, calculationId, NormCalculationChange.create().withFinalize(true)).withCatalogue(null);
		}
		final var view = readForEdit(municipalityId, calculationId).withCatalogue(null);
		accessLogService.logReads(municipalityId, toNormCalculationMemberObjects(view));
		return view;
	}

	public NormCalculationCatalogue getCatalogue(final String municipalityId, final long serviceId) {
		final var catalogue = toCatalogue(integration.getCalculationProposalForService(serviceId).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_CALCULATION)));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, CALCULATION_PROPOSAL)));
		return catalogue;
	}

	public LatestNormCalculationsResponse getLatestCalculations(final String municipalityId, final long serviceId) {
		final var listed = integration.getLatestCalculationList(serviceId);
		accessLogService.logReads(municipalityId, listed.stream()
			.map(calculation -> toFamilyCareObject(CALCULATION, calculation.calculationId(), null, toServiceId(calculation)))
			.toList());
		return LatestNormCalculationsResponse.create().withCalculations(toLatestNormCalculations(listed));
	}

	public void deleteCalculation(final String municipalityId, final long calculationId) {
		integration.deleteCalculation(calculationId);
		accessLogService.logWrite(municipalityId, DELETE, toFamilyCareObject(CALCULATION, calculationId, null));
	}

	public NormCalculation getCalculation(final String municipalityId, final long calculationId) {
		final var view = readForEdit(municipalityId, calculationId);
		accessLogService.logReads(municipalityId, Stream.concat(Stream.of(toNormCalculationObject(view)), toNormCalculationMemberObjects(view).stream()).toList());
		return view;
	}

	/**
	 * Makes at most one change to a saved calculation and saves it the way Lifecare's web app saves one: read for edit,
	 * change, place the members and mark jobbstimulans, count the amounts and shared costs that changed, count
	 * jobbstimulans on the incomes from the amounts as entered, then Calculation/Update. Without a change it is counted and
	 * saved again. The answer is read for edit again, so its row ids are the ones the next change looks up.
	 *
	 * @param  municipalityId the municipality
	 * @param  calculationId  the calculation
	 * @param  change         the change, and whether to save it as final
	 * @return                the calculation as Lifecare saved it, with what a change may name
	 */
	public NormCalculation changeCalculation(final String municipalityId, final long calculationId, final NormCalculationChange change) {
		if (Stream.of(change.getHeader(), change.getIncome(), change.getExpense(), change.getMember()).filter(Objects::nonNull).count() > 1) {
			throw Problem.valueOf(BAD_REQUEST, MORE_THAN_ONE_CHANGE);
		}
		final var forEdit = requireCalculation(integration.getCalculationToEdit(calculationId));
		final var before = forEdit.calculation();
		if (Boolean.TRUE.equals(before.isFinalized())) {
			throw Problem.valueOf(UNPROCESSABLE_CONTENT, FINALIZED);
		}
		final var types = listOf(forEdit.incomeTypes());
		final var changed = applyChange(withEnteredIncomes(before, types), forEdit, change);
		final var partyIds = partyIntegration.getPartyIds(municipalityId, toPersonNumbers(before));
		final var jobStimulus = readJobStimulus(before.serviceId());

		final var keepPlacements = Objects.equals(changed.normId(), before.normId());
		final var counted = counting.withCountedAmounts(before, counting.placeAndMark(changed, jobStimulus, keepPlacements));
		final var calculation = withJobStimulusIncomes(counting.withSharedCost(before, counted), types);

		final var body = CalculationBodyBuilder.update(calculation, householdSizeOfSaved(calculation), Boolean.TRUE.equals(change.getFinalize()));
		integration.updateCalculation(calculationId, body);
		accessLogService.logWrite(municipalityId, UPDATE, toNormCalculationObject(toNormCalculation(before, types, partyIds)));
		final var view = toEditView(requireCalculation(integration.getCalculationToEdit(calculationId)), partyIds);
		accessLogService.logReads(municipalityId, toNormCalculationMemberObjects(view));
		return view;
	}

	private NormCalculation readForEdit(final String municipalityId, final long calculationId) {
		final var forEdit = requireCalculation(integration.getCalculationToEdit(calculationId));
		return toEditView(forEdit, partyIntegration.getPartyIds(municipalityId, toPersonNumbers(forEdit.calculation())));
	}

	private static NormCalculation toEditView(final LifecareCalculationForEdit forEdit, final Map<String, String> partyIds) {
		return toNormCalculation(forEdit.calculation(), listOf(forEdit.incomeTypes()), partyIds).withCatalogue(toCatalogue(forEdit));
	}

	private static LifecareCalculationForEdit requireCalculation(final Optional<LifecareCalculationForEdit> answer) {
		return answer.filter(found -> found.calculation() != null).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_CALCULATION));
	}

	/** The service's jobbstimulans periods, to send along with a calculation. */
	private LifecareJobStimulus readJobStimulus(final long serviceId) {
		return integration.getJobStimulusForService(serviceId).orElse(null);
	}

	private static LifecareCalculation applyChange(final LifecareCalculation calculation, final LifecareCalculationForEdit forEdit, final NormCalculationChange change) {
		if (change.getHeader() != null) {
			return changeHeader(calculation, forEdit, change.getHeader());
		}
		if (change.getIncome() != null) {
			return changeIncome(calculation, listOf(forEdit.incomeTypes()), change.getIncome());
		}
		if (change.getExpense() != null) {
			return changeExpense(calculation, forEdit, change.getExpense());
		}
		if (change.getMember() != null) {
			return changeMember(calculation, change.getMember());
		}
		return calculation;
	}

	/** A create is never retried: a call Lifecare never answered may still have saved the calculation. */
	private Optional<LifecareCreatedCalculation> createInLifecare(final long serviceId, final LifecareCalculation body) {
		try {
			return integration.createCalculation(serviceId, body);
		} catch (final RuntimeException e) {
			if (e instanceof final ThrowableProblem problem && LIFECARE_REFUSALS.contains(problem.getStatus())) {
				throw e;
			}
			if (e instanceof CallNotPermittedException) {
				throw e;
			}
			LOG.warn("Calculation/Create on service {} failed ({})", serviceId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, CREATE_UNANSWERED);
		}
	}

	private Optional<LifecareCalculation> findPreviousCalculation(final long serviceId, final LocalDate periodStart) {
		return PreviousCalculationPicker.pick(integration.getLatestCalculationList(serviceId), periodStart.toString())
			.map(LifecareListedCalculation::calculationId)
			.flatMap(integration::getSavedCalculation);
	}

	private List<DraftPerson> toDraftPersons(final String municipalityId, final List<NormCalculationMemberRequest> members) {
		final var personNumbers = partyIntegration.getPersonNumbers(municipalityId, members.stream().map(NormCalculationMemberRequest::getPartyId).distinct().toList());
		return members.stream().map(member -> new DraftPerson(member, personNumbers.get(member.getPartyId()))).toList();
	}

	private static String findApplicantPartyId(final CreateNormCalculationRequest request) {
		return request.getMembers().stream()
			.filter(member -> Boolean.TRUE.equals(member.getApplicant()))
			.map(NormCalculationMemberRequest::getPartyId)
			.findFirst()
			.orElse(null);
	}

	/** The list also gives the person's calculations of an investigation, with service 0. */
	private static Integer toServiceId(final LifecareListedCalculation calculation) {
		return Optional.ofNullable(calculation.serviceId()).filter(id -> id > 0).orElse(null);
	}
}
