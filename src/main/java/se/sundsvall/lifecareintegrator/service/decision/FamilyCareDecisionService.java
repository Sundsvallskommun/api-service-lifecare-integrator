package se.sundsvall.lifecareintegrator.service.decision;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReasonsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.SavedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebProperties;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCreatedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.Caller;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DECISION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionViewMapper.toDecisionReasons;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionViewMapper.toDecisionTypes;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionViewMapper.toSavedDecision;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;

/**
 * A service's decisions in Lifecare: the decision types and reasons a decision can be saved with, a saved decision,
 * and saving one the way Lifecare's web app does. The decision maker is the caller's user, or the configured test
 * decision maker. Decision/Create is never retried.
 */
@Service
public class FamilyCareDecisionService {

	static final String NO_PROPOSAL = "Lifecare answered no decision proposal for the service";
	static final String NO_DECISION = "Lifecare answered no decision";
	static final String CREATE_UNANSWERED = "Lifecare did not confirm the decision was saved. Check the service's decisions in Lifecare before saving it again";
	static final String CREATED_WITHOUT_ID = "Lifecare saved the decision but answered without its id. Check the service's decisions in Lifecare before saving it again";
	static final String UPDATE_UNANSWERED = "Lifecare did not confirm the decision was saved";

	/** The amount type Lifecare's calculation view asks a proposal from a normberäkning with. */
	static final String TOTAL_SUM = "TotalSum";

	/** Lifecare's web app asks for a proposal without a normberäkning with an empty amount type and calculation 0. */
	private static final String NO_AMOUNT_TYPE = "";
	private static final long NO_CALCULATION = 0;

	private static final Logger LOG = LoggerFactory.getLogger(FamilyCareDecisionService.class);
	private static final Set<HttpStatus> LIFECARE_REFUSALS = Set.of(BAD_REQUEST, FORBIDDEN, NOT_FOUND, UNPROCESSABLE_CONTENT);

	private final ProfessionalWebIntegration integration;
	private final AccessLogService accessLogService;
	private final ProfessionalWebProperties properties;

	public FamilyCareDecisionService(final ProfessionalWebIntegration integration, final AccessLogService accessLogService,
		final ProfessionalWebProperties properties) {
		this.integration = integration;
		this.accessLogService = accessLogService;
		this.properties = properties;
	}

	public DecisionTypesResponse getDecisionTypes(final String municipalityId, final long serviceId) {
		final var types = toDecisionTypes(readProposal(serviceId, NO_AMOUNT_TYPE, NO_CALCULATION));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, DECISION_PROPOSAL)));
		return DecisionTypesResponse.create().withDecisionTypes(types);
	}

	public DecisionReasonsResponse getDecisionReasons(final long decisionTypeCode) {
		return DecisionReasonsResponse.create().withReasons(toDecisionReasons(integration.getDecisionReasonList(decisionTypeCode)));
	}

	public SavedDecision getDecision(final String municipalityId, final long decisionId) {
		final var saved = readDecision(decisionId);
		accessLogService.logReads(municipalityId, List.of(toFamilyCareObject(DECISION, (int) decisionId, null, saved.serviceId())));
		return toSavedDecision(saved);
	}

	/**
	 * Creates the decision on Lifecare's proposal, read with the normberäkning when one is given, as Lifecare's
	 * calculation view reads it.
	 *
	 * @return the decision's id in Lifecare, as the create answer
	 */
	public CreateResponse createDecision(final String municipalityId, final long serviceId, final Long calculationId, final DecisionRequest request) {
		final var proposal = Optional.ofNullable(calculationId)
			.map(id -> readProposal(serviceId, TOTAL_SUM, id))
			.orElseGet(() -> readProposal(serviceId, NO_AMOUNT_TYPE, NO_CALCULATION));
		final var body = DecisionBodyBuilder.buildCreate(proposal, request, getDecisionMaker());
		final int decisionId = createInLifecare(serviceId, body)
			.map(LifecareCreatedDecision::decisionId)
			.filter(id -> id > 0)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, CREATED_WITHOUT_ID));
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(DECISION, decisionId, String.valueOf(serviceId)));
		return CreateResponse.create().withId(decisionId);
	}

	/** Changes the saved decision. The proposal for its service names the decision types and decision makers. */
	public void updateDecision(final String municipalityId, final long decisionId, final DecisionRequest request) {
		final var saved = readDecision(decisionId);
		final var proposal = readProposal(saved.serviceId(), NO_AMOUNT_TYPE, NO_CALCULATION);
		updateInLifecare(decisionId, DecisionBodyBuilder.buildUpdate(saved, proposal, request, getDecisionMaker()));
		accessLogService.logWrite(municipalityId, UPDATE, toFamilyCareObject(DECISION, (int) decisionId, null, saved.serviceId()));
	}

	private LifecareDecisionProposal readProposal(final long serviceId, final String amountType, final long calculationId) {
		return integration.getProposalForService(serviceId, amountType, calculationId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_PROPOSAL));
	}

	private LifecareDecision readDecision(final long decisionId) {
		return integration.getSavedDecision(decisionId)
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_DECISION));
	}

	private String getDecisionMaker() {
		return Optional.ofNullable(properties.testDecisionMaker())
			.filter(StringUtils::hasText)
			.orElseGet(() -> Caller.current().user());
	}

	/** A create is never retried: a call Lifecare never answered may still have saved the decision. */
	private Optional<LifecareCreatedDecision> createInLifecare(final long serviceId, final LifecareDecision body) {
		try {
			return integration.createDecision(serviceId, body);
		} catch (final RuntimeException e) {
			if (isPassedOn(e)) {
				throw e;
			}
			LOG.warn("Decision/Create on service {} failed ({})", serviceId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, CREATE_UNANSWERED);
		}
	}

	private void updateInLifecare(final long decisionId, final LifecareDecision body) {
		try {
			integration.updateDecision(decisionId, body);
		} catch (final RuntimeException e) {
			if (isPassedOn(e)) {
				throw e;
			}
			LOG.warn("Decision/Update on decision {} failed ({})", decisionId, e.getClass().getSimpleName());
			throw Problem.valueOf(BAD_GATEWAY, UPDATE_UNANSWERED);
		}
	}

	/** Lifecare's refusals, and an open circuit breaker that sent nothing. */
	private static boolean isPassedOn(final RuntimeException e) {
		return (e instanceof final ThrowableProblem problem && LIFECARE_REFUSALS.contains(problem.getStatus())) || e instanceof CallNotPermittedException;
	}
}
