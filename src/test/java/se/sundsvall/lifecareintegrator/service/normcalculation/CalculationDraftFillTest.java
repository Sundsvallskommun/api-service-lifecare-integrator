package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.DraftPerson;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.MissingNode;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.NOT_IN_HOUSEHOLD;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.applyDraft;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.identityKey;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.withDays;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.CHILD_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.blank;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.calculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogues;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.json;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.objects;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.personsOf;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.request;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.tree;

class CalculationDraftFillTest {

	private static final LocalDate TODAY = LocalDate.of(2026, 9, 24);
	private static final String APPLICANT_NUMBER = "880209-T050";
	private static final String CHILD_NUMBER = "141201-T010";

	private static ObjectNode fill(final CreateNormCalculationRequest request, final String... numbers) {
		return tree(applyDraft(calculation(blank()), request, personsOf(request, numbers), catalogue(catalogues()), TODAY));
	}

	private static ObjectNode withDaysOf(final ObjectNode filled, final List<DraftPerson> persons, final JsonNode previous) {
		return tree(withDays(calculation(filled), persons, Optional.of(previous).filter(found -> !found.isMissingNode()).map(CalculationFixtures::calculation)));
	}

	@Test
	void fillsTheProposalFromTheRequest() {
		final var calculation = fill(request(), APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(calculation.path("startDate").stringValue()).isEqualTo("2026-09-01");
		assertThat(calculation.path("endDate").stringValue()).isEqualTo("2026-09-30");
		assertThat(calculation.path("date").stringValue()).isEqualTo("2026-09-24");
		assertThat(calculation.path("normId").intValue()).isEqualTo(1);
		assertThat(objects(calculation, "calculationPersons"))
			.extracting(member -> member.path("name").stringValue(), member -> member.path("included").booleanValue())
			.containsExactly(tuple("Testsson, Test", true), tuple("Testbarn Test, Testar", false));
		// An income type the proposal lacks gets a row of its own; the default one stays at 0.
		assertThat(objects(calculation, "calculationIncomes"))
			.extracting(row -> row.path("incomeCode").intValue(), row -> row.path("amountApplicant").doubleValue())
			.containsExactly(tuple(1, 0.0), tuple(27, 1500.0));
		assertThat(objects(calculation, "calculationIncomes").get(1).path("amountApplicant").isInt()).isTrue();
		assertThat(objects(calculation, "calculationExpenses"))
			.extracting(row -> row.path("expenseType").stringValue(), row -> row.path("appliedAmount").doubleValue(), row -> row.path("approvedAmount").doubleValue(),
				row -> row.path("note").stringValue(null))
			.containsExactly(tuple("A-kasseavgift", 454.0, 454.0, "jkljkl"), tuple("Boendekostnad", 6000.0, 5500.0, null));
		assertThat(objects(calculation, "calculationSpecialExpenses"))
			.extracting(row -> row.path("expenseType").stringValue(), row -> row.path("approvedAmount").doubleValue())
			.containsExactly(tuple("Tandvård", 300.0));
		assertThat(calculation.path("hasCustomHouseholdSize").booleanValue()).isFalse();
	}

	@Test
	void leavesTheBaseUntouched() {
		final var base = blank();
		final var before = base.deepCopy();

		applyDraft(calculation(base), request(), personsOf(request(), APPLICANT_NUMBER, CHILD_NUMBER), catalogue(catalogues()), TODAY);

		assertThat(base).isEqualTo(before);
	}

	@Test
	void matchesNamesTrimmedIgnoringCase() {
		final var request = request().withNormName(" nettonorm 2026")
			.withIncomes(List.of(NormCalculationIncomeRequest.create().withTypeName("lön efter skatt ").withAmountApplicant(BigDecimal.valueOf(5000))));

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(calculation.path("normId").intValue()).isEqualTo(3);
		assertThat(calculation.path("normText").stringValue()).isEqualTo("Nettonorm 2026");
		assertThat(objects(calculation, "calculationIncomes"))
			.extracting(row -> row.path("incomeCode").intValue(), row -> row.path("amountApplicant").doubleValue())
			.containsExactly(tuple(1, 5000.0));
	}

	@Test
	void keepsLifecaresNormWhenTheRequestNamesNone() {
		assertThat(fill(request().withNormName(null), APPLICANT_NUMBER, CHILD_NUMBER).path("normId").intValue()).isEqualTo(1);
		assertThat(fill(request().withNormName(" "), APPLICANT_NUMBER, CHILD_NUMBER).path("normId").intValue()).isEqualTo(1);
	}

	@Test
	void carriesNotesAndDatesOntoLifecaresIncomeRows() {
		final var request = request().withIncomes(List.of(
			NormCalculationIncomeRequest.create().withTypeName("Lön efter skatt").withAmountApplicant(BigDecimal.valueOf(5000))
				.withApplicantDate(LocalDate.of(2026, 8, 25)).withNote("SSBTEK: Lön"),
			NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withAmountApplicant(BigDecimal.valueOf(599))
				.withApplicantDate(LocalDate.of(2026, 9, 24)).withNote("Ansökan: Swish"),
			NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withAmountApplicant(BigDecimal.valueOf(100))
				.withApplicantDate(LocalDate.of(2026, 9, 2)).withNote("Ansökan: Swish")
				.withAmountCoApplicant(BigDecimal.valueOf(40)).withCoApplicantDate(LocalDate.of(2026, 9, 10)),
			NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withAmountApplicant(BigDecimal.TEN).withNote("Tillägg"),
			NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withApplicantDate(LocalDate.of(2026, 12, 24))));

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(objects(calculation, "calculationIncomes"))
			.extracting(row -> row.path("incomeCode").intValue(), row -> row.path("amountApplicant").doubleValue(), row -> row.path("amountCoApplicant").doubleValue(),
				row -> row.path("applicantNote").stringValue(null), row -> row.path("applicantSearchDate").stringValue(), row -> row.path("coApplicantSearchDate").stringValue())
			.containsExactly(
				tuple(1, 5000.0, 0.0, "SSBTEK: Lön", "2026-08-25", ""),
				tuple(27, 709.0, 40.0, "Ansökan: Swish; Tillägg", "2026-09-24", "2026-09-10"));
	}

	@Test
	void anIncomeWithoutNoteOrDateLeavesThemEmpty() {
		final var request = request().withIncomes(List.of(NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withAmountApplicant(BigDecimal.ONE).withNote(" ")));

		final var row = objects(fill(request, APPLICANT_NUMBER, CHILD_NUMBER), "calculationIncomes").get(1);

		assertThat(row.path("applicantNote").isNull()).isTrue();
		assertThat(row.path("applicantSearchDate").stringValue()).isEmpty();
	}

	@Test
	void cutsExpenseNotesToWhatLifecareAccepts() {
		final var request = request().withSpecialExpenses(List.of()).withExpenses(List.of(
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(100)).withNote("a".repeat(50)),
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(10)).withNote("b".repeat(50)),
			NormCalculationExpenseRequest.create().withTypeName("A-kasseavgift").withApprovedAmount(BigDecimal.ONE).withNote("c".repeat(90))));

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(objects(calculation, "calculationExpenses")).extracting(row -> row.path("note").stringValue(null))
			.contains(("a".repeat(50) + "; " + "b".repeat(50)).substring(0, 80), "c".repeat(80));
	}

	@Test
	void keepsAnExpenseAppliedForAndRefused() {
		final var request = request().withSpecialExpenses(List.of()).withExpenses(List.of(
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withAppliedAmount(BigDecimal.valueOf(6500)).withApprovedAmount(BigDecimal.ZERO),
			NormCalculationExpenseRequest.create().withTypeName("A-kasseavgift")));

		final var expenses = objects(fill(request, APPLICANT_NUMBER, CHILD_NUMBER), "calculationExpenses");

		assertThat(expenses).extracting(row -> row.path("expenseCode").intValue(), row -> row.path("appliedAmount").intValue(), row -> row.path("approvedAmount").intValue())
			.containsExactly(tuple(8, 0, 0), tuple(3, 6500, 0));
	}

	@Test
	void addsUpExpensesOfTheSameTypeJoiningTheirNotes() {
		final var request = request().withSpecialExpenses(List.of()).withExpenses(List.of(
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(100)).withNote("hyra"),
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(50)).withAppliedAmount(BigDecimal.valueOf(60)),
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(10)).withNote("el"),
			NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(new BigDecimal("0.1")).withNote("hyra"),
			NormCalculationExpenseRequest.create().withTypeName("A-kasseavgift").withApprovedAmount(BigDecimal.ZERO)));

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		final var housing = objects(calculation, "calculationExpenses").get(1);
		// Added up exactly: 160 + 0.1 is not 160.10000000000002.
		assertThat(housing.path("appliedAmount").decimalValue()).isEqualByComparingTo("170.1");
		assertThat(housing.path("approvedAmount").decimalValue()).isEqualByComparingTo("160.1");
		assertThat(housing.path("note").stringValue()).isEqualTo("hyra; el");
		assertThat(objects(calculation, "calculationExpenses").getFirst().path("approvedAmount").doubleValue()).isZero();
	}

	@Test
	void takesTheApplicantAsLifecaresFirstMemberWhenNoPersonnummerMatches() {
		final var request = request();
		request.getMembers().remove(1);

		final var calculation = fill(request, "19790101-T999");

		assertThat(objects(calculation, "calculationPersons")).extracting(member -> member.path("included").booleanValue()).containsExactly(true, false);
	}

	@Test
	void takesTheApplicantOnlyForTheMemberWithTheApplicantsPersonnummer() {
		final var request = request();
		request.getMembers().remove(1);

		final var calculation = fill(request, CHILD_NUMBER);

		assertThat(objects(calculation, "calculationPersons")).extracting(member -> member.path("included").booleanValue()).containsExactly(false, true);
	}

	@Test
	void refusesAMemberLifecaresHouseholdLacks() {
		final var request = request();

		assertThatThrownBy(() -> fill(request, APPLICANT_NUMBER, "19990101-T999"))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining(NOT_IN_HOUSEHOLD.formatted(CHILD_PARTY_ID));
	}

	@Test
	void includesAMemberTheRequestDoesNotSayIsLeftOut() {
		final var request = request();
		request.getMembers().get(1).setIncluded(null);

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(objects(calculation, "calculationPersons")).extracting(member -> member.path("included").booleanValue()).containsExactly(true, true);
	}

	@Test
	void refusesNamesLifecareDoesNotKnowOrNoLongerOffers() {
		final var request = request().withNormName("Påhittad norm")
			.withExpenses(List.of(
				NormCalculationExpenseRequest.create().withTypeName("Påhittad kostnad").withApprovedAmount(BigDecimal.TEN),
				NormCalculationExpenseRequest.create().withTypeName("Fackavgift").withApprovedAmount(BigDecimal.TEN)))
			.withIncomes(List.of(
				NormCalculationIncomeRequest.create().withTypeName("Påhittad inkomst").withAmountApplicant(BigDecimal.ONE),
				NormCalculationIncomeRequest.create().withTypeName("Bostadsbidrag").withAmountApplicant(BigDecimal.ONE),
				NormCalculationIncomeRequest.create().withTypeName("Påhittad inkomst").withAmountApplicant(BigDecimal.ONE)));

		assertThatThrownBy(() -> fill(request, APPLICANT_NUMBER, CHILD_NUMBER))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(UNPROCESSABLE_CONTENT);
				assertThat(problem.getDetail()).isEqualTo("Lifecare offers no norm, income or expense type named: Påhittad norm, Påhittad inkomst, Bostadsbidrag, Påhittad kostnad, Fackavgift");
			});
	}

	@Test
	void refusesWhenNoOneIsIncluded() {
		final var request = request();
		request.getMembers().getFirst().setIncluded(false);

		assertThatThrownBy(() -> fill(request, APPLICANT_NUMBER, CHILD_NUMBER))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(UNPROCESSABLE_CONTENT);
				assertThat(problem.getDetail()).isEqualTo(CalculationDraftFill.NO_ONE_INCLUDED);
			});
	}

	@Test
	void toleratesARequestWithoutRows() {
		final var request = request().withIncomes(null).withExpenses(null).withSpecialExpenses(null).withCustomHouseholdSize(null);

		final var calculation = fill(request, APPLICANT_NUMBER, CHILD_NUMBER);

		assertThat(objects(calculation, "calculationIncomes")).extracting(row -> row.path("amountApplicant").doubleValue()).containsExactly(0.0);
		assertThat(calculation.path("hasCustomHouseholdSize").booleanValue()).isFalse();
	}

	@Test
	void reducesIdentitiesToWhatTwoSpellingsShare() {
		assertThat(identityKey("19880209T050")).isEqualTo(identityKey("880209-T050")).isEqualTo("880209T050");
		assertThat(identityKey(null)).isEmpty();
	}

	private static final String PREVIOUS = """
		{"calculationId":26,"calculationPersons":[
		  {"personId":"19880209T050","included":true,"deviationDays":null},
		  {"personId":"20141201T010","included":true,"deviationDays":15}]}""";

	private static CreateNormCalculationRequest requestWithChild(final Integer applicantDays) {
		final var request = request();
		request.getMembers().forEach(member -> member.setIncluded(true));
		request.getMembers().getFirst().setDays(applicantDays);
		return request;
	}

	private static ObjectNode filledWithChild() {
		return fill(requestWithChild(null), APPLICANT_NUMBER, CHILD_NUMBER);
	}

	private static List<DraftPerson> personsWithChild(final Integer applicantDays) {
		return personsOf(requestWithChild(applicantDays), APPLICANT_NUMBER, CHILD_NUMBER);
	}

	private static List<JsonNode> days(final ObjectNode calculation) {
		return objects(calculation, "calculationPersons").stream().map(member -> member.path("deviationDays")).toList();
	}

	@Test
	void carriesTheDaysAMemberHadInThePreviousCalculationOver() {
		final var calculation = withDaysOf(filledWithChild(), personsWithChild(null), json(PREVIOUS));

		assertThat(days(calculation).getFirst().isNull()).isTrue();
		assertThat(days(calculation).get(1).intValue()).isEqualTo(15);
	}

	@Test
	void letsTheRequestsDaysWin() {
		final var calculation = withDaysOf(filledWithChild(), personsWithChild(12), json(PREVIOUS));

		assertThat(days(calculation)).extracting(JsonNode::intValue).containsExactly(12, 15);
	}

	@Test
	void leavesOutDaysThatDoNotFitTheNewPeriod() {
		final var tooMany = json(PREVIOUS.replace("\"deviationDays\":15", "\"deviationDays\":31"));
		final var none = json(PREVIOUS.replace("\"deviationDays\":15", "\"deviationDays\":0"));

		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), tooMany)).get(1).isNull()).isTrue();
		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), none)).get(1).isNull()).isTrue();
	}

	@Test
	void takesNoDaysFromAMemberWhoWasNotInThePreviousCalculation() {
		final var excluded = json(PREVIOUS.replace("\"included\":true,\"deviationDays\":15", "\"included\":false,\"deviationDays\":15"));
		final var elsewhere = json(PREVIOUS.replace("20141201T010", "20100101T999"));
		final var withoutPerson = json(PREVIOUS.replace("\"personId\":\"20141201T010\",", ""));

		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), excluded)).get(1).isNull()).isTrue();
		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), elsewhere)).get(1).isNull()).isTrue();
		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), withoutPerson)).get(1).isNull()).isTrue();
		assertThat(days(withDaysOf(filledWithChild(), personsWithChild(null), MissingNode.getInstance())).get(1).isNull()).isTrue();
	}

	@Test
	void givesNoDaysToAMemberWhoIsNotIncluded() {
		final var calculation = withDaysOf(fill(request(), APPLICANT_NUMBER, CHILD_NUMBER), personsOf(request(), APPLICANT_NUMBER, CHILD_NUMBER), json(PREVIOUS));

		assertThat(objects(calculation, "calculationPersons").get(1).path("included").booleanValue()).isFalse();
		assertThat(days(calculation).get(1).isNull()).isTrue();
	}
}
