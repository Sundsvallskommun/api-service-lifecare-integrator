package se.sundsvall.lifecareintegrator.service.normcalculation;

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
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.APPLICANT_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.CHILD_PARTY_ID;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.blank;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.catalogues;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.forEdit;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.request;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.savedCalculation;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationJson.objects;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NormCalculationServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final long SERVICE_ID = 1;
	private static final long CALCULATION_ID = 30;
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
		when(integrationMock.createCalculation(eq(SERVICE_ID), any())).thenReturn(bytes(savedCalculation().toString()));
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes(forEdit(savedCalculation()).toString()));
		when(integrationMock.updateCalculation(eq(CALCULATION_ID), any())).thenReturn(bytes(savedCalculation().put("isFinalized", true).toString()));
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
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, toFamilyCareObject(CALCULATION, 30, APPLICANT_PARTY_ID, 1));
		verify(integrationMock, never()).updateCalculation(anyLong(), any());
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
		final var created = service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request().withFinalize(true));

		final var body = sentUpdate();
		assertThat(body.path("isFinalized").booleanValue()).isTrue();
		// The saved income stays 3 750 counted from 5 000 gross, not 25 % off 3 750 again.
		assertThat(objects(body, "calculationIncomes").getFirst().path("amountApplicant").intValue()).isEqualTo(3750);
		assertThat(objects(body, "calculationIncomes").getFirst().path("grossAmountApplicant").intValue()).isEqualTo(5000);
		assertThat(created.getFinalized()).isTrue();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, toFamilyCareObject(CALCULATION, 30, APPLICANT_PARTY_ID, 1));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, toFamilyCareObject(CALCULATION, CALCULATION_ID, "1"));
	}

	@Test
	void failsWhenLifecareReadsTheNewCalculationBackWithoutOne() {
		when(integrationMock.getCalculationForEdit(CALCULATION_ID)).thenReturn(bytes("{}"));
		final var request = request().withFinalize(true);

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasFieldOrPropertyWithValue("status", BAD_GATEWAY);
		verify(integrationMock, never()).updateCalculation(anyLong(), any());
	}

	@Test
	void passesOnARefusalOfTheCreate() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any())).thenThrow(Problem.valueOf(UNPROCESSABLE_CONTENT, "Lifecare's own text"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> assertThat(problem.getDetail()).isEqualTo("Lifecare's own text"));
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void tellsACreateLifecareNeverAnsweredApart() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any())).thenThrow(Problem.valueOf(BAD_GATEWAY, "Lifecare answered with status 500"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(BAD_GATEWAY);
				assertThat(problem.getDetail()).isEqualTo(NormCalculationService.CREATE_UNANSWERED);
			});
		doThrow(new IllegalStateException("timeout")).when(integrationMock).createCalculation(eq(SERVICE_ID), any());
		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasMessageContaining(NormCalculationService.CREATE_UNANSWERED);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void failsWhenLifecareCreatesWithoutAnId() {
		when(integrationMock.createCalculation(eq(SERVICE_ID), any())).thenReturn(bytes("{}"));
		final var request = request();

		assertThatThrownBy(() -> service.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request))
			.hasMessageContaining(NormCalculationService.CREATED_WITHOUT_ID);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void readsNothingButLifecaresJson() {
		assertThat(CalculationCounting.read(null).isMissingNode()).isTrue();
		assertThat(CalculationCounting.read(new byte[0]).isMissingNode()).isTrue();
		assertThat(CalculationCounting.read(bytes("[1]"))).isInstanceOf(JsonNode.class);
	}
}
