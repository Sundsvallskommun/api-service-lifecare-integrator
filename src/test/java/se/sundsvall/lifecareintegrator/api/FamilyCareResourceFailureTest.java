package se.sundsvall.lifecareintegrator.api;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationExpenseRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationHeaderChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationIncomeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberChange;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMemberRequest;
import se.sundsvall.lifecareintegrator.service.FamilyCareService;
import se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String LATEST_PATH = "/{municipalityId}/family-care/services/{serviceId}/norm-calculations";
	private static final String CATALOGUE_PATH = "/{municipalityId}/family-care/services/{serviceId}/norm-calculations/catalogue";
	private static final String NORM_CALCULATION_PATH = "/{municipalityId}/family-care/norm-calculations/{calculationId}";
	private static final String PREVIOUS_CALCULATION_PATH = "/{municipalityId}/family-care/persons/{partyId}/calculations/previous";

	@MockitoBean
	private NormCalculationService normCalculationServiceMock;

	@MockitoBean
	private FamilyCareService familyCareServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(normCalculationServiceMock, familyCareServiceMock);
	}

	private ConstraintViolationProblem post(final String path, final Map<String, Object> variables, final Object body) {
		return webTestClient.post()
			.uri(builder -> builder.path(path).build(variables))
			.bodyValue(body)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();
	}

	@Test
	void createNormCalculationWithMissingRequiredFields() {
		final var response = post("/{municipalityId}/family-care/services/{serviceId}/norm-calculations", Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24),
			CreateNormCalculationRequest.create().withHouseholdSize(0));

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("fromDate", "must not be null"),
				tuple("toDate", "must not be null"),
				tuple("householdSize", "must be greater than 0"),
				tuple("members", "must not be empty"));
	}

	@Test
	void createNormCalculationWithInvalidRows() {
		final var request = CreateNormCalculationRequest.create()
			.withFromDate(LocalDate.parse("2026-09-01"))
			.withToDate(LocalDate.parse("2026-09-30"))
			.withMembers(List.of(NormCalculationMemberRequest.create().withPartyId("not-a-uuid").withDays(0)))
			.withIncomes(List.of(NormCalculationIncomeRequest.create().withAmountApplicant(BigDecimal.ONE)))
			.withSpecialExpenses(List.of(NormCalculationExpenseRequest.create().withTypeName(" ")));

		final var response = post("/{municipalityId}/family-care/services/{serviceId}/norm-calculations", Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24), request);

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("members[0].partyId", "not a valid UUID"),
				tuple("members[0].days", "must be greater than 0"),
				tuple("incomes[0].typeName", "must not be blank"),
				tuple("specialExpenses[0].typeName", "must not be blank"));
	}

	@Test
	void changeNormCalculationWithInvalidRows() {
		final var change = NormCalculationChange.create()
			.withHeader(NormCalculationHeaderChange.create().withHouseholdSize(0))
			.withIncome(NormCalculationIncomeChange.create().withAction("delete").withNote("x".repeat(81)))
			.withExpense(NormCalculationExpenseChange.create().withNote("x".repeat(81)))
			.withMember(NormCalculationMemberChange.create().withDays(-1));

		final var response = webTestClient.patch()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 54321)))
			.bodyValue(change)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("header.householdSize", "must be greater than 0"),
				tuple("income.action", "must be add, change or remove"),
				tuple("income.note", "size must be between 0 and 80"),
				tuple("expense.action", "must not be blank"),
				tuple("expense.note", "size must be between 0 and 80"),
				tuple("member.rowId", "must not be blank"),
				tuple("member.days", "must be greater than or equal to 0"));
	}

	@Test
	void getLatestNormCalculationsWithInvalidServiceId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(LATEST_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getLatestNormCalculations.serviceId", "must be greater than 0"));
	}

	@Test
	void getNormCalculationCatalogueWithInvalidServiceId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(CATALOGUE_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getNormCalculationCatalogue.serviceId", "must be greater than 0"));
	}

	@Test
	void getNormCalculationWithInvalidId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getNormCalculation.calculationId", "must be greater than 0"));
	}

	@Test
	void deleteNormCalculationWithInvalidId() {
		final var response = webTestClient.delete()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 0)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("deleteNormCalculation.calculationId", "must be greater than 0"));
	}

	@Test
	void changeNormCalculationWithoutBody() {
		final var response = webTestClient.patch()
			.uri(builder -> builder.path(NORM_CALCULATION_PATH).build(Map.of("municipalityId", MUNICIPALITY_ID, "calculationId", 54321)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.contentType(APPLICATION_JSON)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
	}

	@Test
	void getPreviousCalculationWithInvalidPartyId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PREVIOUS_CALCULATION_PATH).queryParam("before", "2026-05").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", "not-a-uuid")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getPreviousCalculation.partyId", "not a valid UUID"));
	}

	@Test
	void getPreviousCalculationWithoutMonth() {
		assertThat(getPreviousCalculation(null).getStatus()).isEqualTo(BAD_REQUEST);
	}

	@Test
	void getPreviousCalculationWithMalformedMonth() {
		assertThat(getPreviousCalculation("2026-5-01").getStatus()).isEqualTo(BAD_REQUEST);
	}

	private Problem getPreviousCalculation(final String before) {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PREVIOUS_CALCULATION_PATH).queryParamIfPresent("before", Optional.ofNullable(before))
				.build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", "81471222-5798-11e9-ae24-57fa13b361e1")))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();
		assertThat(response).isNotNull();
		return response;
	}
}
