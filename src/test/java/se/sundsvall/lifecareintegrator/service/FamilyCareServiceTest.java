package se.sundsvall.lifecareintegrator.service;

import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedAktualiseringDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedCalculationDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedDocumentDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedExecutionDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedInvestigationDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedPaymentDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedResourceAllocationDTO;
import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedServiceDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringProposalDTO;
import generated.se.sundsvall.familycare.PersonBasedCalculationDTO;
import generated.se.sundsvall.familycare.PersonBasedCalculationHouseholdMemberDTO;
import generated.se.sundsvall.familycare.PersonBasedCalculationPersonDTO;
import generated.se.sundsvall.familycare.PersonBasedCalculationProposalDTO;
import generated.se.sundsvall.familycare.PersonBasedContactDTO;
import generated.se.sundsvall.familycare.PersonBasedDocumentDTO;
import generated.se.sundsvall.familycare.PersonBasedExecutionDTO;
import generated.se.sundsvall.familycare.PersonBasedInvestigationDTO;
import generated.se.sundsvall.familycare.PersonBasedPaymentDTO;
import generated.se.sundsvall.familycare.PersonBasedPersonDTO;
import generated.se.sundsvall.familycare.PersonBasedResourceAllocationDTO;
import generated.se.sundsvall.familycare.PersonBasedServiceDTO;
import generated.se.sundsvall.familycare.PostAktualiseringsBodyRequest;
import generated.se.sundsvall.familycare.PostCalculationBodyRequest;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.CalculationPersonRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.PeriodParameters;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.EXECUTION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.INVESTIGATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.RESOURCE_ALLOCATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.ACTUALISATION_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;

@ExtendWith(MockitoExtension.class)
class FamilyCareServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_NUMBER = "199001011234";
	private static final String MEMBER_PARTY_ID = "b3a1b9c2-5798-11e9-ae24-57fa13b361e2";
	private static final String MEMBER_PERSON_NUMBER = "199212312345";

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private FamilyCareIntegration familyCareIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@InjectMocks
	private FamilyCareService familyCareService;

	@Test
	void getPerson() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPerson(PERSON_NUMBER)).thenReturn(Optional.of(new PersonBasedPersonDTO().name("Test Person")));

		// Act
		final var result = familyCareService.getPerson(MUNICIPALITY_ID, PARTY_ID);

		// Verify: personnummer is what gets forwarded to FC, and it is not exposed
		assertThat(result.getName()).isEqualTo("Test Person");
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(familyCareIntegrationMock).getPerson(PERSON_NUMBER);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, null)));
	}

	@Test
	void getPersonLifecareDoesNotKnowIsNotFoundAndLogsNothing() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPerson(PERSON_NUMBER)).thenReturn(Optional.empty());

		// Act and verify
		assertThatThrownBy(() -> familyCareService.getPerson(MUNICIPALITY_ID, PARTY_ID))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
				assertThat(problem.getDetail()).isEqualTo("No person found for partyId '" + PARTY_ID + "'");
			});
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getPersonThatLifecareRefusesLogsNothing() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPerson(PERSON_NUMBER)).thenThrow(Problem.valueOf(BAD_GATEWAY, "familycare error"));

		// Act and verify
		assertThatThrownBy(() -> familyCareService.getPerson(MUNICIPALITY_ID, PARTY_ID)).isInstanceOf(ThrowableProblem.class);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getContacts() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getContacts(PERSON_NUMBER)).thenReturn(List.of(new PersonBasedContactDTO().id("c-1").name("Contact")));

		// Act
		final var result = familyCareService.getContacts(MUNICIPALITY_ID, PARTY_ID);

		// Verify
		assertThat(result).hasSize(1);
		assertThat(result.getFirst().getName()).isEqualTo("Contact");
		verify(familyCareIntegrationMock).getContacts(PERSON_NUMBER);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CONTACT, "c-1", PARTY_ID, null, null)));
	}

	@Test
	void getActualisationsResolvesPartyAndForwardsWindow() {
		// Parameter values
		final var from = LocalDate.parse("2026-01-01");
		final var to = LocalDate.parse("2026-06-30");
		final var parameters = new PeriodParameters();
		parameters.setPartyId(PARTY_ID);
		parameters.setFrom(from);
		parameters.setTo(to);
		parameters.setLimit(20);
		parameters.setPage(1);
		parameters.setAscending(true);

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisations(PERSON_NUMBER, from, to, 20, 1, true))
			.thenReturn(new ApiPaginationCompositePersonBasedAktualiseringDTO().pageNumber(1).result(List.of(new PersonBasedAktualiseringDTO().id(1).serviceId(42))));

		// Act
		final var result = familyCareService.getActualisations(MUNICIPALITY_ID, parameters);

		// Verify: the resolved person number (not partyId) is forwarded
		assertThat(result.actualisations()).hasSize(1);
		verify(familyCareIntegrationMock).getActualisations(PERSON_NUMBER, from, to, 20, 1, true);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, ACTUALISATION, "1", PARTY_ID, "42", null)));
	}

	@Test
	void getActualisationsUsesOpenWindowWhenDatesMissing() {
		// Parameter values: no dates or ascending set — page/limit default to 1/100
		final var parameters = new PeriodParameters();
		parameters.setPartyId(PARTY_ID);

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisations(any(), any(), any(), any(), anyInt(), any()))
			.thenReturn(new ApiPaginationCompositePersonBasedAktualiseringDTO());

		// Act
		familyCareService.getActualisations(MUNICIPALITY_ID, parameters);

		// Verify: everything is asked for, with default paging (page 1, limit 100)
		verify(familyCareIntegrationMock).getActualisations(PERSON_NUMBER, LocalDate.parse("1900-01-01"), LocalDate.parse("2100-12-31"), 100, 1, null);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of());
	}

	@Test
	void getDocumentContent() {
		// Parameter values
		final var content = new byte[] {
			1, 2, 3
		};

		// Mock
		givenTheDocumentsOfThePerson("doc-1");
		when(familyCareIntegrationMock.getDocumentContent("doc-1")).thenReturn(content);

		// Act
		final var result = familyCareService.getDocumentContent(MUNICIPALITY_ID, PARTY_ID, "doc-1");

		// Verify
		assertThat(result).isEqualTo(content);
		verify(familyCareIntegrationMock).getDocuments(eq(PERSON_NUMBER), any(), any(), isNull(), eq(1), isNull());
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "doc-1", null, null, null)));
	}

	@Test
	void getDocumentContentLifecareAnswersEmptyLogsNothing() {
		givenTheDocumentsOfThePerson("doc-1");
		when(familyCareIntegrationMock.getDocumentContent("doc-1")).thenReturn(new byte[0]);

		assertThat(familyCareService.getDocumentContent(MUNICIPALITY_ID, PARTY_ID, "doc-1")).isEmpty();

		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDocumentContentOfAnotherPersonsDocumentIsNotFound() {
		givenTheDocumentsOfThePerson("doc-2");

		assertThatThrownBy(() -> familyCareService.getDocumentContent(MUNICIPALITY_ID, PARTY_ID, "doc-1"))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
				assertThat(problem.getDetail()).isEqualTo("The document is not one of the person's in Lifecare");
			});
		verify(familyCareIntegrationMock, never()).getDocumentContent(any());
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getDocumentContentOfAPersonWithoutDocumentsIsNotFound() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);

		assertThatThrownBy(() -> familyCareService.getDocumentContent(MUNICIPALITY_ID, PARTY_ID, "doc-1"))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> assertThat(problem.getStatus()).isEqualTo(NOT_FOUND));
		verify(familyCareIntegrationMock, never()).getDocumentContent(any());
	}

	private void givenTheDocumentsOfThePerson(final String documentId) {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getDocuments(eq(PERSON_NUMBER), any(), any(), isNull(), eq(1), isNull()))
			.thenReturn(new ApiPaginationCompositePersonBasedDocumentDTO().result(List.of(new PersonBasedDocumentDTO().id(documentId))));
	}

	private void givenTheActualisationsOfThePerson(final int actualisationId) {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisations(eq(PERSON_NUMBER), any(), any(), isNull(), eq(1), isNull()))
			.thenReturn(new ApiPaginationCompositePersonBasedAktualiseringDTO().result(List.of(new PersonBasedAktualiseringDTO().id(actualisationId))));
	}

	@Test
	void getUsersDoesNotResolveParty() {
		// Parameter values
		final var modifiedAfter = OffsetDateTime.parse("2026-01-01T00:00:00Z");

		// Mock
		when(familyCareIntegrationMock.getUsers(100, 0, modifiedAfter, null)).thenReturn(List.of());

		// Act
		final var result = familyCareService.getUsers(100, 0, modifiedAfter, null);

		// Verify
		assertThat(result.getCaseworkers()).isEmpty();
		verify(familyCareIntegrationMock).getUsers(100, 0, modifiedAfter, null);
		verifyNoInteractions(partyIntegrationMock);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void createActualisationResolvesPartyFromRequest() {
		// Arrange
		final var request = CreateActualisationRequest.create()
			.withPartyId(PARTY_ID)
			.withDate(LocalDate.parse("2026-05-01"))
			.withTypeId(1)
			.withServiceId(7);

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.createActualisation(any())).thenReturn(42);

		// Act
		final var result = familyCareService.createActualisation(MUNICIPALITY_ID, request);

		// Verify: the FC body carries the resolved person number, never the partyId
		final var captor = ArgumentCaptor.forClass(PostAktualiseringsBodyRequest.class);
		verify(familyCareIntegrationMock).createActualisation(captor.capture());
		assertThat(captor.getValue().getPersonId()).isEqualTo(PERSON_NUMBER);
		assertThat(result).isEqualTo(CreateResponse.create().withId(42));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, ACTUALISATION, "42", PARTY_ID, "7", null));
	}

	@Test
	void getCalculationProposalSwapsHouseholdMemberPersonNumbers() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculationProposal(PERSON_NUMBER)).thenReturn(new PersonBasedCalculationProposalDTO()
			.householdMembers(List.of(new PersonBasedCalculationHouseholdMemberDTO().personId(MEMBER_PERSON_NUMBER).name("Member"))));
		when(partyIntegrationMock.getPartyIds(MUNICIPALITY_ID, List.of(MEMBER_PERSON_NUMBER))).thenReturn(Map.of(MEMBER_PERSON_NUMBER, MEMBER_PARTY_ID));

		// Act
		final var result = familyCareService.getCalculationProposal(MUNICIPALITY_ID, PARTY_ID);

		// Verify: household members expose partyId, not person number
		assertThat(result.getHouseholdMembers()).hasSize(1);
		assertThat(result.getHouseholdMembers().getFirst().getPartyId()).isEqualTo(MEMBER_PARTY_ID);
		assertThat(result.getHouseholdMembers().getFirst().getName()).isEqualTo("Member");
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, CALCULATION_PROPOSAL)));
	}

	@Test
	void getCalculationProposalWithoutHouseholdMembers() {
		// Mock: FC may send "HouseholdMembers": null
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculationProposal(PERSON_NUMBER)).thenReturn(new PersonBasedCalculationProposalDTO().householdMembers(null));

		// Act
		final var result = familyCareService.getCalculationProposal(MUNICIPALITY_ID, PARTY_ID);

		// Verify
		assertThat(result.getHouseholdMembers()).isEmpty();
		verify(partyIntegrationMock).getPartyIds(MUNICIPALITY_ID, List.of());
	}

	@Test
	void getCalculationProposalWithoutProposal() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculationProposal(PERSON_NUMBER)).thenReturn(null);

		// Act & verify
		assertThat(familyCareService.getCalculationProposal(MUNICIPALITY_ID, PARTY_ID)).isNull();
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getCalculationsSwapsPersonNumbersForPartyIds() {
		// Parameter values
		final var parameters = new PeriodParameters();
		parameters.setPartyId(PARTY_ID);

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedCalculationDTO()
			.result(List.of(new PersonBasedCalculationDTO().id(1).serviceId(42).calculationPersonDTOs(List.of(
				new PersonBasedCalculationPersonDTO().personId(MEMBER_PERSON_NUMBER).name("Member"))))));
		when(partyIntegrationMock.getPartyIds(MUNICIPALITY_ID, List.of(MEMBER_PERSON_NUMBER))).thenReturn(Map.of(MEMBER_PERSON_NUMBER, MEMBER_PARTY_ID));

		// Act
		final var result = familyCareService.getCalculations(MUNICIPALITY_ID, parameters);

		// Verify: persons expose partyId, never the person number
		assertThat(result.calculations()).singleElement()
			.satisfies(calculation -> assertThat(calculation.getPersons()).singleElement()
				.satisfies(person -> assertThat(person.getPartyId()).isEqualTo(MEMBER_PARTY_ID)));
		assertThat(result.toString()).doesNotContain(MEMBER_PERSON_NUMBER);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(
			new AccessedObject(FAMILY_CARE, CALCULATION, "1", PARTY_ID, "42", null),
			new AccessedObject(FAMILY_CARE, PERSON, MEMBER_PARTY_ID, PARTY_ID, null, null)));
	}

	@Test
	void getPreviousCalculationTakesTheLatestPeriodBeforeTheMonth() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedCalculationDTO()
			.result(List.of(
				new PersonBasedCalculationDTO().id(1).serviceId(42).fromDate("2026-03-01").toDate("2026-03-31"),
				new PersonBasedCalculationDTO().id(2).serviceId(42).fromDate("2026-04-01").toDate("2026-04-30"),
				new PersonBasedCalculationDTO().id(3).serviceId(42).fromDate("2026-05-01").toDate("2026-05-31"))));

		// Act
		final var result = familyCareService.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));

		// Verify: the month itself is not before it; the 13 months up to the month are read
		assertThat(result).hasValueSatisfying(calculation -> assertThat(calculation.getId()).isEqualTo(2));
		verify(familyCareIntegrationMock).getCalculations(PERSON_NUMBER, LocalDate.of(2025, 4, 1), LocalDate.of(2026, 5, 1), 100, 1, null);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CALCULATION, "2", PARTY_ID, "42", null)));
	}

	@Test
	void getPreviousCalculationTakesTheFromDateWhenThereIsNoToDate() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedCalculationDTO()
			.result(List.of(
				new PersonBasedCalculationDTO().id(1).fromDate("2026-02-01"),
				new PersonBasedCalculationDTO().id(2).fromDate("2026-03-01"),
				new PersonBasedCalculationDTO().id(3).fromDate("2026-06-01"),
				new PersonBasedCalculationDTO().id(4))));

		// Act
		final var result = familyCareService.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));

		// Verify
		assertThat(result).hasValueSatisfying(calculation -> assertThat(calculation.getId()).isEqualTo(2));
	}

	@Test
	void getPreviousCalculationTakesTheFinalThenTheHighestIdOfTheSamePeriod() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedCalculationDTO()
			.result(List.of(
				new PersonBasedCalculationDTO().id(7).fromDate("2026-04-01")._final(true),
				new PersonBasedCalculationDTO().id(9).fromDate("2026-04-01")._final(false),
				new PersonBasedCalculationDTO().id(8).fromDate("2026-04-01")._final(true),
				new PersonBasedCalculationDTO().fromDate("2026-04-01"))));

		// Act
		final var result = familyCareService.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));

		// Verify
		assertThat(result).hasValueSatisfying(calculation -> assertThat(calculation.getId()).isEqualTo(8));
	}

	@Test
	void getPreviousCalculationIsEmptyWithoutAnEarlierCalculation() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getCalculations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedCalculationDTO()
			.result(List.of(new PersonBasedCalculationDTO().id(1).fromDate("2026-05-01").toDate("2026-05-31"))));

		// Act
		final var result = familyCareService.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));

		// Verify
		assertThat(result).isEmpty();
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void createCalculationBatchResolvesMemberPartyIds() {
		// Arrange
		final var request = CreateCalculationRequest.create()
			.withPartyId(PARTY_ID)
			.withNormId(3)
			.withCalculationDate(LocalDate.parse("2026-05-01"))
			.withCalculationFromDate(LocalDate.parse("2026-05-01"))
			.withCalculationToDate(LocalDate.parse("2026-05-31"))
			.withPersons(List.of(CalculationPersonRequest.create().withPartyId(MEMBER_PARTY_ID)));

		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(partyIntegrationMock.getPersonNumbers(MUNICIPALITY_ID, List.of(MEMBER_PARTY_ID))).thenReturn(Map.of(MEMBER_PARTY_ID, MEMBER_PERSON_NUMBER));
		when(familyCareIntegrationMock.createCalculation(any())).thenReturn(99);

		// Act
		final var result = familyCareService.createCalculation(MUNICIPALITY_ID, request);

		// Verify: applicant + member person numbers are forwarded, not partyIds
		final var captor = ArgumentCaptor.forClass(PostCalculationBodyRequest.class);
		verify(familyCareIntegrationMock).createCalculation(captor.capture());
		assertThat(captor.getValue().getPersonId()).isEqualTo(PERSON_NUMBER);
		assertThat(captor.getValue().getCalculationPersons().getFirst().getPersonId()).isEqualTo(MEMBER_PERSON_NUMBER);
		assertThat(result).isEqualTo(CreateResponse.create().withId(99));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, CALCULATION, "99", PARTY_ID, null, null));
	}

	@Test
	void addActualisationAttachmentDelegates() {
		// Arrange
		final var file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[] {
			1, 2, 3
		});

		givenTheActualisationsOfThePerson(12345);

		// Act
		familyCareService.addActualisationAttachment(MUNICIPALITY_ID, PARTY_ID, 12345, "type", "sender", "title", "senderName", file);

		// Verify
		verify(familyCareIntegrationMock).getActualisations(eq(PERSON_NUMBER), any(), any(), isNull(), eq(1), isNull());
		verify(familyCareIntegrationMock).addActualisationAttachment(12345, "type", "sender", "title", "senderName", file);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, new AccessedObject(FAMILY_CARE, ACTUALISATION, "12345", null, null, null));
	}

	@Test
	void addActualisationAttachmentToAnotherPersonsActualisationIsNotFound() {
		givenTheActualisationsOfThePerson(999);
		final var file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[] {
			1
		});

		assertThatThrownBy(() -> familyCareService.addActualisationAttachment(MUNICIPALITY_ID, PARTY_ID, 12345, "type", "sender", null, null, file))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(NOT_FOUND);
				assertThat(problem.getDetail()).isEqualTo("The actualisation is not one of the person's in Lifecare");
			});
		verify(familyCareIntegrationMock, never()).addActualisationAttachment(any(), any(), any(), any(), any(), any());
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getActualisationProposalDelegates() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(null);

		// Act
		final var result = familyCareService.getActualisationProposal(MUNICIPALITY_ID, PARTY_ID);

		// Verify
		assertThat(result).isNull();
		verify(familyCareIntegrationMock).getActualisationProposal(PERSON_NUMBER);
		verifyNoInteractions(accessLogServiceMock);
	}

	@Test
	void getActualisationProposalLogsAReadOfThePerson() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(new PersonBasedAktualiseringProposalDTO());

		// Act
		familyCareService.getActualisationProposal(MUNICIPALITY_ID, PARTY_ID);

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, ACTUALISATION_PROPOSAL)));
	}

	@Test
	void getPaymentsLogsEveryPayment() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getPayments(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedPaymentDTO()
			.result(List.of(new PersonBasedPaymentDTO().id(5).serviceId(42))));

		// Act
		familyCareService.getPayments(MUNICIPALITY_ID, createPeriodParameters());

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PAYMENT, "5", PARTY_ID, "42", null)));
	}

	@Test
	void getInvestigationsLogsEveryInvestigation() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getInvestigations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedInvestigationDTO()
			.result(List.of(new PersonBasedInvestigationDTO().id(6))));

		// Act
		familyCareService.getInvestigations(MUNICIPALITY_ID, createPeriodParameters());

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, INVESTIGATION, "6", PARTY_ID, null, null)));
	}

	@Test
	void getServicesLogsEveryService() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getServices(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedServiceDTO()
			.result(List.of(new PersonBasedServiceDTO().id(42))));

		// Act
		familyCareService.getServices(MUNICIPALITY_ID, createPeriodParameters());

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "42", PARTY_ID, "42", null)));
	}

	@Test
	void getExecutionsLogsEveryExecution() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getExecutions(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedExecutionDTO()
			.result(List.of(new PersonBasedExecutionDTO().id(8))));

		// Act
		familyCareService.getExecutions(MUNICIPALITY_ID, createPeriodParameters());

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, EXECUTION, "8", PARTY_ID, null, null)));
	}

	@Test
	void getResourceAllocationsLogsEveryResourceAllocation() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getResourceAllocations(any(), any(), any(), any(), anyInt(), any())).thenReturn(new ApiPaginationCompositePersonBasedResourceAllocationDTO()
			.result(List.of(new PersonBasedResourceAllocationDTO().id(9).serviceId(42))));

		// Act
		familyCareService.getResourceAllocations(MUNICIPALITY_ID, createPeriodParameters());

		// Verify
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, RESOURCE_ALLOCATION, "9", PARTY_ID, "42", null)));
	}

	private static PeriodParameters createPeriodParameters() {
		return PeriodParameters.create().withPartyId(PARTY_ID);
	}
}
