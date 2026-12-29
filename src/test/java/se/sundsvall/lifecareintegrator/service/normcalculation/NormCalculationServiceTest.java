package se.sundsvall.lifecareintegrator.service.normcalculation;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogueEntry;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpense;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationHeaderChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberChange;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedCalculation;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import tools.jackson.databind.node.ObjectNode;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toPersonObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.APPLICANT_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.CHILD_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.blank;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogues;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.forEdit;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.request;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.savedCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.LifecareJson.objects;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NormCalculationServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 1;
	private static final long CALCULATION_ID = 30;
	private static final AccessedObject CALCULATION_OBJECT = toFamilyCareObject(CALCULATION, 30, APPLICANT_PARTY_ID, 1);
	private static final AccessedObject APPLICANT_OBJECT = toPersonObject(APPLICANT_PARTY_ID, APPLICANT_PARTY_ID, null);
	private static final String PREVIOUS = """
		{"calculationId":26,"calculationPersons":[
		  {"personId":"19880209T050","included":true,"deviationDays":null},
		  {"personId":"20141201T010","included":true,"deviationDays":15}]}""";

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<byte[]> bodyCaptor;

	private NormCalculationService service;

	@BeforeEach
	void setUp() {
		service = new NormCalculationService(integrationMock, new CalculationCounting(integrationMock), partyIntegrationMock, accessLogServiceMock);

		final var proposal = catalogues();
		proposal.set("calculation", blank());
		when(partyIntegrationMock.getPersonNumbers(MUNICIPALITY_ID, List.of(APPLICANT_PARTY_ID, CHILD_PARTY_ID)))
			.thenReturn(Map.of(APPLICANT_PARTY_ID, "19880209T050", CHILD_PARTY_ID, "20141201T010"));
		when(partyIntegrationMock.getPartyIds(eq(MUNICIPALITY_ID), any())).thenReturn(Map.of("19880209T050", APPLICANT_PARTY_ID));
		when(integrationMock.getCalculationProposal(SERVICE_ID)).thenReturn(bytes(proposal.toString()));
		when(integrationMock.getJobStimulus(SERVICE_ID)).thenReturn(bytes("{\"applicant\":null,\"coApplicant\":null,\"hasCoApplicant\":false}"));
		when(integrationMock.getLatestCalculation(SERVICE_ID)).thenReturn(bytes("[{\"calculationId\":26,\"startDate\":\"2026-08-01\",\"isFinalized\":true}]"));
		when(integrationMock.getCalculation(26)).thenReturn(bytes(PREVIOUS));
		when(integrationMock.placePersons(any())).thenReturn(bytes("""
			{"calculationPersons":[{"personId":"19880209T050","normRowId":2,"normRow":null,"amount":3940},{"personId":"20141201T010","normRowId":3,"normRow":null,"amount":1034}],
			 "norm":{"rows":[{"rowId":2,"name":"Ensamstående 3940.00"},{"rowId":3,"name":"Barn 0 år 1034.00"}]}}"""));
		// Lifecare finds jobbstimulans in the period.
		when(integrationMock.getCalculationJobStimuli(any())).thenReturn(bytes("{\"hasApplicantJobStimuli\":true}"));
		when(integrationMock.getCalculationAmount(any())).thenReturn(bytes("{\"amount\":512}"));
		when(integrationMock.createCalculation(eq(SERVICE_ID), any(byte[].class))).thenReturn(bytes(savedCalculation().toString()));
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes(forEdit(savedCalculation()).toString()));
		when(integrationMock.updateCalculation(eq(CALCULATION_ID), any(byte[].class))).thenReturn(bytes(savedCalculation().put("isFinalized", true).toString()));
	}

	private static byte[] bytes(final String json) {
		return json.getBytes(UTF_8);
	}

	private ObjectNode sentCreate() {
		verify(integrationMock).createCalculation(eq(SERVICE_ID), bodyCaptor.capture());
		return (ObjectNode) JSON.readTree(bodyCaptor.getValue());
	}

	private ObjectNode sentUpdate() {
		verify(integrationMock).updateCalculation(eq(CALCULATION_ID), bodyCaptor.capture());
		return (ObjectNode) JSON.readTree(bodyCaptor.getValue());
	}

	@Test
	void readsTheLatestCalculationsAndLogsEach() {
		when(integrationMock.getLatestCalculationList(SERVICE_ID)).thenReturn(List.of(new LifecareListedCalculation(26, "2026-08-01", true), new LifecareListedCalculation(30, "2026-09-01", null)));

		final var latest = service.getLatestCalculations(MUNICIPALITY_ID, SERVICE_ID);

		assertThat(latest.getCalculations()).containsExactly(
			LatestNormCalculation.create().withCalculationId(26).withFinalized(true),
			LatestNormCalculation.create().withCalculationId(30).withFinalized(false));
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			toFamilyCareObject(CALCULATION, 26, null, 1),
			toFamilyCareObject(CALCULATION, 30, null, 1)));
	}

	@Test
	void readsTheCatalogueFromLifecaresProposalAndLogsTheService() {
		final var catalogue = service.getCatalogue(MUNICIPALITY_ID, SERVICE_ID);

		assertThat(catalogue.getNorms()).extracting(NormCalculationCatalogueEntry::getName).containsExactly("Riksnorm 2026", "Nettonorm 2026");
		assertThat(catalogue.getNormRows()).isEmpty();
		assertThat(catalogue.getIncomeTypes()).extracting(NormCalculationCatalogueEntry::getId).containsExactly(1, 27);
		assertThat(catalogue.getExpenseTypes()).extracting(NormCalculationCatalogueEntry::getId).containsExactly(8, 3);
		assertThat(catalogue.getSpecialExpenseTypes()).extracting(NormCalculationCatalogueEntry::getName).containsExactly("Tandvård");
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(toServiceObject(SERVICE_ID, CALCULATION_PROPOSAL)));
	}

	@Test
	void createsTheCalculationCarryingTheDaysOverAndCountingThem() {
		final var request = request();
		request.getMembers().forEach(member -> member.setIncluded(true));

		final var created = service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request);

		final var body = sentCreate();
		final var members = objects(body, "calculationPersons");
		assertThat(members).extracting(member -> member.path("normRow").stringValue()).containsExactly("Ensamstående", "Barn 0 år");
		// The child had 15 days in the previous calculation; Lifecare counts its amount for them.
		assertThat(members.get(1).path("deviationDays").stringValue()).isEqualTo("15");
		assertThat(members).extracting(member -> member.path("amount").intValue()).containsExactly(3940, 512);
		assertThat(body.path("startDate").stringValue()).isEqualTo("2026-09-01");
		assertThat(created.getCalculationId()).isEqualTo(30);
		assertThat(created.getMembers()).singleElement().satisfies(member -> assertThat(member.getPartyId()).isEqualTo(APPLICANT_PARTY_ID));
		// The answer is read for edit, so its row ids are the ones a change looks up.
		verify(integrationMock).getCalculationForEdit(CALCULATION_ID);
		assertThat(created.getCatalogue()).isNull();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, toFamilyCareObject(CALCULATION, 30, APPLICANT_PARTY_ID, 1));
		verify(integrationMock, never()).updateCalculation(anyLong(), any(byte[].class));
	}

	@Test
	void sendsPlacePersonsOnlyTheIncludedMembers() {
		service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request());

		verify(integrationMock).placePersons(bodyCaptor.capture());
		final var placeBody = JSON.readTree(bodyCaptor.getValue());
		assertThat(placeBody.path("normId").intValue()).isEqualTo(1);
		assertThat(placeBody.path("calculationPersons")).singleElement()
			.satisfies(member -> assertThat(member.path("personId").stringValue()).isEqualTo("19880209T050"));
		final var members = objects(sentCreate(), "calculationPersons");
		assertThat(members.get(1).has("normRowId")).isFalse();
		assertThat(members.get(1).path("amount").intValue()).isZero();
	}

	@Test
	void createsWithoutAPreviousCalculation() {
		when(integrationMock.getLatestCalculation(SERVICE_ID)).thenReturn(bytes("[]"));

		service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request());

		verify(integrationMock, never()).getCalculation(anyLong());
		verify(integrationMock, never()).getCalculationAmount(any());
		assertThat(objects(sentCreate(), "calculationPersons").getFirst().path("deviationDays").isNull()).isTrue();
	}

	@Test
	void createsAsFinalBySavingTheNewCalculationAgainCountingJobbstimulansOnce() {
		readsForEditThenAsFinal();

		final var created = service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request().withFinalize(true));

		final var body = sentUpdate();
		assertThat(body.path("isFinalized").booleanValue()).isTrue();
		// The saved income stays 3 750 counted from 5 000 gross, not 25 % off 3 750 again.
		assertThat(objects(body, "calculationIncomes").getFirst().path("amountApplicant").intValue()).isEqualTo(3750);
		assertThat(objects(body, "calculationIncomes").getFirst().path("grossAmountApplicant").intValue()).isEqualTo(5000);
		assertThat(created.getFinalized()).isTrue();
		assertThat(created.getCatalogue()).isNull();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, toFamilyCareObject(CALCULATION, 30, APPLICANT_PARTY_ID, 1));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, CALCULATION_OBJECT);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(APPLICANT_OBJECT));
	}

	@Test
	void failsWhenLifecareReadsTheNewCalculationBackWithoutOne() {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes("{}"));
		final var request = request().withFinalize(true);

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasFieldOrPropertyWithValue("status", BAD_GATEWAY);
		verify(integrationMock, never()).updateCalculation(anyLong(), any(byte[].class));
	}

	@Test
	void passesOnARefusalOfTheCreate() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any(byte[].class))).thenThrow(Problem.valueOf(UNPROCESSABLE_CONTENT, "Lifecare's own text"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> assertThat(problem.getDetail()).isEqualTo("Lifecare's own text"));
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void placesEveryMemberAfreshWhenTheRequestNamesAnotherNorm() {
		final var proposal = catalogues();
		proposal.set("calculation", blank());
		((ObjectNode) proposal.path("calculation").path("calculationPersons").get(0)).put("normRowId", 7).put("amount", 100);
		when(integrationMock.getCalculationProposal(SERVICE_ID)).thenReturn(bytes(proposal.toString()));

		service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request().withNormName("Nettonorm 2026"));

		final var body = sentCreate();
		assertThat(body.path("normId").intValue()).isEqualTo(3);
		assertThat(objects(body, "calculationPersons").getFirst().path("normRowId").intValue()).isEqualTo(2);
		assertThat(objects(body, "calculationPersons").getFirst().path("amount").intValue()).isEqualTo(3940);
	}

	@Test
	void refusesAnOwnHouseholdSizeWithoutASize() {
		final var request = request().withCustomHouseholdSize(true);

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining(CalculationRowChanges.NO_HOUSEHOLD_SIZE);
		verifyNoInteractions(integrationMock);
	}

	@Test
	void passesAnOpenCircuitBreakerOnAsNothingWasSent() {
		final var open = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("professionalweb"));
		when(integrationMock.createCalculation(eq(SERVICE_ID), any(byte[].class))).thenThrow(open);
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request)).isSameAs(open);
	}

	@Test
	void givesTheIdOfACreatedCalculationWhenWhatFollowsFails() {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenThrow(Problem.valueOf(BAD_GATEWAY, "unreadable"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(BAD_GATEWAY);
				assertThat(problem.getDetail()).isEqualTo(NormCalculationService.SAVED_BUT_UNFINISHED.formatted(CALCULATION_ID));
			});
		verify(accessLogServiceMock).logWrite(eq(MUNICIPALITY_ID), eq(CREATE), any());
	}

	@Test
	void tellsACreateLifecareNeverAnsweredApart() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any(byte[].class))).thenThrow(Problem.valueOf(BAD_GATEWAY, "Lifecare answered with status 500"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(BAD_GATEWAY);
				assertThat(problem.getDetail()).isEqualTo(NormCalculationService.CREATE_UNANSWERED);
			});
		doThrow(new IllegalStateException("timeout")).when(integrationMock).createCalculation(eq(SERVICE_ID), any(byte[].class));
		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasMessageContaining(NormCalculationService.CREATE_UNANSWERED);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void failsWhenLifecareCreatesWithoutAnId() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any(byte[].class))).thenReturn(bytes("{}"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasMessageContaining(NormCalculationService.CREATED_WITHOUT_ID);
		verifyNoInteractions(accessLogServiceMock);
	}

	/** Lifecare reads the calculation for edit, then, once saved, as final. */
	private void readsForEditThenAsFinal() {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes(forEdit(savedCalculation()).toString()),
			bytes(forEdit(savedCalculation().put("isFinalized", true)).toString()));
	}

	private void readsForEdit(final ObjectNode forEdit) {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes(forEdit.toString()));
	}

	/** PlacePersons answers without a norm, so the saved one with its shared costs stays. */
	private void placesWhereTheMembersAre() {
		when(integrationMock.placePersons(any())).thenReturn(bytes("{\"calculationPersons\":" + savedCalculation().path("calculationPersons") + "}"));
	}

	private NormCalculation change(final NormCalculationChange change) {
		return service.changeCalculation(MUNICIPALITY_ID, CALCULATION_ID, change);
	}

	private static NormCalculationChange header(final NormCalculationHeaderChange header) {
		return NormCalculationChange.create().withHeader(header);
	}

	@Test
	void readsTheCalculationWithWhatAChangeMayName() {
		final var calculation = service.getCalculation(MUNICIPALITY_ID, CALCULATION_ID);

		assertThat(calculation.getCalculationId()).isEqualTo(30);
		assertThat(calculation.getIncomes()).singleElement().satisfies(income -> {
			assertThat(income.getAmountApplicant()).isEqualByComparingTo("5000");
			assertThat(income.getApplicantJobStimulus()).isTrue();
		});
		assertThat(calculation.getCatalogue().getNorms()).extracting(NormCalculationCatalogueEntry::getName).containsExactly("Riksnorm 2026");
		assertThat(calculation.getCatalogue().getIncomeTypes()).extracting(NormCalculationCatalogueEntry::getId).containsExactly(1);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(CALCULATION_OBJECT, APPLICANT_OBJECT));
	}

	@Test
	void changesARowCountingJobbstimulansFromTheGrossOnlyOnce() {
		final var changed = change(NormCalculationChange.create().withExpense(NormCalculationExpenseChange.create().withAction("change").withRowId("E-3")
			.withAppliedAmount(BigDecimal.valueOf(5000)).withApprovedAmount(BigDecimal.valueOf(4500))));

		final var body = sentUpdate();
		assertThat(objects(body, "calculationExpenses").getFirst().path("approvedAmount").intValue()).isEqualTo(4500);
		// The untouched income stays 3 750 counted from 5 000 gross, not 25 % off 3 750 again.
		assertThat(objects(body, "calculationIncomes").getFirst().path("amountApplicant").intValue()).isEqualTo(3750);
		assertThat(objects(body, "calculationIncomes").getFirst().path("grossAmountApplicant").intValue()).isEqualTo(5000);
		assertThat(body.path("isFinalized").booleanValue()).isFalse();
		// The answer is read for edit again, so its row ids are the ones the next change looks up.
		verify(integrationMock, times(2)).getCalculationForEdit(CALCULATION_ID);
		assertThat(changed.getCalculationId()).isEqualTo(30);
		assertThat(changed.getExpenses()).extracting(NormCalculationExpense::getRowId).containsExactly("E-3");
		assertThat(changed.getCatalogue().getNorms()).isNotEmpty();
		verify(integrationMock, never()).getCalculationAmount(any());
		verify(integrationMock, never()).getCalculationSharedCost(any());
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, CALCULATION_OBJECT);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(APPLICANT_OBJECT));
	}

	@Test
	void logsAChangeLifecareSavedEvenWhenTheAnswerCannotBeRead() {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes(forEdit(savedCalculation()).toString()))
			.thenThrow(Problem.valueOf(BAD_GATEWAY, "unreadable"));
		final var change = NormCalculationChange.create();

		assertThatThrownBy(() -> change(change)).hasMessageContaining("unreadable");
		verify(integrationMock).updateCalculation(eq(CALCULATION_ID), any(byte[].class));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, CALCULATION_OBJECT);
	}

	@Test
	void recountsWithoutAChange() {
		change(NormCalculationChange.create());

		assertThat(objects(sentUpdate(), "calculationPersons").getFirst().path("amount").intValue()).isEqualTo(3940);
	}

	@Test
	void hasLifecareCountAMembersAmountAgainWhenTheDaysOrTheNormRowChange() {
		final var saved = savedCalculation();
		saved.set("norm", JSON.readTree("{\"rows\":[{\"rowId\":2,\"name\":\"Ensamstående 3940.00\",\"monthlyAmount\":3940,\"dailyAmount\":130}]}"));
		readsForEdit(forEdit(saved));
		when(integrationMock.getCalculationAmount(any())).thenReturn(bytes("{\"amount\":1300}"));

		change(NormCalculationChange.create().withMember(NormCalculationMemberChange.create().withRowId("1").withDays(10).withNormRowId(2)));

		verify(integrationMock).getCalculationAmount(bodyCaptor.capture());
		final var amountBody = JSON.readTree(bodyCaptor.getValue());
		assertThat(amountBody.path("person").path("deviationDays").intValue()).isEqualTo(10);
		assertThat(amountBody.path("normRow").path("rowId").intValue()).isEqualTo(2);
		final var sent = objects(sentUpdate(), "calculationPersons").getFirst();
		assertThat(sent.path("normRowId").intValue()).isEqualTo(2);
		assertThat(sent.path("amount").intValue()).isEqualTo(1300);
	}

	@Test
	void keepsANormRowAMemberAlreadyHas() {
		when(integrationMock.placePersons(any())).thenReturn(bytes("""
			{"calculationPersons":[{"personId":"19880209T050","normRowId":1,"normRow":"Make/maka/sambo","amount":3550}]}"""));

		change(NormCalculationChange.create());

		final var sent = objects(sentUpdate(), "calculationPersons").getFirst();
		assertThat(sent.path("normRowId").intValue()).isEqualTo(2);
		assertThat(sent.path("amount").intValue()).isEqualTo(3940);
	}

	@Test
	void setsAnOwnHouseholdSizeAndCountsTheSharedCosts() {
		final var saved = savedCalculation();
		saved.set("norm", JSON.readTree("{\"shared\":[{\"normId\":1,\"noOfMembers\":1,\"monthlyAmount\":1280},{\"normId\":1,\"noOfMembers\":4,\"monthlyAmount\":2030}]}"));
		readsForEdit(forEdit(saved));
		placesWhereTheMembersAre();
		when(integrationMock.getCalculationSharedCost(any())).thenReturn(bytes("2030"));

		change(header(NormCalculationHeaderChange.create().withCustomHouseholdSize(true).withHouseholdSize(4)));

		verify(integrationMock).getCalculationSharedCost(bodyCaptor.capture());
		assertThat(JSON.readTree(bodyCaptor.getValue())).isEqualTo(JSON.readTree("""
			{"startDate":"2026-09-01","endDate":"2026-09-30","normShared":{"normId":1,"noOfMembers":4,"monthlyAmount":2030}}"""));
		final var body = sentUpdate();
		assertThat(body.path("householdSize").intValue()).isEqualTo(4);
		assertThat(body.path("saveHouseholdSize").booleanValue()).isTrue();
		assertThat(body.path("amountForHouseholdSize").intValue()).isEqualTo(2030);
		// One member's share of a household of four: 2 030 x 1/4.
		assertThat(body.path("commonHouseholdCost").intValue()).isEqualTo(508);
	}

	@Test
	void leavesTheSharedCostsWhenTheNormHasNoRowForTheSize() {
		change(header(NormCalculationHeaderChange.create().withCustomHouseholdSize(true).withHouseholdSize(4)));

		verify(integrationMock, never()).getCalculationSharedCost(any());
		assertThat(sentUpdate().has("amountForHouseholdSize")).isFalse();
	}

	@Test
	void failsWhenLifecareDoesNotCountTheSharedCosts() {
		final var saved = savedCalculation();
		saved.set("norm", JSON.readTree("{\"shared\":[{\"normId\":1,\"noOfMembers\":4}]}"));
		readsForEdit(forEdit(saved));
		placesWhereTheMembersAre();
		when(integrationMock.getCalculationSharedCost(any())).thenReturn(bytes("{}"));
		final var change = header(NormCalculationHeaderChange.create().withCustomHouseholdSize(true).withHouseholdSize(4));

		assertThatThrownBy(() -> change(change))
			.hasFieldOrPropertyWithValue("status", BAD_GATEWAY)
			.hasMessageContaining(CalculationCounting.NO_SHARED_COST);
		verify(integrationMock, never()).updateCalculation(anyLong(), any(byte[].class));
	}

	@Test
	void putsTheCalculationOnAnotherNormEveryMemberWhereLifecarePlacesThem() {
		final var forEdit = forEdit(savedCalculation());
		forEdit.set("norms", JSON.readTree("[{\"normId\":1,\"name\":\"Riksnorm 2026\"},{\"normId\":6,\"name\":\"Specnorm\"}]"));
		readsForEdit(forEdit);
		when(integrationMock.placePersons(any())).thenReturn(bytes("{\"calculationPersons\":[{\"personId\":\"19880209T050\",\"normRowId\":1,\"normRow\":\"Make\",\"amount\":2000}]}"));

		change(header(NormCalculationHeaderChange.create().withNormId(6)));

		// Sent on their old rows, as the web app does; Lifecare decides what fits the new norm.
		verify(integrationMock).placePersons(bodyCaptor.capture());
		final var placeBody = JSON.readTree(bodyCaptor.getValue());
		assertThat(placeBody.path("normId").intValue()).isEqualTo(6);
		assertThat(placeBody.path("calculationPersons").get(0).path("normRowId").intValue()).isEqualTo(2);
		final var body = sentUpdate();
		assertThat(body.path("normText").stringValue()).isEqualTo("Specnorm");
		assertThat(objects(body, "calculationPersons").getFirst().path("normRowId").intValue()).isEqualTo(1);
		assertThat(objects(body, "calculationPersons").getFirst().path("amount").intValue()).isEqualTo(2000);
		verify(integrationMock, never()).getCalculationAmount(any());
	}

	@Test
	void savesAsFinal() {
		readsForEditThenAsFinal();

		final var changed = change(NormCalculationChange.create().withFinalize(true));

		assertThat(sentUpdate().path("isFinalized").booleanValue()).isTrue();
		assertThat(changed.getFinalized()).isTrue();
	}

	@Test
	void refusesAnyChangeToACalculationLifecareHoldsAsFinal() {
		readsForEdit(forEdit(savedCalculation().put("isFinalized", true)));
		final var change = NormCalculationChange.create();

		assertThatThrownBy(() -> change(change))
			.hasFieldOrPropertyWithValue("status", UNPROCESSABLE_CONTENT)
			.hasMessageContaining(NormCalculationService.FINALIZED);
		verify(integrationMock, never()).updateCalculation(anyLong(), any(byte[].class));
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void refusesMoreThanOneChange() {
		final var change = header(NormCalculationHeaderChange.create().withNormId(1)).withMember(NormCalculationMemberChange.create().withRowId("1"));

		assertThatThrownBy(() -> change(change))
			.hasFieldOrPropertyWithValue("status", BAD_REQUEST)
			.hasMessageContaining(NormCalculationService.MORE_THAN_ONE_CHANGE);
		verify(integrationMock, never()).getCalculationForEdit(anyLong());
	}

	@Test
	void refusesAChangeNamingARowTheCalculationLacks() {
		final var change = NormCalculationChange.create().withIncome(NormCalculationIncomeChange.create().withAction("remove").withRowId("99"));

		assertThatThrownBy(() -> change(change)).hasFieldOrPropertyWithValue("status", NOT_FOUND);
		// Refused before anything else is asked.
		verifyNoInteractions(partyIntegrationMock);
		verify(integrationMock, never()).getJobStimulus(anyLong());
		verify(integrationMock, never()).updateCalculation(anyLong(), any(byte[].class));
	}

	@Test
	void removesAnIncome() {
		change(NormCalculationChange.create().withIncome(NormCalculationIncomeChange.create().withAction("remove").withRowId("1")));

		assertThat(objects(sentUpdate(), "calculationIncomes").getFirst().path("amountApplicant").intValue()).isZero();
	}
}
