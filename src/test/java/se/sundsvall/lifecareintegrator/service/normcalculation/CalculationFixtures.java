package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.configuration.ProfessionalWebApi2Configuration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationForEdit;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculationType;
import se.sundsvall.lifecareintegrator.service.normcalculation.CalculationDraftFill.DraftPerson;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lifecare trees and requests the tests share, modelled on the captures (2026-09-24). No real personal data: the
 * personnummer are Skatteverket-style test numbers with T.
 */
final class CalculationFixtures {

	static final JsonMapper JSON = JsonMapper.builder().build();

	/** The JSON the ProfessionalWeb client reads and writes the typed Lifecare models with. */
	static final JsonMapper LIFECARE = ProfessionalWebApi2Configuration.createJsonMapper();

	private CalculationFixtures() {}

	static ObjectNode json(final String text) {
		return (ObjectNode) JSON.readTree(text);
	}

	static JsonNode tree(final String text) {
		return JSON.readTree(text);
	}

	/** A typed Lifecare model as the JSON the client sends. */
	static ObjectNode tree(final Object model) {
		return (ObjectNode) JSON.readTree(LIFECARE.writeValueAsBytes(model));
	}

	static <T> T read(final JsonNode json, final Class<T> type) {
		return LIFECARE.readValue(json.toString(), type);
	}

	static <T> T read(final String json, final Class<T> type) {
		return LIFECARE.readValue(json, type);
	}

	static LifecareCalculation calculation(final JsonNode json) {
		return read(json, LifecareCalculation.class);
	}

	static LifecareCalculation calculation(final String json) {
		return read(json, LifecareCalculation.class);
	}

	static LifecareCalculationPerson person(final JsonNode json) {
		return read(json, LifecareCalculationPerson.class);
	}

	static LifecareCalculationForEdit catalogue(final JsonNode json) {
		return read(json, LifecareCalculationForEdit.class);
	}

	static List<ObjectNode> objects(final LifecareCalculation calculation, final String field) {
		return objects(tree(calculation), field);
	}

	static List<LifecareCalculationType> types(final String json) {
		return Arrays.asList(read(json, LifecareCalculationType[].class));
	}

	/** The objects of the array in the field, empty when there is none. */
	static List<ObjectNode> objects(final JsonNode node, final String field) {
		final var result = new ArrayList<ObjectNode>();
		if (node.path(field) instanceof final ArrayNode array) {
			array.values().forEach(element -> result.add((ObjectNode) element));
		}
		return result;
	}

	static String applicantPerson(final boolean included, final int normRowId, final int amount) {
		return """
			{"calculationId":0,"personId":"19880209T050","personKey":0,"name":"Testsson, Test","normRowId":%d,"normRow":null,"amount":%d,
			 "deviationFromDate":"","deviationToDate":"","deviationDays":null,"lunchDeduction":0,"included":%s,"birthDate":"","relationType":0,
			 "isBonusChild":"","personIdFormatted":"880209-T050"}""".formatted(normRowId, amount, included);
	}

	static String childPerson(final boolean included) {
		return """
			{"calculationId":0,"personId":"20141201T010","personKey":0,"name":"Testbarn Test, Testar","normRowId":0,"normRow":null,"amount":0,
			 "deviationFromDate":"","deviationToDate":"","deviationDays":null,"lunchDeduction":0,"included":%s,"birthDate":"","relationType":0,
			 "isBonusChild":"","personIdFormatted":"141201-T010"}""".formatted(included);
	}

	/** Calculation/GetProposalService?businessType=8&businessId=1, trimmed to what matters. */
	static ObjectNode blank() {
		return json("""
			{"calculationId":0,"serviceId":1,"investigationId":0,"aktualiseringId":0,"normId":1,"normText":null,"date":"2026-09-24",
			 "startDate":"","endDate":"","calculationSummary":null,
			 "calculationPersons":[%s,%s],
			 "calculationIncomes":[{"calculationId":0,"serialNumber":0,"incomeType":"Lön efter skatt","amountApplicant":0,"amountCoApplicant":0,"incomeCode":1,"changeable":false}],
			 "calculationExpenses":[{"calculationId":0,"serialNumber":0,"expenseCode":8,"expenseType":"A-kasseavgift","appliedAmount":0,"approvedAmount":0,"note":null,
			   "changeable":false,"markForCopy":false,"showMarkForCopy":false}],
			 "calculationSpecialExpenses":[],"householdSize":0,"hasCustomHouseholdSize":false,"isFinalized":false,"numberOfFamilyMembers":0,"updateTimestamp":""}"""
			.formatted(applicantPerson(false, 0, 0), childPerson(false)));
	}

	static ObjectNode catalogues() {
		return json("""
			{"norms":[{"normId":1,"name":"Riksnorm 2026"},{"normId":3,"name":"Nettonorm 2026"}],
			 "incomeTypes":[{"id":5,"text":"Bostadsbidrag","isActive":false},{"id":1,"text":"Lön efter skatt","isActive":true},{"id":27,"text":"Efterlevandestöd","isActive":true}],
			 "expenseTypes":[{"id":8,"text":"A-kasseavgift","isActive":true},{"id":3,"text":"Boendekostnad","isActive":true},{"id":9,"text":"Fackavgift","isActive":false}],
			 "specialExpenseTypes":[{"id":7,"text":"Tandvård","isActive":true}]}""");
	}

	static final String APPLICANT_PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	static final String CHILD_PARTY_ID = "a1b2c3d4-5798-11e9-ae24-57fa13b361e1";

	static CreateNormCalculationRequest request() {
		return CreateNormCalculationRequest.create()
			.withNormName("Riksnorm 2026")
			.withFromDate(LocalDate.of(2026, Month.SEPTEMBER, 1))
			.withToDate(LocalDate.of(2026, Month.SEPTEMBER, 30))
			.withCustomHouseholdSize(false)
			.withMembers(new ArrayList<>(List.of(
				NormCalculationMemberRequest.create().withPartyId(APPLICANT_PARTY_ID).withApplicant(true).withIncluded(true),
				NormCalculationMemberRequest.create().withPartyId(CHILD_PARTY_ID).withIncluded(false))))
			.withIncomes(new ArrayList<>(List.of(NormCalculationIncomeRequest.create().withTypeName("Efterlevandestöd").withAmountApplicant(BigDecimal.valueOf(1500)))))
			.withExpenses(new ArrayList<>(List.of(
				NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withAppliedAmount(BigDecimal.valueOf(6000)).withApprovedAmount(BigDecimal.valueOf(5500)),
				NormCalculationExpenseRequest.create().withTypeName("A-kasseavgift").withApprovedAmount(BigDecimal.valueOf(454)).withNote("jkljkl"))))
			.withSpecialExpenses(new ArrayList<>(List.of(
				NormCalculationExpenseRequest.create().withTypeName("Tandvård").withApprovedAmount(BigDecimal.valueOf(300)))));
	}

	static List<DraftPerson> personsOf(final CreateNormCalculationRequest request, final String... personalNumbers) {
		final var persons = new ArrayList<DraftPerson>();
		for (var index = 0; index < request.getMembers().size(); index++) {
			String number = null;
			if (index < personalNumbers.length) {
				number = personalNumbers[index];
			}
			persons.add(new DraftPerson(request.getMembers().get(index), number));
		}
		return persons;
	}

	/** Calculation 30 as read for edit: Lön efter skatt 5 000 gross, counted 3 750 with 25 % jobbstimulans. */
	static ObjectNode savedCalculation() {
		return json("""
			{"calculationId":30,"serviceId":1,"normId":1,"normText":"Riksnorm 2026","date":"2026-09-24","startDate":"2026-09-01","endDate":"2026-09-30",
			 "calculationSummary":null,
			 "calculationPersons":[{"personId":"19880209T050","personKey":1,"name":"Testsson, Test","normRowId":2,"normRow":"Ensamstående","amount":3940,
			   "included":true,"deviationFromDate":"","deviationToDate":"","personIdFormatted":"880209-T050"}],
			 "calculationIncomes":[{"incomeCode":1,"incomeType":"Lön efter skatt","amountApplicant":3750,"grossAmountApplicant":5000,"amountCoApplicant":0}],
			 "calculationExpenses":[{"expenseCode":3,"expenseType":"Boendekostnad","appliedAmount":5000,"approvedAmount":5000,"note":""}],
			 "calculationSpecialExpenses":[],"hasCustomHouseholdSize":false,"isFinalized":false,"updateTimestamp":"2026-09-24","hasApplicantJobStimuli":true}""");
	}

	static ObjectNode forEdit(final ObjectNode calculation) {
		final var forEdit = json("""
			{"norms":[{"normId":1,"name":"Riksnorm 2026"}],
			 "incomeTypes":[{"id":1,"text":"Lön efter skatt","isActive":true,"isJobStimulus":true,"jobStimulusPercent":25}],
			 "expenseTypes":[{"id":3,"text":"Boendekostnad","isActive":true}],
			 "specialExpenseTypes":[]}""");
		forEdit.set("calculation", calculation);
		return forEdit;
	}
}
