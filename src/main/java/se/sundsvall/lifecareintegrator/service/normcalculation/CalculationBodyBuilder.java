package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;

import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.expensesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.incomesOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.isPlaced;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationPlacement.specialExpensesOf;

/**
 * The bodies of {@code Calculation/Create} and {@code Calculation/Update}, the way Lifecare's web app sends them
 * (captures 2026-09-24). This is the fragile part of the integration and the only place that knows the shape.
 *
 * <p>
 * Lifecare's web app is a Knockout application, and it sends its view-model's internal state along with every member:
 * </p>
 * <ul>
 * <li>{@code isValid: true} on every member;</li>
 * <li>{@code normSubscription}, {@code dateSubscriptions} (two of them) and {@code daySubscription}: Knockout
 * subscription objects of the shape {da, Jb, Kb, hb} where da holds the observed value (the norm row id, an empty date,
 * the member's days) and Jb, Kb, hb are always false, null, null. The days go as a string, deviationDays included, as
 * the web app's number field holds them. A member not placed on the norm goes without a normRowId at all, and its
 * normSubscription without da;</li>
 * <li>the household size twice: in Lifecare's own camelCase fields where Lifecare read it (Update only), and again in
 * the PascalCase fields HasCustomHouseholdSize, HouseholdSize and NumberOfFamilyMembers appended at the end of the
 * body.</li>
 * </ul>
 *
 * <p>
 * Lifecare accepts the bodies without these additions in some cases and silently loses data in others, which is why
 * they are reproduced exactly rather than trimmed. Lifecare's fields go first, the web app's additions last.
 * </p>
 */
final class CalculationBodyBuilder {

	private static final String CHANGEABLE = "changeable";
	private static final String IS_VALID = "isValid";
	private static final String DEVIATION_DAYS = "deviationDays";
	private static final String NUMBER_OF_FAMILY_MEMBERS = "numberOfFamilyMembers";

	private CalculationBodyBuilder() {}

	/**
	 * The household size as it goes to Lifecare.
	 *
	 * @param custom  whether the household has an own size (Annan hushållsstorlek)
	 * @param size    the size the gemensamma kostnader are counted on
	 * @param members the members included
	 */
	record HouseholdSize(boolean custom, int size, int members) {}

	/**
	 * The Create body: the filled underlag with the web app's additions, every row marked changeable (and incomes valid),
	 * the three fields the web app leaves out of a new beräkning dropped, and the household size in its PascalCase fields
	 * at the end.
	 *
	 * @param  calculation the filled and placed beräkning
	 * @param  household   the household size
	 * @return             the body
	 */
	static LifecareCalculation create(final LifecareCalculation calculation, final HouseholdSize household) {
		final var other = new LinkedHashMap<>(calculation.other());
		other.remove("aktualiseringId");
		other.remove(NUMBER_OF_FAMILY_MEMBERS);
		final var body = calculation
			.withPersons(personsOf(calculation).stream().map(CalculationBodyBuilder::toSentPerson).toList())
			.withIncomes(incomesOf(calculation).stream().map(row -> row.withOther(withMarkings(row.other(), true))).toList())
			.withExpenses(expensesOf(calculation).stream().map(row -> row.withOther(withMarkings(row.other(), false))).toList(),
				specialExpensesOf(calculation).stream().map(row -> row.withOther(withMarkings(row.other(), false))).toList())
			.withHouseholdSize(null, calculation.hasCustomHouseholdSize())
			.withOther(other);
		return withHouseholdFields(body, household);
	}

	/**
	 * The Update body: the saved beräkning as read for edit with the changes, members as the web app sends them, incomes
	 * marked changeable and valid, and the household size both where Lifecare read it and in the PascalCase fields at the
	 * end. Finalize saves it as slutlig: the same call with isFinalized set, after which Lifecare allows no change.
	 *
	 * @param  calculation the changed beräkning
	 * @param  household   the household size
	 * @param  finalize    whether to save it as slutlig
	 * @return             the body
	 */
	static LifecareCalculation update(final LifecareCalculation calculation, final HouseholdSize household, final boolean finalize) {
		final var body = calculation
			.withPersons(personsOf(calculation).stream().map(CalculationBodyBuilder::toSentPerson).toList())
			.withIncomes(incomesOf(calculation).stream().map(row -> row.withOther(withMarkings(row.other(), true))).toList())
			.withHouseholdSize(household.size(), calculation.hasCustomHouseholdSize())
			.withFinalized(finalize || Boolean.TRUE.equals(calculation.isFinalized()));
		return withHouseholdFields(body.withOther(withField(body.other(), NUMBER_OF_FAMILY_MEMBERS, household.members())), household);
	}

	/**
	 * A member the way the web app sends it: isValid and its Knockout subscriptions added, and a member never placed on
	 * the norm without a normRowId at all.
	 */
	static LifecareCalculationPerson toSentPerson(final LifecareCalculationPerson person) {
		final var other = new LinkedHashMap<>(person.other());
		Integer normRowId = null;
		final Map<String, Object> normSubscription;
		if (isPlaced(person)) {
			normRowId = person.normRowId();
			normSubscription = toSubscription(normRowId);
		} else {
			normSubscription = toSubscriptionWithoutValue();
		}
		other.put(IS_VALID, true);
		other.put("normSubscription", normSubscription);
		other.put("dateSubscriptions", List.of(toSubscription(""), toSubscription("")));
		// The web app sends the days as its number field holds them, a string (capture 2026-09-30); Lifecare answers with a
		// number.
		var sentDays = other.get(DEVIATION_DAYS);
		if (sentDays instanceof final Number days) {
			sentDays = String.valueOf(days.intValue());
			other.put(DEVIATION_DAYS, sentDays);
		}
		other.put("daySubscription", toSubscription(sentDays));
		return person.withNormRowId(normRowId).withOther(other);
	}

	/** The fields with one set: in its place when it is there, else last. */
	static Map<String, Object> withField(final Map<String, Object> other, final String field, final Object value) {
		final var changed = new LinkedHashMap<>(other);
		changed.put(field, value);
		return changed;
	}

	/** A row's fields with the web app's markings: changeable, and valid on an income. */
	static Map<String, Object> withMarkings(final Map<String, Object> other, final boolean valid) {
		final var marked = withField(other, CHANGEABLE, true);
		if (valid) {
			marked.put(IS_VALID, true);
		}
		return marked;
	}

	/** A Knockout subscription observing the value. */
	private static Map<String, Object> toSubscription(final Object value) {
		final var subscription = new LinkedHashMap<String, Object>();
		subscription.put("da", value);
		subscription.putAll(toSubscriptionWithoutValue());
		return subscription;
	}

	/** A Knockout subscription whose observed value is undefined, which JSON leaves out. */
	private static Map<String, Object> toSubscriptionWithoutValue() {
		final var subscription = new LinkedHashMap<String, Object>();
		subscription.put("Jb", false);
		subscription.put("Kb", null);
		subscription.put("hb", null);
		return subscription;
	}

	private static LifecareCalculation withHouseholdFields(final LifecareCalculation body, final HouseholdSize household) {
		final var other = new LinkedHashMap<>(body.other());
		other.put("HasCustomHouseholdSize", household.custom());
		other.put("HouseholdSize", household.size());
		other.put("NumberOfFamilyMembers", household.members());
		return body.withOther(other);
	}
}
