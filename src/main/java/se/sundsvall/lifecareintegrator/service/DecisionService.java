package se.sundsvall.lifecareintegrator.service;

import generated.se.sundsvall.elderlycare.WEECIntegrationContractsDecisionV1Decision;
import generated.se.sundsvall.elderlycare.WEECIntegrationContractsDecisionV1LssDecision;
import generated.se.sundsvall.familycare.PersonBasedDecisionDTO;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.common.Decision;
import se.sundsvall.lifecareintegrator.api.model.common.DecisionsResponse;
import se.sundsvall.lifecareintegrator.api.model.common.SourceStatus;
import se.sundsvall.lifecareintegrator.integration.elderlycare.ElderlyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.employee.EmployeeIntegration;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper;
import se.sundsvall.lifecareintegrator.service.mapper.ElderlyCareDecisionMapper;
import se.sundsvall.lifecareintegrator.service.mapper.FamilyCareDecisionMapper;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.LAW_LSS;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.LAW_SOL;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.SOURCE_ELDERLY_CARE;
import static se.sundsvall.lifecareintegrator.api.model.common.DecisionConstants.SOURCE_FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.api.model.common.SourceStatus.STATUS_OK;
import static se.sundsvall.lifecareintegrator.api.model.common.SourceStatus.STATUS_UNAVAILABLE;
import static se.sundsvall.lifecareintegrator.configuration.Redactor.describeRedacted;

/**
 * The unified decision read: gathers decisions from the three Lifecare decision sources (EC SoL, EC LSS and FC) and
 * merges them. A source Lifecare cannot answer does not fail the request — its decisions are omitted and the source is
 * reported as UNAVAILABLE in the response. A failure after Lifecare has answered, such as Party's, fails the request.
 *
 * <p>
 * The single-decision read addresses one source: a decision id is only unique within its source system, so the caller
 * names the source (and, for elderly care, the law) along with the id. EC serves a decision by id for any person, so
 * the decision is checked against the party before it is published; FC has no by-id read at all, so the party's
 * decisions are listed and the one with the id picked out. Either way a decision that does not belong to the party is
 * reported as not found — never as forbidden, which would confirm that the id exists.
 */
@Service
public class DecisionService {

	static final String LAW_REQUIRED = "'law' is required when 'source' is %s".formatted(SOURCE_ELDERLY_CARE);
	static final String LAW_NOT_APPLICABLE = "'law' is not applicable when 'source' is %s".formatted(SOURCE_FAMILY_CARE);
	static final String DECISION_NOT_FOUND = "No decision with id '%s' found in source %s for partyId '%s'";

	private static final Logger LOG = LoggerFactory.getLogger(DecisionService.class);

	private final PartyIntegration partyIntegration;
	private final ElderlyCareIntegration elderlyCareIntegration;
	private final FamilyCareIntegration familyCareIntegration;
	private final EmployeeIntegration employeeIntegration;
	private final AccessLogService accessLogService;

	public DecisionService(
		final PartyIntegration partyIntegration,
		final ElderlyCareIntegration elderlyCareIntegration,
		final FamilyCareIntegration familyCareIntegration,
		final EmployeeIntegration employeeIntegration,
		final AccessLogService accessLogService) {
		this.partyIntegration = partyIntegration;
		this.elderlyCareIntegration = elderlyCareIntegration;
		this.familyCareIntegration = familyCareIntegration;
		this.employeeIntegration = employeeIntegration;
		this.accessLogService = accessLogService;
	}

	public DecisionsResponse getDecisions(final String municipalityId, final String partyId, final LocalDate from, final LocalDate to) {
		validateWindow(from, to);
		final var everything = DateWindow.of(null, null);
		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);

		final var results = List.of(
			readSource(SOURCE_ELDERLY_CARE, LAW_SOL, () -> elderlyCareIntegration.getSolDecisions(personNumber),
				solDecisions -> toSolDecisions(municipalityId, solDecisions, from, to)),
			readSource(SOURCE_ELDERLY_CARE, LAW_LSS, () -> elderlyCareIntegration.getLssDecisions(personNumber),
				lssDecisions -> toLssDecisions(municipalityId, lssDecisions, from, to)),
			readSource(SOURCE_FAMILY_CARE, null, () -> familyCareIntegration.getAllDecisions(personNumber, everything.start(), everything.end()),
				familyCareDecisions -> toFamilyCareDecisions(municipalityId, familyCareDecisions, from, to)));

		final var response = DecisionsResponse.create()
			.withDecisions(results.stream()
				.flatMap(result -> result.decisions().stream())
				.sorted(Comparator.comparing(Decision::getDecided, Comparator.nullsLast(Comparator.reverseOrder())))
				.toList())
			.withSources(results.stream()
				.map(SourceResult::status)
				.toList());
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toDecisionObjects(response.getDecisions(), partyId));
		return response;
	}

	/**
	 * EC has no decision-date filter (its gt/lt track modification time), so decisions are filtered on validity overlap.
	 */
	private List<Decision> toSolDecisions(final String municipalityId, final List<WEECIntegrationContractsDecisionV1Decision> solDecisions, final LocalDate from, final LocalDate to) {
		final var caseworkerNames = getCaseworkerNames(municipalityId, ElderlyCareDecisionMapper.collectUnnamedSolCaseworkerIds(solDecisions));
		return solDecisions.stream()
			.map(decision -> ElderlyCareDecisionMapper.toDecision(decision, caseworkerNames))
			.filter(decision -> overlapsWindow(decision, from, to))
			.toList();
	}

	/** Filtered on validity overlap, as {@link #toSolDecisions}. */
	private List<Decision> toLssDecisions(final String municipalityId, final List<WEECIntegrationContractsDecisionV1LssDecision> lssDecisions, final LocalDate from, final LocalDate to) {
		final var caseworkerNames = getCaseworkerNames(municipalityId, ElderlyCareDecisionMapper.collectUnnamedLssCaseworkerIds(lssDecisions));
		return lssDecisions.stream()
			.map(decision -> ElderlyCareDecisionMapper.toDecision(decision, caseworkerNames))
			.filter(decision -> overlapsWindow(decision, from, to))
			.toList();
	}

	/**
	 * FC's own date filter is on the decision date, so all the person's decisions are read and filtered on validity
	 * overlap, as {@link #toSolDecisions}.
	 */
	private List<Decision> toFamilyCareDecisions(final String municipalityId, final List<PersonBasedDecisionDTO> familyCareDecisions, final LocalDate from, final LocalDate to) {
		final var partyIdsByPersonNumber = partyIntegration.getPartyIds(municipalityId, FamilyCareDecisionMapper.collectPersonNumbers(familyCareDecisions));
		return familyCareDecisions.stream()
			.map(decision -> FamilyCareDecisionMapper.toDecision(decision, partyIdsByPersonNumber))
			.filter(decision -> overlapsWindow(decision, from, to))
			.toList();
	}

	/**
	 * A single decision, addressed by (source, law, decisionId) as published on the decision list. Unlike the list, an
	 * unreachable source fails the request — there is no partial result to fall back on.
	 *
	 * @param law the law for an ELDERLY_CARE decision; SFB decisions are served by the LSS source, so LSS and SFB
	 *            address the same id space. Must be left out for FAMILY_CARE.
	 */
	public Decision getDecision(final String municipalityId, final String partyId, final String decisionId, final String source, final String law) {
		validateLaw(source, law);

		final var personNumber = partyIntegration.getPersonNumber(municipalityId, partyId);

		final var decision = findDecision(municipalityId, personNumber, decisionId, source, law)
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, DECISION_NOT_FOUND.formatted(decisionId, describeSource(source, law), partyId)));
		accessLogService.logReads(municipalityId, AccessedObjectMapper.toDecisionObjects(List.of(decision), partyId));
		return decision;
	}

	private Optional<Decision> findDecision(final String municipalityId, final String personNumber, final String decisionId, final String source, final String law) {
		if (SOURCE_FAMILY_CARE.equals(source)) {
			return findFamilyCareDecision(municipalityId, personNumber, decisionId);
		}

		if (LAW_SOL.equals(law)) {
			return elderlyCareIntegration.getSolDecision(decisionId)
				.filter(decision -> personNumber.equals(decision.getPersonId()))
				.map(decision -> resolveSolDecision(municipalityId, decision));
		}
		return elderlyCareIntegration.getLssDecision(decisionId)
			.filter(decision -> personNumber.equals(decision.getPersonId()))
			.map(decision -> resolveLssDecision(municipalityId, decision));
	}

	private Decision resolveSolDecision(final String municipalityId, final WEECIntegrationContractsDecisionV1Decision decision) {
		final var caseworkerNames = getCaseworkerNames(municipalityId, ElderlyCareDecisionMapper.collectUnnamedSolCaseworkerIds(List.of(decision)));
		return ElderlyCareDecisionMapper.toDecision(decision, caseworkerNames);
	}

	private Decision resolveLssDecision(final String municipalityId, final WEECIntegrationContractsDecisionV1LssDecision decision) {
		final var caseworkerNames = getCaseworkerNames(municipalityId, ElderlyCareDecisionMapper.collectUnnamedLssCaseworkerIds(List.of(decision)));
		return ElderlyCareDecisionMapper.toDecision(decision, caseworkerNames);
	}

	/**
	 * FC has no by-id decision read, so all the party's decisions are listed and the one with the id is picked out. The
	 * list is person-scoped by construction, so no ownership check is needed here.
	 */
	private Optional<Decision> findFamilyCareDecision(final String municipalityId, final String personNumber, final String decisionId) {
		final var window = DateWindow.of(null, null);

		return familyCareIntegration.getAllDecisions(personNumber, window.start(), window.end()).stream()
			.filter(decision -> decisionId.equals(String.valueOf(decision.getId())))
			.findFirst()
			.map(decision -> resolveFamilyCareDecision(municipalityId, decision));
	}

	private Decision resolveFamilyCareDecision(final String municipalityId, final PersonBasedDecisionDTO decision) {
		final var partyIdsByPersonNumber = partyIntegration.getPartyIds(municipalityId, FamilyCareDecisionMapper.collectPersonNumbers(List.of(decision)));
		return FamilyCareDecisionMapper.toDecision(decision, partyIdsByPersonNumber);
	}

	private static void validateWindow(final LocalDate from, final LocalDate to) {
		if (from != null && to != null && from.isAfter(to)) {
			throw Problem.valueOf(BAD_REQUEST, DateWindow.INVALID_DATE_WINDOW);
		}
	}

	private static void validateLaw(final String source, final String law) {
		if (SOURCE_ELDERLY_CARE.equals(source) && law == null) {
			throw Problem.valueOf(BAD_REQUEST, LAW_REQUIRED);
		}
		if (SOURCE_FAMILY_CARE.equals(source) && law != null) {
			throw Problem.valueOf(BAD_REQUEST, LAW_NOT_APPLICABLE);
		}
	}

	private static String describeSource(final String source, final String law) {
		return Optional.ofNullable(law)
			.map(value -> "%s (%s)".formatted(source, value))
			.orElse(source);
	}

	private Map<String, String> getCaseworkerNames(final String municipalityId, final List<String> caseworkerIds) {
		final var names = new HashMap<String, String>();
		caseworkerIds.forEach(caseworkerId -> employeeIntegration.getFullName(municipalityId, caseworkerId)
			.ifPresent(name -> names.put(caseworkerId, name)));
		return names;
	}

	/** Only Lifecare's read can make the source UNAVAILABLE; turning its answer into decisions is outside the catch. */
	private <T> SourceResult readSource(final String source, final String law, final Supplier<List<T>> lifecareRead, final Function<List<T>, List<Decision>> toDecisions) {
		final List<T> answer;
		try {
			answer = lifecareRead.get();
		} catch (final RuntimeException e) {
			// Described rather than logged as a throwable: a Feign failure carries the request URL in its message, and
			// that URL holds the API key and the personnummer. See Redactor. The stack trace is dropped with it —
			// it is Feign plumbing, and the cause chain in the description is what identifies the failure.
			LOG.warn("Decision source {} ({}) is unavailable: {}", source, law, describeRedacted(e));
			return new SourceResult(List.of(), toSourceStatus(source, law, STATUS_UNAVAILABLE));
		}
		return new SourceResult(toDecisions.apply(answer), toSourceStatus(source, law, STATUS_OK));
	}

	private static SourceStatus toSourceStatus(final String source, final String law, final String status) {
		return SourceStatus.create()
			.withSource(source)
			.withLaw(law)
			.withStatus(status);
	}

	private static boolean overlapsWindow(final Decision decision, final LocalDate from, final LocalDate to) {
		final var validFrom = decision.getValidFrom();
		final var validTo = decision.getValidTo();
		final var startsBeforeWindowEnd = to == null || validFrom == null || !validFrom.isAfter(to);
		final var endsAfterWindowStart = from == null || validTo == null || !validTo.isBefore(from);
		return startsBeforeWindowEnd && endsAfterWindowStart;
	}

	private record SourceResult(List<Decision> decisions, SourceStatus status) {}
}
