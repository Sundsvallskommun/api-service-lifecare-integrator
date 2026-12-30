package se.sundsvall.lifecareintegrator.api;

import java.util.Map;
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
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareRecordResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_PATH = "/{municipalityId}/family-care/persons/{partyId}";
	private static final String SERVICE_PATH = "/{municipalityId}/family-care/services/{serviceId}";

	@MockitoBean
	private FamilyCareRecordService recordServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoCalls() {
		verifyNoInteractions(recordServiceMock);
	}

	@Test
	void getRecordsWithoutAreas() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH + "/records").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(Problem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
	}

	@Test
	void getRecordsWithEmptyAreasAndInvalidPartyId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH + "/records").queryParam("areas", "").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", "not-a-uuid")))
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
				tuple("getRecords.areas", "must not be empty"),
				tuple("getRecords.partyId", "not a valid UUID"));
	}

	@Test
	void getJournalNoteWithInvalidId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH + "/journal-notes/{id}").queryParam("areas", "EK").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID,
				"id", 0)))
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
			.containsExactly(tuple("getJournalNote.id", "must be greater than 0"));
	}

	@Test
	void getAttachedFileWithInvalidIdPartyIdAndAreas() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH + "/documents/{id}/file").queryParam("areas", "").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", "not-a-uuid",
				"id", 0)))
			.accept(APPLICATION_PDF, APPLICATION_PROBLEM_JSON)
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
				tuple("getAttachedFile.areas", "must not be empty"),
				tuple("getAttachedFile.partyId", "not a valid UUID"),
				tuple("getAttachedFile.id", "must be greater than 0"));
	}

	@Test
	void getDocumentTypesWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(SERVICE_PATH + "/document-types").build(Map.of("municipalityId", "666", "serviceId", 24)))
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
			.containsExactly(tuple("getDocumentTypes.municipalityId", "not a valid municipality ID"));
	}

	@Test
	void createJournalNoteWithEmptyRequest() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/journal-notes").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(CreateJournalNoteRequest.create())
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("noteTypeCode", "must not be null"),
				tuple("content", "must not be blank"));
	}

	@Test
	void createJournalNoteWithTooLongTextsAndInvalidTime() {
		final var request = Map.of("noteTypeCode", 1, "content", "a".repeat(1048577), "title", "a".repeat(256), "occurenceTime", "1150");

		final var response = webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/journal-notes").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("content", "size must be between 0 and 1048576"),
				tuple("title", "size must be between 0 and 255"),
				tuple("occurenceTime", "must be HH:mm"));
	}

	@Test
	void createDocumentWithEmptyRequest() {
		final var response = webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/documents").build(Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", 24)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(CreateDocumentRequest.create())
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("documentTypeCode", "must not be null"),
				tuple("content", "must not be blank"));
	}

	@Test
	void changeDocumentWithEmptyRequest() {
		final var response = webTestClient.put()
			.uri(builder -> builder.path(PERSON_PATH + "/documents/{id}").queryParam("areas", "EK").build(Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID,
				"id", 3)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(ChangeRecordRequest.create().withTime("9:02"))
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactlyInAnyOrder(
				tuple("content", "must not be null"),
				tuple("time", "must be HH:mm"));
	}
}
