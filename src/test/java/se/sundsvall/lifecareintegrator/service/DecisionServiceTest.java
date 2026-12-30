package se.sundsvall.lifecareintegrator.service;

import generated.se.sundsvall.elderlycare.WEECIntegrationContractsCommonV1Caseworker;
import generated.se.sundsvall.elderlycare.WEECIntegrationContractsDecisionV1Decision;
import generated.se.sundsvall.elderlycare.WEECIntegrationContractsDecisionV1LssDecision;
import generated.se.sundsvall.familycare.PersonBasedDecisionDTO;
import generated.se.sundsvall.familycare.PersonBasedDecisionPersonDTO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.Decision;
import se.sundsvall.lifecareintegrator.api.model.common.SourceStatus;
import se.sundsvall.lifecareintegrator.api.model.familycare.RelatedPerson;
import se.sundsvall.lifecareintegrator.integration.elderlycare.ElderlyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.employee.EmployeeIntegration;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_LSS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_SOL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

@ExtendWith(MockitoExtension.class)
class DecisionServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_NUMBER = "199001011234";
	private static final String OTHER_PERSON_NUMBER = "198001011234";
	private static final String DECISION_ID = "1001";
	private static final String RELATED_PERSON_NUMBER = "199505057890";
	private static final String RELATED_PARTY_ID = "22222222-5798-11e9-ae24-57fa13b361e2";

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private ElderlyCareIntegration elderlyCareIntegrationMock;

	@Mock
	private FamilyCareIntegration familyCareIntegrationMock;

	@Mock
	private EmployeeIntegration employeeIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@InjectMocks
	private DecisionService decisionService;

	@Test
	void getDecisions() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1).date(LocalDateTime.parse("2026-01-01T00:00:00"))));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1LssDecision().id(2).date(LocalDateTime.parse("2026-03-01T00:00:00"))));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(3).date("2026-02-01")));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		// Verify: merged and sorted by decision date, most recent first
		assertThat(result.getDecisions())
			.extracting(Decision::getSource, Decision::getLaw, Decision::getDecisionId)
			.containsExactly(
				tuple("ELDERLY_CARE", "LSS", "2"),
				tuple("FAMILY_CARE", null, "3"),
				tuple("ELDERLY_CARE", "SOL", "1"));
		assertThat(result.getSources())
			.extracting(SourceStatus::getSource, SourceStatus::getLaw, SourceStatus::getStatus)
			.containsExactly(
				tuple("ELDERLY_CARE", "SOL", "OK"),
				tuple("ELDERLY_CARE", "LSS", "OK"),
				tuple("FAMILY_CARE", null, "OK"));

		// No bounds: FC is asked for everything
		verify(familyCareIntegrationMock).getAllDecisions(PERSON_NUMBER, LocalDate.parse("1900-01-01"), LocalDate.parse("2100-12-31"));

		// Every decision given out is logged under its own source
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(ELDERLY_CARE_LSS, DECISION, "2", PARTY_ID, null, null),
			new AccessedObject(FAMILY_CARE, DECISION, "3", PARTY_ID, null, null),
			new AccessedObject(ELDERLY_CARE_SOL, DECISION, "1", PARTY_ID, null, null)));
	}

	/**
	 * A FamilyCare decision no longer carries the raw personnummer of the persons it names: the personnummer is
	 * resolved to a partyId (in one batch call for every person on every FC decision) before the decision reaches the
	 * caller, and the personnummer itself must never appear anywhere in the response.
	 */
	@Test
	void getDecisionsResolvesFamilyCarePersonsToPartyIdsInOneBatch() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(3).date("2026-02-01")
				.decisionPersonDTOs(List.of(new PersonBasedDecisionPersonDTO()
					.personId(RELATED_PERSON_NUMBER)
					.name("Kalle Karlsson")
					.isCoApplicant(false)))));
		when(partyIntegrationMock.getPartyIds(MUNICIPALITY_ID, List.of(RELATED_PERSON_NUMBER)))
			.thenReturn(Map.of(RELATED_PERSON_NUMBER, RELATED_PARTY_ID));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		// Verify: the batch call was made exactly once with the personnummer found on the decision
		verify(partyIntegrationMock).getPartyIds(MUNICIPALITY_ID, List.of(RELATED_PERSON_NUMBER));

		final var persons = result.getDecisions().getFirst().getFamilyCareDetails().getPersons();
		assertThat(persons).extracting(RelatedPerson::getPartyId).containsExactly(RELATED_PARTY_ID);

		// The personnummer itself must never survive into the response
		assertThat(result.getDecisions().toString()).doesNotContain(RELATED_PERSON_NUMBER);
	}

	@Test
	void getDecisionsWithWindowFiltersElderlyCareOnValidityOverlap() {
		// Parameter values
		final var from = LocalDate.parse("2026-01-01");
		final var to = LocalDate.parse("2026-06-30");

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(
			// Ends before the window — filtered out
			new WEECIntegrationContractsDecisionV1Decision().id(1)
				.fromDate(LocalDateTime.parse("2020-01-01T00:00:00"))
				.toDate(LocalDateTime.parse("2020-12-31T00:00:00")),
			// Overlaps the window — kept
			new WEECIntegrationContractsDecisionV1Decision().id(2)
				.fromDate(LocalDateTime.parse("2025-06-01T00:00:00"))
				.toDate(LocalDateTime.parse("2026-01-15T00:00:00")),
			// Open-ended — kept
			new WEECIntegrationContractsDecisionV1Decision().id(3)
				.fromDate(LocalDateTime.parse("2026-02-01T00:00:00")),
			// Starts after the window — filtered out
			new WEECIntegrationContractsDecisionV1Decision().id(4)
				.fromDate(LocalDateTime.parse("2026-08-01T00:00:00"))));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, from, to);

		// Verify
		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactlyInAnyOrder("2", "3");
	}

	@Test
	void getDecisionsFiltersFamilyCareOnValidityNotDecisionDate() {
		// Mock
		final var from = LocalDate.parse("2026-01-01");
		final var to = LocalDate.parse("2026-06-30");
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			// Decided before the window but valid into it — kept
			new PersonBasedDecisionDTO().id(11)
				.date("2025-12-10T00:00:00Z")
				.fromDate("2025-12-15T00:00:00Z")
				.toDate("2026-02-28T00:00:00Z"),
			// Decided in the window but valid only after it — filtered out
			new PersonBasedDecisionDTO().id(12)
				.date("2026-06-20T00:00:00Z")
				.fromDate("2026-07-01T00:00:00Z")
				.toDate("2026-07-31T00:00:00Z")));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, from, to);

		// Verify: FC is read without a window, and its decisions filtered as EC's are
		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactly("11");
		verify(familyCareIntegrationMock).getAllDecisions(PERSON_NUMBER, LocalDate.parse("1900-01-01"), LocalDate.parse("2100-12-31"));
	}

	@Test
	void getDecisionsWithOnlyFromKeepsWhatEndsOnOrAfterIt() {
		mockSolDecisionsAroundTheYear2026();

		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, LocalDate.parse("2026-01-01"), null);

		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactlyInAnyOrder("2", "3", "4");
	}

	@Test
	void getDecisionsWithOnlyToKeepsWhatStartsOnOrBeforeIt() {
		mockSolDecisionsAroundTheYear2026();

		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, LocalDate.parse("2026-06-30"));

		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactlyInAnyOrder("1", "2", "3");
	}

	/** 1 ends in 2020, 2 spans New Year 2026, 3 starts in February 2026 without an end, 4 starts in August 2026. */
	private void mockSolDecisionsAroundTheYear2026() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1)
				.fromDate(LocalDateTime.parse("2020-01-01T00:00:00"))
				.toDate(LocalDateTime.parse("2020-12-31T00:00:00")),
			new WEECIntegrationContractsDecisionV1Decision().id(2)
				.fromDate(LocalDateTime.parse("2025-06-01T00:00:00"))
				.toDate(LocalDateTime.parse("2026-01-15T00:00:00")),
			new WEECIntegrationContractsDecisionV1Decision().id(3)
				.fromDate(LocalDateTime.parse("2026-02-01T00:00:00")),
			new WEECIntegrationContractsDecisionV1Decision().id(4)
				.fromDate(LocalDateTime.parse("2026-08-01T00:00:00"))));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());
	}

	@Test
	void getDecisionsWithFailingSourceReturnsPartialResult() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1)));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenThrow(new RuntimeException("FC is down"));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		// Verify: the reachable sources are returned, the failing one is flagged
		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactly("1");
		assertThat(result.getSources())
			.extracting(SourceStatus::getSource, SourceStatus::getLaw, SourceStatus::getStatus)
			.containsExactly(
				tuple("ELDERLY_CARE", "SOL", "OK"),
				tuple("ELDERLY_CARE", "LSS", "OK"),
				tuple("FAMILY_CARE", null, "UNAVAILABLE"));
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(ELDERLY_CARE_SOL, DECISION, "1", PARTY_ID, null, null)));
	}

	@Test
	void getDecisionsWithAllSourcesFailing() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenThrow(new RuntimeException("EC is down"));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenThrow(new RuntimeException("EC is down"));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenThrow(new RuntimeException("FC is down"));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		// Verify: still a 200-shaped response, all sources flagged
		assertThat(result.getDecisions()).isEmpty();
		assertThat(result.getSources())
			.extracting(SourceStatus::getStatus)
			.containsOnly("UNAVAILABLE");
	}

	@Test
	void getDecisionsFailsWhenPartyFailsAfterLifecareAnswered() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(new PersonBasedDecisionDTO().id(7)));
		when(partyIntegrationMock.getPartyIds(eq(MUNICIPALITY_ID), any())).thenThrow(Problem.valueOf(BAD_GATEWAY, "Party is down"));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null));

		// Verify: not hidden as an unavailable source
		assertThat(exception.getStatus()).isEqualTo(BAD_GATEWAY);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDecisionsWithUnknownPartyId() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenThrow(Problem.valueOf(NOT_FOUND, "No person number found"));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verifyNoInteractions(elderlyCareIntegrationMock, familyCareIntegrationMock);
	}

	@Test
	void getDecisionsWithInvertedDateWindow() {
		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, LocalDate.parse("2026-06-30"), LocalDate.parse("2026-01-01")));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("'from' must be on or before 'to'");
		verifyNoInteractions(partyIntegrationMock, elderlyCareIntegrationMock, familyCareIntegrationMock);
	}

	@Test
	void getDecisionsSortsNullDecisionDatesLast() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1)));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(2).date("2026-02-01")));

		// Act
		final var result = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		// Verify
		assertThat(result.getDecisions())
			.extracting(Decision::getDecisionId)
			.containsExactly("2", "1");
	}

	@Test
	void aCaseworkerWithoutANameIsResolvedOnceAcrossTheDecisionsOfOneSource() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of(
			lssDecisionWithBlankSfbCaseworker(1), lssDecisionWithBlankSfbCaseworker(2)));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());
		when(employeeIntegrationMock.getFullName(MUNICIPALITY_ID, "LOHE")).thenReturn(Optional.of("Lotta Helsinger"));

		final var response = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		assertThat(response.getDecisions())
			.extracting(decision -> decision.getElderlyCareDetails().getSfbCaseworker())
			.containsExactly("Lotta Helsinger", "Lotta Helsinger");

		// Two decisions, one lookup: Lifecare repeats the same caseworker across a person's decisions.
		verify(employeeIntegrationMock, times(1)).getFullName(MUNICIPALITY_ID, "LOHE");
	}

	@Test
	void aCaseworkerWithoutANameIsResolvedForTheSolDecisionsToo() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of(solDecisionWithBlankCaseworker(1)));
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of(lssDecisionWithBlankSfbCaseworker(2)));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());
		when(employeeIntegrationMock.getFullName(MUNICIPALITY_ID, "LOHE")).thenReturn(Optional.of("Lotta Helsinger"));

		final var response = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		assertThat(response.getDecisions())
			.filteredOn(decision -> "SOL".equals(decision.getLaw()))
			.singleElement()
			.satisfies(decision -> assertThat(decision.getDecisionMaker()).isEqualTo("Lotta Helsinger"));

		// Each source looks up its own caseworkers, so one appearing in both SoL and LSS is looked up twice.
		verify(employeeIntegrationMock, times(2)).getFullName(MUNICIPALITY_ID, "LOHE");
	}

	@Test
	void anUnresolvableCaseworkerLeavesTheNameOutRatherThanBlank() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of(lssDecisionWithBlankSfbCaseworker(1)));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());
		when(employeeIntegrationMock.getFullName(MUNICIPALITY_ID, "LOHE")).thenReturn(Optional.empty());

		final var response = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		assertThat(response.getDecisions()).singleElement()
			.satisfies(decision -> assertThat(decision.getElderlyCareDetails().getSfbCaseworker()).isNull());
		// The source stays OK — a missing caseworker name is not a failed decision read.
		assertThat(response.getSources()).extracting(SourceStatus::getStatus).contains("OK");
	}

	@Test
	void theLawComesFromTheDecisionRatherThanTheEndpoint() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecisions(PERSON_NUMBER)).thenReturn(List.of());
		when(elderlyCareIntegrationMock.getLssDecisions(PERSON_NUMBER)).thenReturn(List.of(
			new WEECIntegrationContractsDecisionV1LssDecision().id(1).law(3),
			new WEECIntegrationContractsDecisionV1LssDecision().id(2).law(7)));
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of());

		final var response = decisionService.getDecisions(MUNICIPALITY_ID, PARTY_ID, null, null);

		assertThat(response.getDecisions()).extracting(Decision::getDecisionId, Decision::getLaw)
			.containsExactlyInAnyOrder(tuple("1", "LSS"), tuple("2", "SFB"));

		// The source still reports the fetch it was: SFB decisions arrive through the LSS read.
		assertThat(response.getSources()).extracting(SourceStatus::getLaw).containsExactly("SOL", "LSS", null);
	}

	private static WEECIntegrationContractsDecisionV1LssDecision lssDecisionWithBlankSfbCaseworker(final int id) {
		return new WEECIntegrationContractsDecisionV1LssDecision()
			.id(id)
			.law(7)
			.sfbCaseworker(new WEECIntegrationContractsCommonV1Caseworker().id("LOHE").fullName(""));
	}

	private static WEECIntegrationContractsDecisionV1Decision solDecisionWithBlankCaseworker(final int id) {
		return new WEECIntegrationContractsDecisionV1Decision()
			.id(id)
			.caseworker(new WEECIntegrationContractsCommonV1Caseworker().id("LOHE").fullName(""));
	}

	@Test
	void getDecisionFromElderlyCareSol() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecision(DECISION_ID)).thenReturn(Optional.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1001).personId(PERSON_NUMBER).date(LocalDateTime.parse("2026-01-01T00:00:00"))));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SOL");

		// Verify
		assertThat(result.getSource()).isEqualTo("ELDERLY_CARE");
		assertThat(result.getLaw()).isEqualTo("SOL");
		assertThat(result.getDecisionId()).isEqualTo(DECISION_ID);
		assertThat(result.getDecided()).isEqualTo(LocalDate.parse("2026-01-01"));
		verify(elderlyCareIntegrationMock).getSolDecision(DECISION_ID);
		verifyNoMoreInteractions(elderlyCareIntegrationMock);
		verifyNoInteractions(familyCareIntegrationMock);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(ELDERLY_CARE_SOL, DECISION, DECISION_ID, PARTY_ID, null, null)));
	}

	@Test
	void getDecisionFromElderlyCareLss() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getLssDecision(DECISION_ID)).thenReturn(Optional.of(
			new WEECIntegrationContractsDecisionV1LssDecision().id(1001).personId(PERSON_NUMBER).law(3)));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "LSS");

		// Verify
		assertThat(result.getSource()).isEqualTo("ELDERLY_CARE");
		assertThat(result.getLaw()).isEqualTo("LSS");
		assertThat(result.getDecisionId()).isEqualTo(DECISION_ID);
		verify(elderlyCareIntegrationMock).getLssDecision(DECISION_ID);
		verifyNoMoreInteractions(elderlyCareIntegrationMock);
		verifyNoInteractions(familyCareIntegrationMock);
	}

	@Test
	void getDecisionWithLawSfbIsServedByTheLssSource() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getLssDecision(DECISION_ID)).thenReturn(Optional.of(
			new WEECIntegrationContractsDecisionV1LssDecision().id(1001).personId(PERSON_NUMBER).law(7)));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SFB");

		// Verify: the law is the decision's own, as on the list
		assertThat(result.getLaw()).isEqualTo("SFB");
		verify(elderlyCareIntegrationMock).getLssDecision(DECISION_ID);
		verifyNoMoreInteractions(elderlyCareIntegrationMock);
	}

	@Test
	void getDecisionFromElderlyCareSolResolvesTheCaseworkerName() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecision(DECISION_ID)).thenReturn(Optional.of(
			solDecisionWithBlankCaseworker(1001).personId(PERSON_NUMBER)));
		when(employeeIntegrationMock.getFullName(MUNICIPALITY_ID, "LOHE")).thenReturn(Optional.of("Lotta Helsinger"));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SOL");

		// Verify
		assertThat(result.getDecisionMaker()).isEqualTo("Lotta Helsinger");
		verify(employeeIntegrationMock).getFullName(MUNICIPALITY_ID, "LOHE");
	}

	@Test
	void getDecisionFromElderlyCareResolvesTheCaseworkerName() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getLssDecision(DECISION_ID)).thenReturn(Optional.of(
			lssDecisionWithBlankSfbCaseworker(1001).personId(PERSON_NUMBER)));
		when(employeeIntegrationMock.getFullName(MUNICIPALITY_ID, "LOHE")).thenReturn(Optional.of("Lotta Helsinger"));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SFB");

		// Verify
		assertThat(result.getElderlyCareDetails().getSfbCaseworker()).isEqualTo("Lotta Helsinger");
		verify(employeeIntegrationMock).getFullName(MUNICIPALITY_ID, "LOHE");
	}

	@Test
	void getDecisionFromFamilyCare() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(1000).date("2026-01-01"),
			new PersonBasedDecisionDTO().id(1001).date("2026-02-01")));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", null);

		// Verify: all the party's decisions are listed and the one with the id picked out
		assertThat(result.getSource()).isEqualTo("FAMILY_CARE");
		assertThat(result.getLaw()).isNull();
		assertThat(result.getDecisionId()).isEqualTo(DECISION_ID);
		assertThat(result.getDecided()).isEqualTo(LocalDate.parse("2026-02-01"));
		verify(familyCareIntegrationMock).getAllDecisions(PERSON_NUMBER, LocalDate.parse("1900-01-01"), LocalDate.parse("2100-12-31"));
		verifyNoInteractions(elderlyCareIntegrationMock, employeeIntegrationMock);
	}

	@Test
	void getDecisionFromFamilyCareResolvesPersonsToPartyIdsWithoutLeakingThePersonNumber() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(1001).date("2026-02-01")
				.decisionPersonDTOs(List.of(new PersonBasedDecisionPersonDTO()
					.personId(RELATED_PERSON_NUMBER)
					.name("Kalle Karlsson")
					.isCoApplicant(true)))));
		when(partyIntegrationMock.getPartyIds(MUNICIPALITY_ID, List.of(RELATED_PERSON_NUMBER)))
			.thenReturn(Map.of(RELATED_PERSON_NUMBER, RELATED_PARTY_ID));

		// Act
		final var result = decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", null);

		// Verify
		verify(partyIntegrationMock).getPartyIds(MUNICIPALITY_ID, List.of(RELATED_PERSON_NUMBER));
		assertThat(result.getFamilyCareDetails().getPersons())
			.extracting(RelatedPerson::getPartyId, RelatedPerson::getCoApplicant)
			.containsExactly(tuple(RELATED_PARTY_ID, true));
		assertThat(result.toString()).doesNotContain(RELATED_PERSON_NUMBER);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(FAMILY_CARE, DECISION, "1001", PARTY_ID, null, null),
			new AccessedObject(FAMILY_CARE, PERSON, RELATED_PARTY_ID, PARTY_ID, null, null)));
	}

	@Test
	void getDecisionFromFamilyCareNotFound() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenReturn(List.of(
			new PersonBasedDecisionDTO().id(1000)));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", null));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getDetail()).isEqualTo("No decision with id '1001' found in source FAMILY_CARE for partyId '" + PARTY_ID + "'");
	}

	@Test
	void getDecisionFromElderlyCareNotFound() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecision(DECISION_ID)).thenReturn(Optional.empty());

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SOL"));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		assertThat(exception.getDetail()).isEqualTo("No decision with id '1001' found in source ELDERLY_CARE (SOL) for partyId '" + PARTY_ID + "'");
	}

	@Test
	void getDecisionBelongingToAnotherPersonIsNotFound() {
		// Mock: EC serves any decision by id — one that belongs to someone else must not be published
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getSolDecision(DECISION_ID)).thenReturn(Optional.of(
			new WEECIntegrationContractsDecisionV1Decision().id(1001).personId(OTHER_PERSON_NUMBER)));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "SOL"));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDecisionWithoutPersonOnTheDecisionIsNotFound() {
		// Mock: no PersonId on the decision means ownership cannot be established — never publish on a guess
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(elderlyCareIntegrationMock.getLssDecision(DECISION_ID)).thenReturn(Optional.of(
			new WEECIntegrationContractsDecisionV1LssDecision().id(1001)));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", "LSS"));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
	}

	@Test
	void getDecisionFromElderlyCareWithoutLaw() {
		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "ELDERLY_CARE", null));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("'law' is required when 'source' is ELDERLY_CARE");
		verifyNoInteractions(partyIntegrationMock, elderlyCareIntegrationMock, familyCareIntegrationMock);
	}

	@Test
	void getDecisionFromFamilyCareWithLaw() {
		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", "SOL"));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(exception.getDetail()).isEqualTo("'law' is not applicable when 'source' is FAMILY_CARE");
		verifyNoInteractions(partyIntegrationMock, elderlyCareIntegrationMock, familyCareIntegrationMock);
	}

	@Test
	void getDecisionWithUnknownPartyId() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenThrow(Problem.valueOf(NOT_FOUND, "No person number found"));

		// Act
		final var exception = assertThrows(ThrowableProblem.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", null));

		// Verify
		assertThat(exception.getStatus()).isEqualTo(NOT_FOUND);
		verifyNoInteractions(elderlyCareIntegrationMock, familyCareIntegrationMock);
	}

	@Test
	void getDecisionWithFailingSourceFailsTheRequest() {
		// Mock: unlike the list, there is no partial result to fall back on
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getAllDecisions(any(), any(), any())).thenThrow(new RuntimeException("FC is down"));

		// Act
		final var exception = assertThrows(RuntimeException.class,
			() -> decisionService.getDecision(MUNICIPALITY_ID, PARTY_ID, DECISION_ID, "FAMILY_CARE", null));

		// Verify
		assertThat(exception.getMessage()).isEqualTo("FC is down");
	}
}
