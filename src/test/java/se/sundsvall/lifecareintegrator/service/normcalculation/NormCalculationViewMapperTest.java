package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpense;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncome;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;
import tools.jackson.databind.node.MissingNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.APPLICANT_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.json;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toNormCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toPersonNumbers;

class NormCalculationViewMapperTest {

	private static final String CALCULATION = """
		{"calculationId":30,"serviceId":1,"normText":"Riksnorm 2026","date":"2026-09-24T10:12:00","startDate":"2026-09-01","endDate":"",
		 "isFinalized":true,"updateTimestamp":"2026-09-24 10:12","hasCustomHouseholdSize":true,"householdSize":4,
		 "norm":{"rows":[{"rowId":2,"name":"Ensamstående 3940.00"},{"rowId":12}]},
		 "calculationSummary":{"income":5000,"jobStimulus":1250,"jobStimulusDeduction":-1250,"norm":-3940,"familyCost":3940,"commonHouseholdCost":508,
		   "expences":-5000,"sum":-552,"specialPurpose":300,"balance":-252},
		 "calculationPersons":[
		   {"personId":"19880209T050","included":true,"deviationDays":10,"normRow":"Ensamstående","amount":1300},
		   {"personId":"20141201T010","included":false,"deviationDays":null,"normRow":null,"amount":0},
		   {"name":"Utan personnummer"}],
		 "calculationIncomes":[
		   {"incomeCode":1,"incomeType":"Lön efter skatt","amountApplicant":3750,"grossAmountApplicant":5000,"amountCoApplicant":200,"grossAmountCoApplicant":0,
		    "applicantSearchDate":"2026-09-02","coApplicantSearchDate":"","applicantNote":"SSBTEK"},
		   {"incomeCode":27,"incomeType":"Efterlevandestöd","amountApplicant":0,"amountCoApplicant":0}],
		 "calculationExpenses":[
		   {"expenseCode":3,"expenseType":"Boendekostnad","appliedAmount":0,"approvedAmount":0,"note":null},
		   {"expenseCode":3,"expenseType":"Boendekostnad","appliedAmount":6000,"approvedAmount":5500,"note":"hyra"}],
		 "calculationSpecialExpenses":[{"expenseCode":7,"expenseType":"Tandvård","appliedAmount":300,"approvedAmount":300,"note":""}]}""";

	@Test
	void showsTheCalculation() {
		final var view = toNormCalculation(json(CALCULATION), Map.of("19880209T050", APPLICANT_PARTY_ID));

		assertThat(view.getCalculationId()).isEqualTo(30);
		assertThat(view.getServiceId()).isEqualTo(1);
		assertThat(view.getNormName()).isEqualTo("Riksnorm 2026");
		assertThat(view.getDate()).isEqualTo(LocalDate.of(2026, 9, 24));
		assertThat(view.getStartDate()).isEqualTo(LocalDate.of(2026, 9, 1));
		assertThat(view.getEndDate()).isNull();
		assertThat(view.getFinalized()).isTrue();
		assertThat(view.getUpdated()).isEqualTo("2026-09-24 10:12");
		assertThat(view.getCustomHouseholdSize()).isTrue();
		assertThat(view.getHouseholdSize()).isEqualTo(4);
		assertThat(view.getMembers())
			.extracting(NormCalculationMember::getPartyId, NormCalculationMember::getIncluded, NormCalculationMember::getDays, NormCalculationMember::getNormRowName)
			.containsExactly(tuple(APPLICANT_PARTY_ID, true, 10, "Ensamstående"), tuple(null, false, null, null), tuple(null, false, null, null));
		assertThat(view.getIncomes())
			.extracting(income -> income.getAmountApplicant().intValue(), income -> income.getCountedApplicant().intValue(),
				income -> income.getAmountCoApplicant().intValue(), NormCalculationIncome::getApplicantDate, NormCalculationIncome::getCoApplicantDate, NormCalculationIncome::getNote)
			.containsExactly(tuple(5000, 3750, 200, LocalDate.of(2026, 9, 2), null, "SSBTEK"));
		// The zeroed row is left out.
		assertThat(view.getExpenses())
			.extracting(NormCalculationExpense::getTypeName, expense -> expense.getApprovedAmount().intValue(), NormCalculationExpense::getNote)
			.containsExactly(tuple("Boendekostnad", 5500, "hyra"));
		assertThat(view.getSpecialExpenses()).extracting(NormCalculationExpense::getTypeName).containsExactly("Tandvård");
	}

	@Test
	void showsWhatReducesTheResultAsAmounts() {
		final var summary = toNormCalculation(json(CALCULATION), Map.of()).getSummary();

		assertThat(summary.getIncome()).isEqualByComparingTo("5000");
		assertThat(summary.getJobStimulus()).isEqualByComparingTo("1250");
		assertThat(summary.getJobStimulusDeduction()).isEqualByComparingTo("-1250");
		assertThat(summary.getNorm()).isEqualByComparingTo("3940");
		assertThat(summary.getFamilyCost()).isEqualByComparingTo("3940");
		assertThat(summary.getCommonHouseholdCost()).isEqualByComparingTo("508");
		assertThat(summary.getExpenses()).isEqualByComparingTo("5000");
		assertThat(summary.getSum()).isEqualByComparingTo("-552");
		assertThat(summary.getSpecialExpenses()).isEqualByComparingTo("300");
		assertThat(summary.getResult()).isEqualByComparingTo("-252");
	}

	@Test
	void showsNothingLifecareLeftOut() {
		final var view = toNormCalculation(json("{\"calculationSummary\":null}"), Map.of());

		assertThat(view.getSummary()).isNull();
		assertThat(view.getCalculationId()).isNull();
		assertThat(view.getDate()).isNull();
		assertThat(view.getMembers()).isEmpty();
		assertThat(view.getFinalized()).isFalse();
		assertThat(toNormCalculation(MissingNode.getInstance(), Map.of()).getIncomes()).isEmpty();
	}

	@Test
	void collectsTheMembersPersonnummer() {
		assertThat(toPersonNumbers(json(CALCULATION))).containsExactly("19880209T050", "20141201T010");
	}
}
