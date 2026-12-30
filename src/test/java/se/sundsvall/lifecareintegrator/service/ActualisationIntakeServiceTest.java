package se.sundsvall.lifecareintegrator.service;

import generated.se.sundsvall.familycare.ApiPaginationCompositePersonBasedServiceDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringProposalDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringsFromWhoDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringsInfoDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringsOrganizationDTO;
import generated.se.sundsvall.familycare.PersonBasedAktualiseringsReasonDTO;
import generated.se.sundsvall.familycare.PersonBasedServiceDTO;
import generated.se.sundsvall.familycare.PostAktualiseringsBodyRequest;
import generated.se.sundsvall.familycare.User;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationIntakeRequest;
import se.sundsvall.lifecareintegrator.integration.familycare.FamilyCareIntegration;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;

@ExtendWith(MockitoExtension.class)
class ActualisationIntakeServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_NUMBER = "199001011234";
	private static final LocalDate DATE = LocalDate.of(2026, 5, 1);
	private static final int ACTUALISATION_ID = 98765;

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private FamilyCareIntegration familyCareIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<PostAktualiseringsBodyRequest> bodyCaptor;

	@InjectMocks
	private ActualisationIntakeService actualisationIntakeService;

	@Test
	void createActualisationWithTheCaseworkerOfTheLatestOpenService() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getServices(PERSON_NUMBER, DATE.minusMonths(36), DATE, 100, 1, null)).thenReturn(new ApiPaginationCompositePersonBasedServiceDTO().result(List.of(
			service("2023-01-01", "2026-04-30", "Closed Caseworker"),
			service("2024-01-01", null, "Older Caseworker"),
			service("2025-01-01", "2026-05-01", " Bo Berg "))));
		when(familyCareIntegrationMock.getUsers(1000, 0, null, null)).thenReturn(List.of(
			new User().id("u-0").fullName("Bo Berg").disabled(true),
			new User().id("u-1").networkUserId("bober").fullName(" bo berg ")));
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(proposal());
		when(familyCareIntegrationMock.createActualisation(any())).thenReturn(ACTUALISATION_ID);

		// Act
		final var result = actualisationIntakeService.createActualisation(MUNICIPALITY_ID, intake());

		// Verify
		assertThat(result.getActualisationId()).isEqualTo(ACTUALISATION_ID);
		assertThat(result.getServiceId()).isNull();
		assertThat(result.getInvestigationId()).isNull();
		assertThat(result.getCaseworker().getId()).isEqualTo("u-1");
		assertThat(result.getCaseworker().getNetworkUserId()).isEqualTo("bober");

		verify(familyCareIntegrationMock).createActualisation(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().getPersonId()).isEqualTo(PERSON_NUMBER);
		assertThat(bodyCaptor.getValue().getCaseworkerId()).isEqualTo("u-1");
		assertThat(bodyCaptor.getValue().getType()).isEqualTo(2);
		assertThat(bodyCaptor.getValue().getReason()).isEqualTo(21);
		assertThat(bodyCaptor.getValue().getFromWho()).isEqualTo(31);
		assertThat(bodyCaptor.getValue().getOrganisationId()).isEqualTo(41);

		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, AccessedObjectMapper.toFamilyCareObject(ACTUALISATION, ACTUALISATION_ID, PARTY_ID, null));
		verifyNoMoreInteractions(partyIntegrationMock, accessLogServiceMock);
	}

	@Test
	void createActualisationWithoutOpenServiceReadsNoUsers() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getServices(PERSON_NUMBER, DATE.minusMonths(36), DATE, 100, 1, null))
			.thenReturn(new ApiPaginationCompositePersonBasedServiceDTO().result(List.of(service("2025-01-01", "2026-04-30", "Closed Caseworker"))));
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(proposal());
		when(familyCareIntegrationMock.createActualisation(any())).thenReturn(ACTUALISATION_ID);

		// Act
		final var result = actualisationIntakeService.createActualisation(MUNICIPALITY_ID, intake());

		// Verify
		assertThat(result.getCaseworker()).isNull();
		verify(familyCareIntegrationMock, never()).getUsers(any(), any(), any(), any());
		verify(familyCareIntegrationMock).createActualisation(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().getCaseworkerId()).isNull();
	}

	@Test
	void createActualisationWhenTheCaseworkerCannotBeFoundCreatesItWithoutOne() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getServices(PERSON_NUMBER, DATE.minusMonths(36), DATE, 100, 1, null)).thenThrow(Problem.valueOf(BAD_GATEWAY, "familycare error"));
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(proposal());
		when(familyCareIntegrationMock.createActualisation(any())).thenReturn(ACTUALISATION_ID);

		// Act
		final var result = actualisationIntakeService.createActualisation(MUNICIPALITY_ID, intake());

		// Verify
		assertThat(result.getActualisationId()).isEqualTo(ACTUALISATION_ID);
		assertThat(result.getCaseworker()).isNull();
	}

	@Test
	void createActualisationWithANameLifecareLacksCreatesNothing() {
		// Mock
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(familyCareIntegrationMock.getActualisationProposal(PERSON_NUMBER)).thenReturn(proposal());
		final var intake = intake().withTypeName("Okänd");

		// Act and verify
		assertThatThrownBy(() -> actualisationIntakeService.createActualisation(MUNICIPALITY_ID, intake))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> assertThat(problem.getStatus()).isEqualTo(UNPROCESSABLE_CONTENT));
		// The names are checked before the caseworker is looked up.
		verify(familyCareIntegrationMock, never()).getServices(any(), any(), any(), any(), anyInt(), any());
		verify(familyCareIntegrationMock, never()).getUsers(any(), any(), any(), any());
		verify(familyCareIntegrationMock, never()).createActualisation(any());
		verifyNoInteractions(accessLogServiceMock);
	}

	private static CreateActualisationIntakeRequest intake() {
		return CreateActualisationIntakeRequest.create()
			.withPartyId(PARTY_ID)
			.withDate(DATE)
			.withTypeName("EK Nyansökan Digital Ekonomiskt bistånd")
			.withReasonName("Ekonomiskt bistånd")
			.withFromWhoName("Den enskilde")
			.withOrganisationName("Ekonomiskt bistånd");
	}

	private static PersonBasedServiceDTO service(final String startDate, final String endDate, final String caseworker) {
		return new PersonBasedServiceDTO().startDate(startDate).endDate(endDate).caseworker(caseworker);
	}

	private static PersonBasedAktualiseringProposalDTO proposal() {
		return new PersonBasedAktualiseringProposalDTO()
			.actualisationTypes(List.of(new PersonBasedAktualiseringsInfoDTO()
				.id(2)
				.name("EK Nyansökan Digital Ekonomiskt bistånd")
				.reasons(List.of(new PersonBasedAktualiseringsReasonDTO().id(21).name("Ekonomiskt bistånd")))
				.fromWho(List.of(new PersonBasedAktualiseringsFromWhoDTO().id(31).name("Den enskilde")))))
			.organizations(List.of(new PersonBasedAktualiseringsOrganizationDTO().id(41).unitId("unit-41").name("Ekonomiskt bistånd")));
	}
}
