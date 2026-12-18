package se.sundsvall.lifecareintegrator.service.normcalculation;

import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;
import tools.jackson.databind.node.ObjectNode;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationBodyBuilder.PERSONS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.NODES;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.array;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.integer;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.numberNode;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.same;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.setOrRemove;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.truthy;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.AMOUNT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.DEVIATION_DAYS;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.INCLUDED;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.NORM_ROW_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.normRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withNormRowNames;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withPlacedPersons;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.householdSizeChanged;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.needsRecount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.sharedCostShare;

/**
 * The counts Lifecare makes before a calculation is saved, asked the way Lifecare's web app asks them: placing the
 * members on the norm, marking jobbstimulans and each member's amount. Nothing here changes anything
 * in Lifecare. Every method changes the calculation it is handed.
 */
@Component
class CalculationCounting {

	static final String NO_CALCULATION = "Lifecare answered without a calculation";
	static final String NO_SHARED_COST = "Lifecare did not count the shared costs";

	private static final String START_DATE = "startDate";
	private static final String END_DATE = "endDate";
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final ProfessionalWebIntegration integration;

	CalculationCounting(final ProfessionalWebIntegration integration) {
		this.integration = integration;
	}

	/**
	 * Has Lifecare place the included members on the norm and mark who has jobbstimulans in the period. Members left out
	 * are taken off the norm.
	 *
	 * @param  calculation    the calculation
	 * @param  jobStimulus    the service's jobbstimulans periods
	 * @param  keepPlacements false on a new norm: every member then takes what Lifecare placed it on
	 * @return                the calculation
	 */
	ObjectNode placeAndMark(final ObjectNode calculation, final JsonNode jobStimulus, final boolean keepPlacements) {
		final var body = NODES.objectNode();
		body.set(START_DATE, calculation.path(START_DATE).deepCopy());
		body.set(END_DATE, calculation.path(END_DATE).deepCopy());
		body.set(NORM_ID, calculation.path(NORM_ID).deepCopy());
		body.set(PERSONS, array(objects(calculation, PERSONS).stream().filter(person -> truthy(person, INCLUDED)).map(ObjectNode::deepCopy).toList()));
		final var placed = read(integration.placePersons(toBytes(body)));

		withPlacedPersons(calculation, objects(placed, PERSONS), keepPlacements);
		// The norm comes back with its rows and shared costs: the new one's, when the norm was changed.
		final var norm = placed.path(NORM);
		if (!norm.isMissingNode() && !norm.isNull()) {
			calculation.set(NORM, norm.deepCopy());
		}
		withNormRowNames(calculation);

		final var marking = NODES.objectNode();
		marking.set("calculation", calculation.deepCopy());
		marking.set("jobStimulus", jobStimulus);
		final var marked = read(integration.getCalculationJobStimuli(toBytes(marking)));
		setOrRemove(calculation, "hasApplicantJobStimuli", marked.path("hasApplicantJobStimuli"));
		setOrRemove(calculation, "hasCoApplicantJobStimuli", marked.path("hasCoApplicantJobStimuli"));
		return calculation;
	}

	/**
	 * Has Lifecare count the amount of every placed member of a new calculation who is in the household for only some days.
	 */
	ObjectNode withCountedDays(final ObjectNode calculation) {
		objects(calculation, PERSONS).stream()
			.filter(member -> truthy(member, INCLUDED) && integer(member, NORM_ROW_ID) > 0 && integer(member, DEVIATION_DAYS) > 0)
			.forEach(member -> countAmount(calculation, member));
		return calculation;
	}

	/**
	 * Has Lifecare count the amount of every member whose days or norm row changed. On a new norm every member was just
	 * placed afresh, with the amount Lifecare placed it with.
	 *
	 * @param  before      the calculation as it was saved
	 * @param  calculation the changed calculation
	 * @return             the calculation
	 */
	ObjectNode withCountedAmounts(final JsonNode before, final ObjectNode calculation) {
		if (!same(before.path(NORM_ID), calculation.path(NORM_ID))) {
			return calculation;
		}
		objects(calculation, PERSONS).stream()
			.filter(member -> needsRecount(before, member))
			.forEach(member -> countAmount(calculation, member));
		return calculation;
	}

	/**
	 * Has Lifecare count the shared costs again when the norm, the household size or the members counted changed, and
	 * takes the members' share of them.
	 *
	 * @param  before      the calculation as it was saved
	 * @param  calculation the changed calculation
	 * @return             the calculation
	 */
	ObjectNode withSharedCost(final JsonNode before, final ObjectNode calculation) {
		if (!householdSizeChanged(before, calculation)) {
			return calculation;
		}
		sharedCostShare(calculation).ifPresent(shared -> {
			final var body = NODES.objectNode();
			body.set(START_DATE, calculation.path(START_DATE).deepCopy());
			body.set(END_DATE, calculation.path(END_DATE).deepCopy());
			body.set("normShared", shared.normShared().deepCopy());
			final var amount = read(integration.getCalculationSharedCost(toBytes(body)));
			if (!amount.isNumber()) {
				throw Problem.valueOf(BAD_GATEWAY, NO_SHARED_COST);
			}
			calculation.set("amountForHouseholdSize", amount.deepCopy());
			calculation.set("commonHouseholdCost", numberNode(shared.share(amount.doubleValue())));
		});
		return calculation;
	}

	/**
	 * The member's amount for the period, as Lifecare counts it from its norm row and days. The norm row goes along whole.
	 */
	private void countAmount(final ObjectNode calculation, final ObjectNode member) {
		normRow(calculation, member.path(NORM_ROW_ID)).ifPresent(row -> {
			final var body = NODES.objectNode();
			body.set("person", member.deepCopy());
			body.set("normRow", row.deepCopy());
			body.set(START_DATE, calculation.path(START_DATE).deepCopy());
			body.set(END_DATE, calculation.path(END_DATE).deepCopy());
			setOrRemove(member, AMOUNT, read(integration.getCalculationAmount(toBytes(body))).path("amount"));
		});
	}

	/** Lifecare's JSON, a missing node when it answered nothing. */
	static JsonNode read(final byte[] json) {
		if (json == null || json.length == 0) {
			return MissingNode.getInstance();
		}
		return JSON.readTree(json);
	}

	static byte[] toBytes(final JsonNode node) {
		return JSON.writeValueAsBytes(node);
	}

	static ObjectNode asObject(final JsonNode node) {
		if (node instanceof final ObjectNode object) {
			return object;
		}
		throw Problem.valueOf(BAD_GATEWAY, NO_CALCULATION);
	}
}
