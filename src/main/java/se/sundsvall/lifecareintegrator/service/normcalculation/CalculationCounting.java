package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareAmountRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculatedAmount;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimuliMarking;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimuliRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePlacement;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePlacementRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareSharedCostRequest;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.findNormRow;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isIncluded;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isPlaced;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.toLifecareAmount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withNormRowNames;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.withPlacedPersons;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.householdSizeChanged;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.needsRecount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.sharedCostShare;

/**
 * The counts Lifecare makes before a calculation is saved, asked the way Lifecare's web app asks them: placing the
 * members on the norm, marking jobbstimulans and each member's amount. Nothing here changes anything in Lifecare.
 * Every method answers a counted copy of the calculation it is handed.
 */
@Component
class CalculationCounting {

	static final String NO_CALCULATION = "Lifecare answered without a calculation";
	static final String NO_SHARED_COST = "Lifecare did not count the shared costs";

	private final ProfessionalWebIntegration integration;

	CalculationCounting(final ProfessionalWebIntegration integration) {
		this.integration = integration;
	}

	/**
	 * Has Lifecare place the included members on the norm and mark who has jobbstimulans in the period. Members left out
	 * are taken off the norm.
	 *
	 * @param  calculation    the calculation
	 * @param  jobStimulus    the service's jobbstimulans periods, as Lifecare answered them
	 * @param  keepPlacements false on a new norm: every member then takes what Lifecare placed it on
	 * @return                the calculation
	 */
	LifecareCalculation placeAndMark(final LifecareCalculation calculation, final LifecareJobStimulus jobStimulus, final boolean keepPlacements) {
		final var placement = integration.getPlacement(new LifecarePlacementRequest(calculation.startDate(), calculation.endDate(), calculation.normId(),
			personsOf(calculation).stream().filter(CalculationPlacement::isIncluded).toList()));

		var placed = withPlacedPersons(calculation, placement.map(LifecarePlacement::calculationPersons).orElse(List.of()), keepPlacements);
		// The norm comes back with its rows and shared costs: the new one's, when the norm was changed.
		placed = withNormRowNames(placement.map(LifecarePlacement::norm).map(placed::withNorm).orElse(placed));

		final var marking = integration.getJobStimuliMarking(new LifecareJobStimuliRequest(placed, jobStimulus));
		return placed.withJobStimuli(marking.map(LifecareJobStimuliMarking::hasApplicantJobStimuli).orElse(null),
			marking.map(LifecareJobStimuliMarking::hasCoApplicantJobStimuli).orElse(null));
	}

	/**
	 * Has Lifecare count the amount of every placed member of a new calculation who is in the household for only some days.
	 */
	LifecareCalculation withCountedDays(final LifecareCalculation calculation) {
		return calculation.withPersons(personsOf(calculation).stream().map(member -> {
			if (isIncluded(member) && isPlaced(member) && hasDays(member)) {
				return countAmount(calculation, member);
			}
			return member;
		}).toList());
	}

	private static boolean hasDays(final LifecareCalculationPerson member) {
		return member.deviationDays() != null && member.deviationDays() > 0;
	}

	/**
	 * Has Lifecare count the amount of every member whose days or norm row changed. On a new norm every member was just
	 * placed afresh, with the amount Lifecare placed it with.
	 *
	 * @param  before      the calculation as it was saved
	 * @param  calculation the changed calculation
	 * @return             the calculation
	 */
	LifecareCalculation withCountedAmounts(final LifecareCalculation before, final LifecareCalculation calculation) {
		if (!Objects.equals(before.normId(), calculation.normId())) {
			return calculation;
		}
		return calculation.withPersons(personsOf(calculation).stream().map(member -> {
			if (needsRecount(before, member)) {
				return countAmount(calculation, member);
			}
			return member;
		}).toList());
	}

	/**
	 * Has Lifecare count the shared costs again when the norm, the household size or the members counted changed, and
	 * takes the members' share of them.
	 *
	 * @param  before      the calculation as it was saved
	 * @param  calculation the changed calculation
	 * @return             the calculation
	 */
	LifecareCalculation withSharedCost(final LifecareCalculation before, final LifecareCalculation calculation) {
		if (!householdSizeChanged(before, calculation)) {
			return calculation;
		}
		return sharedCostShare(calculation).map(shared -> {
			final var amount = integration.getSharedCost(new LifecareSharedCostRequest(calculation.startDate(), calculation.endDate(), shared.normShared()))
				.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_SHARED_COST));
			return calculation.withSharedCost(amount, toLifecareAmount(shared.share(amount.doubleValue())));
		}).orElse(calculation);
	}

	/**
	 * The member's amount for the period, as Lifecare counts it from its norm row and days. The norm row goes along whole.
	 */
	private LifecareCalculationPerson countAmount(final LifecareCalculation calculation, final LifecareCalculationPerson member) {
		return findNormRow(calculation, member.normRowId()).map(row -> {
			final var amount = integration.getCalculatedAmount(new LifecareAmountRequest(member, row, calculation.startDate(), calculation.endDate()))
				.map(LifecareCalculatedAmount::amount)
				.orElse(null);
			return member.withAmount(amount);
		}).orElse(member);
	}
}
