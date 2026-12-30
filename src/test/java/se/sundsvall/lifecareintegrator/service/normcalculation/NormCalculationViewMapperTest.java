package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogueEntry;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpense;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncome;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.APPLICANT_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.calculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.json;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.types;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toCatalogue;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toNormCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationViewMapper.toPersonNumbers;

class NormCalculationViewMapperTest {

	private static final String INCOME_TYPES = """
		[{"id":1,"text":"Lön efter skatt","isJobStimulus":true},{"id":27,"text":"Efterlevandestöd"}]""";

	private static final String CALCULATION = """
		{"calculationId":30,"serviceId":1,"normId":6,"normText":"Riksnorm 2026","date":"2026-09-24T10:12:00","startDate":"2026-09-01","endDate":"",
		 "isFinalized":true,"updateTimestamp":"2026-09-24 10:12","hasCustomHouseholdSize":true,"householdSize":4,
		 "hasApplicantJobStimuli":true,"hasCoApplicantJobStimuli":false,"amountForHouseholdSize":2030,"commonHouseholdCost":1015,"sumInk":5600,"sumUtg":5000,"sumSpec":300,
		 "norm":{"rows":[{"rowId":2,"name":"Ensamstående 3940.00"},{"rowId":12}]},
		 "calculationSummary":{"income":5000,"jobStimulus":1250,"jobStimulusDeduction":-1250,"norm":-3940,"familyCost":3940,"commonHouseholdCost":508,
		   "expences":-5000,"sum":-552,"specialPurpose":300,"balance":-252},
		 "calculationPersons":[
		   {"personKey":1201,"personId":"19880209T050","name":"Anna Andersson","included":true,"deviationDays":10,"normRowId":2,"normRow":"Ensamstående","amount":1300,
		    "deviationFromDate":"2026-09-10T00:00:00","deviationToDate":"2026-09-19"},
		   {"personKey":1202,"personId":"20141201T010","birthDate":"2014-12-01","included":false,"deviationDays":null,"normRowId":0,"normRow":null,"amount":0},
		   {"name":"Utan personnummer","relationType":1},
		   {"personKey":1204,"isBonusChild":true},
		   {"personKey":1205,"birthDate":"2008-09-01"},
		   {"personKey":1206,"birthDate":"2008-09-02"}],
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
		final var view = toNormCalculation(calculation(CALCULATION), types(INCOME_TYPES), Map.of("19880209T050", APPLICANT_PARTY_ID));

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
		assertThat(view.getNormId()).isEqualTo(6);
		assertThat(view.getApplicantJobStimulus()).isTrue();
		assertThat(view.getCoApplicantJobStimulus()).isFalse();
		assertThat(view.getAmountForHouseholdSize()).isEqualByComparingTo("2030");
		assertThat(view.getCommonHouseholdCost()).isEqualByComparingTo("1015");
		assertThat(view.getIncomeSum()).isEqualByComparingTo("5600");
		assertThat(view.getExpenseSum()).isEqualByComparingTo("5000");
		assertThat(view.getSpecialExpenseSum()).isEqualByComparingTo("300");
		assertThat(view.getCatalogue()).isNull();
		assertThat(view.getMembers())
			.extracting(NormCalculationMember::getRowId, NormCalculationMember::getPartyId, NormCalculationMember::getName, NormCalculationMember::getRole,
				NormCalculationMember::getIncluded, NormCalculationMember::getDays, NormCalculationMember::getNormRowId, NormCalculationMember::getNormRowName)
			.containsExactly(
				tuple("1201", APPLICANT_PARTY_ID, "Anna Andersson", "applicant", true, 10, 2, "Ensamstående"),
				tuple("1202", null, null, "child", false, null, null, null),
				tuple("new-3", null, "Utan personnummer", "coApplicant", false, null, null, null),
				tuple("1204", null, null, "visitationChild", false, null, null, null),
				tuple("1205", null, null, null, false, null, null, null),
				tuple("1206", null, null, "child", false, null, null, null));
		assertThat(view.getMembers().getFirst().getDeviationFromDate()).isEqualTo(LocalDate.of(2026, 9, 10));
		assertThat(view.getMembers().getFirst().getDeviationToDate()).isEqualTo(LocalDate.of(2026, 9, 19));
		assertThat(view.getIncomes())
			.extracting(NormCalculationIncome::getRowId, NormCalculationIncome::getTypeId, income -> income.getAmountApplicant().intValue(), income -> income.getCountedApplicant().intValue(),
				income -> income.getAmountCoApplicant().intValue(), NormCalculationIncome::getApplicantJobStimulus, NormCalculationIncome::getCoApplicantJobStimulus,
				NormCalculationIncome::getApplicantDate, NormCalculationIncome::getCoApplicantDate, NormCalculationIncome::getNote)
			.containsExactly(tuple("1", 1, 5000, 3750, 200, true, false, LocalDate.of(2026, 9, 2), null, "SSBTEK"));
		// The zeroed row is left out, and the kept one keeps the id counted over the whole list.
		assertThat(view.getExpenses())
			.extracting(NormCalculationExpense::getRowId, NormCalculationExpense::getTypeId, NormCalculationExpense::getTypeName, expense -> expense.getApprovedAmount().intValue(), NormCalculationExpense::getNote)
			.containsExactly(tuple("E-3-2", 3, "Boendekostnad", 5500, "hyra"));
		assertThat(view.getSpecialExpenses()).extracting(NormCalculationExpense::getRowId, NormCalculationExpense::getTypeName).containsExactly(tuple("S-7", "Tandvård"));
	}

	@Test
	void showsWhatReducesTheResultAsAmounts() {
		final var summary = toNormCalculation(calculation(CALCULATION), types(INCOME_TYPES), Map.of()).getSummary();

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
		final var view = toNormCalculation(calculation("{\"calculationSummary\":null}"), List.of(), Map.of());

		assertThat(view.getSummary()).isNull();
		assertThat(view.getCalculationId()).isNull();
		assertThat(view.getDate()).isNull();
		assertThat(view.getMembers()).isEmpty();
		assertThat(view.getFinalized()).isFalse();
		assertThat(toNormCalculation(calculation("{}"), List.of(), Map.of()).getIncomes()).isEmpty();
	}

	@Test
	void showsTheAmountAsCountedOnAnIncomeWithoutJobbstimulans() {
		final var income = toNormCalculation(calculation(CALCULATION), List.of(), Map.of()).getIncomes().getFirst();

		assertThat(income.getAmountApplicant()).isEqualByComparingTo("3750");
		assertThat(income.getApplicantJobStimulus()).isFalse();
	}

	@Test
	void collectsTheMembersPersonnummer() {
		assertThat(toPersonNumbers(calculation(CALCULATION))).containsExactly("19880209T050", "20141201T010");
	}

	@Test
	void listsWhatAChangeMayNameLeavingOutInactiveTypes() {
		final var catalogue = toCatalogue(catalogue(json("""
			{"norms":[{"normId":6,"name":"Riksnorm 2026"}],
			 "calculation":{"norm":{"rows":[{"rowId":1,"name":"Make/maka/sambo","monthlyAmount":3550},{"rowId":2,"name":"Ensamstående 3940.00","monthlyAmount":3940},{"rowId":3,"name":"Barn"}]}},
			 "incomeTypes":[{"id":1,"text":"Lön efter skatt","isActive":true},{"id":5,"text":"Bostadsbidrag","isActive":false}],
			 "expenseTypes":[{"id":3,"text":"Boendekostnad","isActive":true},{"id":9,"text":"Fackavgift"}],
			 "specialExpenseTypes":[{"id":7,"text":"Tandvård","isActive":true}]}""")));

		assertThat(catalogue.getNorms()).extracting(NormCalculationCatalogueEntry::getId, NormCalculationCatalogueEntry::getName).containsExactly(tuple(6, "Riksnorm 2026"));
		assertThat(catalogue.getNormRows()).extracting(NormCalculationCatalogueEntry::getId, NormCalculationCatalogueEntry::getName)
			.containsExactly(tuple(1, "Make/maka/sambo 3550.00"), tuple(2, "Ensamstående 3940.00"), tuple(3, "Barn"));
		assertThat(catalogue.getIncomeTypes()).extracting(NormCalculationCatalogueEntry::getName).containsExactly("Lön efter skatt");
		assertThat(catalogue.getExpenseTypes()).extracting(NormCalculationCatalogueEntry::getId).containsExactly(3);
		assertThat(catalogue.getSpecialExpenseTypes()).extracting(NormCalculationCatalogueEntry::getId).containsExactly(7);
	}

	@Test
	void listsNothingLifecareLeftOut() {
		final var catalogue = toCatalogue(catalogue(json("{}")));

		assertThat(catalogue.getNorms()).isEmpty();
		assertThat(catalogue.getNormRows()).isEmpty();
	}
}
