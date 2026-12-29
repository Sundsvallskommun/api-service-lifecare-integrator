package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationHeaderChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberChange;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.json;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.person;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.tree;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeExpense;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeHeader;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeIncome;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.changeMember;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.householdSizeChanged;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.needsRecount;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationRowChanges.sharedCostShare;

class CalculationRowChangesTest {

	private static final String INCOME = """
		{"calculationId":30,"serialNumber":10000,"incomeType":"Aktivitetsstöd","amountApplicant":5600,"applicantSearchDate":"2026-06-17","applicantNote":"",
		 "amountCoApplicant":0,"coApplicantSearchDate":"","grossAmountApplicant":5600,"grossAmountCoApplicant":0,"incomeCode":19}""";

	private static final String EXPENSE = """
		{"calculationId":30,"serialNumber":10000,"expenseCode":3,"expenseType":"Boendekostnad","appliedAmount":%d,"approvedAmount":%d,"note":""}""";

	private static ObjectNode calculation(final String incomes, final String expenses) {
		return json("""
			{"calculationId":30,"normId":1,"normText":"Riksnorm 2026","date":"2026-09-24","startDate":"2026-09-01","endDate":"2026-09-30",
			 "calculationPersons":[{"personId":"19880209T050","personKey":1,"name":"Testsson, Test","normRowId":2,"normRow":"Ensamstående","amount":3940,"included":true,
			   "deviationFromDate":"2026-09-05","deviationToDate":"","personIdFormatted":"880209-T050"},
			  {"personId":"20141201T010","personKey":2,"name":"Testbarn Test, Testar","normRow":null,"amount":0,"included":true,"deviationFromDate":"","deviationToDate":"",
			   "personIdFormatted":"141201-T010"},
			  {"personId":"20150101T020","name":"Ny","included":false}],
			 "norm":{"rows":[{"rowId":12,"name":"Barn 11-14 4390.00","monthlyAmount":4390,"dailyAmount":144},{"rowId":2,"name":"Ensamstående 3940.00"}],
			   "shared":[{"normId":1,"noOfMembers":2,"monthlyAmount":1500},{"normId":1,"noOfMembers":4,"monthlyAmount":2030}]},
			 "calculationIncomes":[%s],"calculationExpenses":[%s],"calculationSpecialExpenses":[],"hasCustomHouseholdSize":false,"isFinalized":false}"""
			.formatted(incomes, expenses));
	}

	private static ObjectNode calculation() {
		return calculation(INCOME, EXPENSE.formatted(5000, 5000));
	}

	private static ObjectNode forEdit() {
		return json("""
			{"norms":[{"normId":1,"name":"Riksnorm 2026"},{"normId":6,"name":"Specnorm"}],
			 "incomeTypes":[{"id":5,"text":"Bostadsbidrag","isActive":false},{"id":19,"text":"Aktivitetsstöd","isActive":true},{"id":1,"text":"Lön efter skatt","isActive":true,"isJobStimulus":true,"jobStimulusPercent":25}],
			 "expenseTypes":[{"id":3,"text":"Boendekostnad","isActive":true},{"id":8,"text":"A-kasseavgift","isActive":true},{"id":9,"text":"Fackavgift","isActive":false}],
			 "specialExpenseTypes":[{"id":3,"text":"Glasögon","isActive":true}]}""");
	}

	private static List<LifecareCalculationType> incomeTypes() {
		return catalogue(forEdit()).incomeTypes();
	}

	private static LifecareCalculation typed(final JsonNode calculation) {
		return CalculationFixtures.calculation(calculation);
	}

	private static ObjectNode header(final ObjectNode calculation, final NormCalculationHeaderChange change) {
		return tree(changeHeader(typed(calculation), catalogue(forEdit()), change));
	}

	private static NormCalculationIncomeChange income(final String action) {
		return NormCalculationIncomeChange.create().withAction(action);
	}

	private static NormCalculationExpenseChange expense(final String action) {
		return NormCalculationExpenseChange.create().withAction(action);
	}

	@Test
	void addsAnIncomeOfALifecareTypeByName() {
		final var changed = changeIncome(typed(calculation()), incomeTypes(), income("add").withTypeName("lön efter skatt ").withAmountApplicant(BigDecimal.valueOf(5000)));

		assertThat(objects(changed, "calculationIncomes").getLast()).isEqualTo(json("""
			{"calculationId":30,"serialNumber":0,"incomeType":"Lön efter skatt","amountApplicant":5000,"applicantSearchDate":"","applicantNote":null,
			 "amountCoApplicant":0,"coApplicantSearchDate":"","grossAmountApplicant":5000,"grossAmountCoApplicant":0,"incomeCode":1,"changeable":true,"isValid":true}"""));
	}

	@Test
	void addsAnIncomeReplacingARowLifecareWouldDrop() {
		final var changed = changeIncome(typed(calculation(INCOME.replace("5600", "0"), EXPENSE.formatted(1, 1))), incomeTypes(),
			income("add").withTypeName("Aktivitetsstöd").withAmountApplicant(BigDecimal.ONE));

		assertThat(objects(changed, "calculationIncomes")).singleElement().satisfies(row -> assertThat(row.path("serialNumber").intValue()).isZero());
	}

	@Test
	void refusesAnIncomeTypeAlreadyThereOrUnknown() {
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("add").withTypeName("Aktivitetsstöd")))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("already has an income of type 'Aktivitetsstöd'");
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("add").withTypeName("Okänd")))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no income type named 'Okänd'");
	}

	@Test
	void refusesATypeLifecareNoLongerOffers() {
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("add").withTypeName("Bostadsbidrag")))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no income type named 'Bostadsbidrag'");
		assertThatThrownBy(() -> changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withTypeId(9)))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no expense type with id 9");
	}

	@Test
	void changesAnIncomeByItsCodeDateAndNoteIncluded() {
		final var changed = changeIncome(typed(calculation()), incomeTypes(), income("change").withRowId("19")
			.withAmountApplicant(BigDecimal.valueOf(6000))
			.withApplicantDate(LocalDate.of(2026, 9, 2))
			.withNote("Enligt beslut"));

		final var row = objects(changed, "calculationIncomes").getFirst();
		assertThat(row.path("amountApplicant").intValue()).isEqualTo(6000);
		assertThat(row.path("grossAmountApplicant").intValue()).isEqualTo(6000);
		assertThat(row.path("applicantSearchDate").stringValue()).isEqualTo("2026-09-02");
		assertThat(row.path("applicantNote").stringValue()).isEqualTo("Enligt beslut");
		assertThat(row.path("coApplicantSearchDate").stringValue()).isEmpty();
	}

	@Test
	void setsTheCoApplicantsAmountAsItsGrossToo() {
		final var changed = changeIncome(typed(calculation()), incomeTypes(), income("change").withRowId("19")
			.withAmountCoApplicant(BigDecimal.valueOf(5000))
			.withCoApplicantDate(LocalDate.of(2026, 9, 3)));

		final var row = objects(changed, "calculationIncomes").getFirst();
		assertThat(row.path("amountCoApplicant").intValue()).isEqualTo(5000);
		assertThat(row.path("grossAmountCoApplicant").intValue()).isEqualTo(5000);
		assertThat(row.path("coApplicantSearchDate").stringValue()).isEqualTo("2026-09-03");
	}

	@Test
	void removesAnIncomeByZeroingIt() {
		final var row = objects(changeIncome(typed(calculation()), incomeTypes(), income("remove").withRowId("19")), "calculationIncomes").getFirst();

		assertThat(row.path("amountApplicant").intValue()).isZero();
		assertThat(row.path("amountCoApplicant").intValue()).isZero();
		assertThat(row.path("applicantNote").isNull()).isTrue();
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("remove").withRowId("20")))
			.hasFieldOrPropertyWithValue("status", NOT_FOUND)
			.hasMessageContaining("no row '20'");
	}

	@Test
	void addsAnExpenseOrASpecialExpenseByLifecareIdIntoItsOwnList() {
		final var plain = changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withTypeId(8).withApprovedAmount(BigDecimal.valueOf(120)));
		final var special = changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withSpecial(true).withTypeId(3)
			.withAppliedAmount(BigDecimal.valueOf(900)).withApprovedAmount(BigDecimal.valueOf(800)));
		final var appliedOnly = changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withTypeId(8).withAppliedAmount(BigDecimal.valueOf(70)));
		final var noAmount = changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withTypeId(8));

		assertThat(objects(plain, "calculationExpenses").getLast()).isEqualTo(json("""
			{"expenseCode":8,"expenseType":"A-kasseavgift","appliedAmount":120,"approvedAmount":120,"note":null,"changeable":true,"markForCopy":false,"showMarkForCopy":false}"""));
		assertThat(objects(special, "calculationSpecialExpenses")).singleElement()
			.satisfies(row -> {
				assertThat(row.path("expenseType").stringValue()).isEqualTo("Glasögon");
				assertThat(row.path("appliedAmount").intValue()).isEqualTo(900);
				assertThat(row.path("approvedAmount").intValue()).isEqualTo(800);
			});
		assertThat(objects(appliedOnly, "calculationExpenses").getLast().path("approvedAmount").intValue()).isEqualTo(70);
		assertThat(objects(noAmount, "calculationExpenses").getLast().path("approvedAmount").intValue()).isZero();
		assertThatThrownBy(() -> changeExpense(typed(calculation()), catalogue(forEdit()), expense("add").withTypeId(99)))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no expense type with id 99");
		assertThatThrownBy(() -> changeExpense(typed(calculation()), catalogue(forEdit()), expense("add")))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining(CalculationRowChanges.NO_TYPE);
	}

	@Test
	void refusesAnAddWithoutTypeAndAnUnknownAction() {
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("add")))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining(CalculationRowChanges.NO_TYPE);
		assertThatThrownBy(() -> changeIncome(typed(calculation()), incomeTypes(), income("move").withRowId("1")))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining("Unknown action 'move'");
		assertThatThrownBy(() -> changeExpense(typed(calculation()), catalogue(forEdit()), expense("move").withRowId("E-3")))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining("Unknown action 'move'");
	}

	@Test
	void changesAndRemovesTheExpenseTheIdNamesAndNoOther() {
		final var saved = calculation(INCOME, EXPENSE.formatted(5000, 5000) + "," + EXPENSE.formatted(200, 200));

		final var changed = changeExpense(typed(saved.deepCopy()), catalogue(forEdit()), expense("change").withRowId("E-3-2").withApprovedAmount(BigDecimal.valueOf(150)).withNote("delvis"));
		assertThat(objects(changed, "calculationExpenses")).extracting(row -> row.path("approvedAmount").intValue()).containsExactly(5000, 150);
		assertThat(objects(changed, "calculationExpenses")).extracting(row -> row.path("appliedAmount").intValue()).containsExactly(5000, 200);
		assertThat(objects(changed, "calculationExpenses").get(1).path("note").stringValue()).isEqualTo("delvis");

		final var removed = changeExpense(typed(saved.deepCopy()), catalogue(forEdit()), expense("remove").withRowId("E-3"));
		assertThat(objects(removed, "calculationExpenses")).extracting(row -> row.path("approvedAmount").intValue()).containsExactly(0, 200);
		assertThat(objects(removed, "calculationExpenses")).extracting(row -> row.path("appliedAmount").intValue()).containsExactly(0, 200);

		assertThatThrownBy(() -> changeExpense(typed(saved), catalogue(forEdit()), expense("change").withRowId("S-3"))).hasFieldOrPropertyWithValue("status", NOT_FOUND);
		assertThatThrownBy(() -> changeExpense(typed(saved), catalogue(forEdit()), expense("change").withRowId("X-3"))).hasFieldOrPropertyWithValue("status", NOT_FOUND);
		assertThatThrownBy(() -> changeExpense(typed(saved), catalogue(forEdit()), expense("change").withRowId("E-3-3"))).hasFieldOrPropertyWithValue("status", NOT_FOUND);
		assertThatThrownBy(() -> changeExpense(typed(saved), catalogue(forEdit()), expense("change"))).hasFieldOrPropertyWithValue("status", BAD_REQUEST);
		assertThatThrownBy(() -> changeIncome(typed(saved), incomeTypes(), income("remove").withRowId(" ")))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining("Give the row to change or remove");
	}

	@Test
	void changesASpecialExpenseByItsId() {
		final var saved = calculation(INCOME, EXPENSE.formatted(5000, 5000));
		saved.set("calculationSpecialExpenses", json("{\"rows\":[" + EXPENSE.formatted(300, 300) + "]}").path("rows"));

		final var changed = changeExpense(typed(saved), catalogue(forEdit()), expense("change").withRowId("S-3").withAppliedAmount(BigDecimal.valueOf(400)));

		assertThat(objects(changed, "calculationSpecialExpenses").getFirst().path("appliedAmount").intValue()).isEqualTo(400);
		assertThat(objects(changed, "calculationExpenses").getFirst().path("appliedAmount").intValue()).isEqualTo(5000);
	}

	@Test
	void changingOnlyTheNoteOnAnExpenseKeepsItsAmounts() {
		final var changed = changeExpense(typed(calculation()), catalogue(forEdit()), expense("change").withRowId("E-3").withNote("bara en kommentar"));

		final var row = objects(changed, "calculationExpenses").getFirst();
		assertThat(row.path("approvedAmount").intValue()).isEqualTo(5000);
		assertThat(row.path("appliedAmount").intValue()).isEqualTo(5000);
		assertThat(row.path("note").stringValue()).isEqualTo("bara en kommentar");
	}

	@Test
	void changingOnlyAnAmountOnAnExpenseKeepsItsNote() {
		final var saved = calculation(INCOME, EXPENSE.formatted(5000, 5000).replace("\"note\":\"\"", "\"note\":\"hyra\""));

		final var row = objects(changeExpense(typed(saved), catalogue(forEdit()), expense("change").withRowId("E-3").withApprovedAmount(BigDecimal.valueOf(4500))), "calculationExpenses").getFirst();

		assertThat(row.path("approvedAmount").intValue()).isEqualTo(4500);
		assertThat(row.path("note").stringValue()).isEqualTo("hyra");
	}

	@Test
	void setsAMembersDaysAndNormRowLeavingItsDatesAsLifecareHasThem() {
		final var changed = changeMember(typed(calculation()), NormCalculationMemberChange.create().withRowId("2").withDays(10).withNormRowId(12));

		final var child = objects(changed, "calculationPersons").get(1);
		assertThat(child.path("deviationDays").intValue()).isEqualTo(10);
		assertThat(child.path("normRowId").intValue()).isEqualTo(12);
		assertThat(child.path("normRow").stringValue()).isEqualTo("Barn 11-14");
		assertThat(objects(changed, "calculationPersons").getFirst().path("deviationFromDate").stringValue()).isEqualTo("2026-09-05");
	}

	@Test
	void setsTheWholePeriodWithoutDaysAndFindsANewMemberByItsPlace() {
		final var changed = changeMember(typed(calculation()), NormCalculationMemberChange.create().withRowId("new-3"));

		assertThat(objects(changed, "calculationPersons").get(2).path("deviationDays").isNull()).isTrue();
		assertThat(objects(changed, "calculationPersons").get(2).has("normRowId")).isFalse();
		assertThatThrownBy(() -> changeMember(typed(calculation()), NormCalculationMemberChange.create().withRowId("2").withNormRowId(99)))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no norm row with id 99");
		assertThatThrownBy(() -> changeMember(typed(calculation()), NormCalculationMemberChange.create().withRowId("9")))
			.hasFieldOrPropertyWithValue("status", NOT_FOUND);
	}

	@Test
	void recountsAMemberWhoseDaysOrNormRowChanged() {
		final var before = calculation();
		final var sameMember = objects(before.deepCopy(), "calculationPersons").getFirst();
		final var otherDays = sameMember.deepCopy().put("deviationDays", 10);
		final var otherRow = sameMember.deepCopy().put("normRowId", 12);
		final var excluded = otherDays.deepCopy().put("included", false);
		final var unplaced = otherDays.deepCopy().put("normRowId", 0);
		final var stranger = otherDays.deepCopy().put("personId", "x");

		assertThat(needsRecount(typed(before), person(sameMember))).isFalse();
		assertThat(needsRecount(typed(before), person(otherDays))).isTrue();
		assertThat(needsRecount(typed(before), person(otherRow))).isTrue();
		assertThat(needsRecount(typed(before), person(excluded))).isFalse();
		assertThat(needsRecount(typed(before), person(unplaced))).isFalse();
		assertThat(needsRecount(typed(before), person(stranger))).isFalse();
	}

	@Test
	void setsAnOwnHouseholdSizeSavedForComingCalculations() {
		final var changed = header(calculation(), NormCalculationHeaderChange.create().withCustomHouseholdSize(true).withHouseholdSize(4));

		assertThat(changed.path("hasCustomHouseholdSize").booleanValue()).isTrue();
		assertThat(changed.path("householdSize").intValue()).isEqualTo(4);
		assertThat(changed.path("saveHouseholdSize").booleanValue()).isTrue();
	}

	@Test
	void takesAnOwnHouseholdSizeOffSoTheMembersCount() {
		final var custom = calculation().put("hasCustomHouseholdSize", true).put("householdSize", 5);

		final var changed = header(custom, NormCalculationHeaderChange.create().withCustomHouseholdSize(false));

		assertThat(changed.path("hasCustomHouseholdSize").booleanValue()).isFalse();
		assertThat(changed.path("householdSize").intValue()).isEqualTo(2);
		assertThat(changed.path("saveHouseholdSize").booleanValue()).isFalse();
		// A size alone is an own size.
		assertThat(header(calculation(), NormCalculationHeaderChange.create().withHouseholdSize(4)).path("hasCustomHouseholdSize").booleanValue()).isTrue();
		assertThat(header(calculation().put("hasCustomHouseholdSize", true), NormCalculationHeaderChange.create().withHouseholdSize(3)).path("householdSize").intValue())
			.isEqualTo(3);
	}

	@Test
	void refusesAnOwnHouseholdSizeWithoutASize() {
		assertThatThrownBy(() -> header(calculation(), NormCalculationHeaderChange.create().withCustomHouseholdSize(true)))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("Give the household's own size");
	}

	@Test
	void putsTheCalculationOnAnotherNorm() {
		final var changed = header(calculation(), NormCalculationHeaderChange.create().withNormId(6));

		assertThat(changed.path("normId").intValue()).isEqualTo(6);
		assertThat(changed.path("normText").stringValue()).isEqualTo("Specnorm");
		assertThat(changed.has("saveHouseholdSize")).isFalse();
		assertThat(header(calculation(), NormCalculationHeaderChange.create().withNormId(1)).path("normText").stringValue()).isEqualTo("Riksnorm 2026");
	}

	@Test
	void refusesANormLifecareDoesNotHave() {
		assertThatThrownBy(() -> header(calculation(), NormCalculationHeaderChange.create().withNormId(99)))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining("no norm with id 99");
	}

	@Test
	void seesWhenTheSharedCostsChange() {
		final var before = calculation();

		assertThat(householdSizeChanged(typed(before), typed(before.deepCopy()))).isFalse();
		assertThat(householdSizeChanged(typed(before), typed(before.deepCopy().put("normId", 6)))).isTrue();
		assertThat(householdSizeChanged(typed(before), typed(before.deepCopy().put("hasCustomHouseholdSize", true).put("householdSize", 4)))).isTrue();
		final var fewer = before.deepCopy();
		((ObjectNode) fewer.path("calculationPersons").get(1)).put("included", false);
		assertThat(householdSizeChanged(typed(before), typed(fewer))).isTrue();
	}

	@Test
	void takesTheMembersShareOfTheSharedCosts() {
		final var custom = calculation().put("hasCustomHouseholdSize", true).put("householdSize", 4);

		final var shared = sharedCostShare(typed(custom)).orElseThrow();

		assertThat(tree(shared.normShared()).path("monthlyAmount").intValue()).isEqualTo(2030);
		// Two members' share of a household of four: 2 030 x 2/4.
		assertThat(shared.share(2030)).isEqualTo(1015);
		assertThat(shared.share(2031)).isEqualTo(1016);
		assertThat(sharedCostShare(typed(calculation())).orElseThrow().size()).isEqualTo(2);
		assertThat(sharedCostShare(typed(custom.deepCopy().put("householdSize", 3)))).isEmpty();
		assertThat(sharedCostShare(typed(json("{\"calculationPersons\":[]}")))).isEmpty();
	}
}
