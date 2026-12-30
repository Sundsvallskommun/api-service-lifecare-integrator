package se.sundsvall.lifecareintegrator.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.Calculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculationsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogue;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogueEntry;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.service.FamilyCareService;
import se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final long SERVICE_ID = 24;
	private static final String LATEST_PATH = "/{municipalityId}/family-care/services/{serviceId}/norm-calculations";
	private static final String CATALOGUE_PATH = "/{municipalityId}/family-care/services/{serviceId}/norm-calculations/catalogue";
	private static final String NORM_CALCULATION_PATH = "/{municipalityId}/family-care/norm-calculations/{calculationId}";
	private static final NormCalculation CALCULATION = NormCalculation.create().withCalculationId(54321).withNormName("Riksnorm 2026");

	@MockitoBean
	private NormCalculationService normCalculationServiceMock;

	@MockitoBean
	private FamilyCareService familyCareServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(normCalculationServiceMock, familyCareServiceMock);
	}

	@Test
	void getPreviousCalculation() {
		// Mock
		final var previous = Calculation.create().withId(7).withNorm("Riksnorm 2026");
		when(familyCareServiceMock.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5))).thenReturn(Optional.of(previous));

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/persons/{partyId}/calculations/previous").queryParam("before", "2026-05")
				.build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(Calculation.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(previous);
		verify(familyCareServiceMock).getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));
	}

	@Test
	void getPreviousCalculationWhenThereIsNone() {
		// Mock
		when(familyCareServiceMock.getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5))).thenReturn(Optional.empty());

		// Call
		webTestClient.get()
			.uri(builder -> builder.path("/{municipalityId}/family-care/persons/{partyId}/calculations/previous").queryParam("before", "2026-05")
				.build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		// Verification
		verify(familyCareServiceMock).getPreviousCalculation(MUNICIPALITY_ID, PARTY_ID, YearMonth.of(2026, 5));
	}

	@Test
	void createNormCalculation() {
		// Parameter values
		final var request = CreateNormCalculationRequest.create()
			.withNormName("Riksnorm 2026")
			.withFromDate(LocalDate.parse("2026-09-01"))
			.withToDate(LocalDate.parse("2026-09-30"))
			.withMembers(List.of(NormCalculationMemberRequest.create().withPartyId(PARTY_ID).withApplicant(true)))
			.withIncomes(List.of(NormCalculationIncomeRequest.create().withTypeName("Lön efter skatt").withAmountApplicant(BigDecimal.valueOf(5000))))
			.withExpenses(List.of(NormCalculationExpenseRequest.create().withTypeName("Boendekostnad").withApprovedAmount(BigDecimal.valueOf(5500))))
			.withFinalize(true);

		// Mock
		when(normCalculationServiceMock.createCalculation(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(CALCULATION);

		// Call
		final var result = webTestClient.post()
			.uri(builder -> builder.path("/{municipalityId}/family-care/services/{serviceId}/norm-calculations").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID)))
			.bodyValue(request)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/" + MUNICIPALITY_ID + "/family-care/norm-calculations/54321")
			.expectBody(NormCalculation.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CALCULATION);
		verify(normCalculationServiceMock).createCalculation(MUNICIPALITY_ID, SERVICE_ID, request);
	}

	@Test
	void getLatestNormCalculations() {
		// Mock
		final var latest = LatestNormCalculationsResponse.create().withCalculations(List.of(LatestNormCalculation.create().withCalculationId(30).withFinalized(true)));
		when(normCalculationServiceMock.getLatestCalculations(MUNICIPALITY_ID, 42)).thenReturn(latest);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(LATEST_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 42)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(LatestNormCalculationsResponse.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(latest);
		verify(normCalculationServiceMock).getLatestCalculations(MUNICIPALITY_ID, 42);
	}

	@Test
	void getNormCalculationCatalogue() {
		// Mock
		final var catalogue = NormCalculationCatalogue.create().withNorms(List.of(NormCalculationCatalogueEntry.create().withId(1).withName("Riksnorm 2026")));
		when(normCalculationServiceMock.getCatalogue(MUNICIPALITY_ID, 42)).thenReturn(catalogue);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(CATALOGUE_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 42)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(NormCalculationCatalogue.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(catalogue);
		verify(normCalculationServiceMock).getCatalogue(MUNICIPALITY_ID, 42);
	}

	@Test
	void getNormCalculation() {
		// Mock
		when(normCalculationServiceMock.getCalculation(MUNICIPALITY_ID, 54321)).thenReturn(CALCULATION);

		// Call
		final var result = webTestClient.get()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 54321)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(NormCalculation.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CALCULATION);
		verify(normCalculationServiceMock).getCalculation(MUNICIPALITY_ID, 54321);
	}

	@Test
	void deleteNormCalculation() {
		webTestClient.delete()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 54321)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isNoContent()
			.expectBody().isEmpty();

		verify(normCalculationServiceMock).deleteCalculation(MUNICIPALITY_ID, 54321);
	}

	@Test
	void changeNormCalculation() {
		// Parameter values
		final var change = NormCalculationChange.create()
			.withIncome(NormCalculationIncomeChange.create().withAction("change").withRowId("1").withAmountApplicant(BigDecimal.valueOf(6000)).withApplicantDate(LocalDate.parse("2026-09-02")))
			.withFinalize(false);

		// Mock
		when(normCalculationServiceMock.changeCalculation(MUNICIPALITY_ID, 54321, change)).thenReturn(CALCULATION);

		// Call
		final var result = webTestClient.patch()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 54321)))
			.bodyValue(change)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(NormCalculation.class)
			.returnResult()
			.getResponseBody();

		// Verification
		assertThat(result).isEqualTo(CALCULATION);
		verify(normCalculationServiceMock).changeCalculation(MUNICIPALITY_ID, 54321, change);
	}
}
