package se.sundsvall.lifecareintegrator.api;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.problem.violations.Violation;
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationIntakeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationRequest;
import se.sundsvall.lifecareintegrator.service.ActualisationIntakeService;
import se.sundsvall.lifecareintegrator.service.FamilyCareService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class ActualisationResourceFailureTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String INVALID_MUNICIPALITY_ID = "bad-municipality-id";
	private static final String INVALID_UUID = "not-a-valid-uuid";
	private static final String PATH = "/{municipalityId}/actualisations";

	@MockitoBean
	private FamilyCareService familyCareServiceMock;

	@MockitoBean
	private ActualisationIntakeService actualisationIntakeServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@Test
	void getActualisationsWithInvalidMunicipalityId() {
		final var response = webTestClient.get()
			.uri(builder -> builder.path(PATH).queryParam("partyId", PARTY_ID).build(Map.of("municipalityId", INVALID_MUNICIPALITY_ID)))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getTitle()).isEqualTo("Constraint Violation");
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.containsExactly(tuple("getActualisations.municipalityId", "not a valid municipality ID"));

		verifyNoInteractions(familyCareServiceMock);
	}

	@Test
	void createActualisationWithMissingRequiredFields() {
		// Missing required date and typeId
		final var request = CreateActualisationRequest.create().withPartyId(PARTY_ID);

		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.bodyValue(request)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isBadRequest()
			.expectBody(ConstraintViolationProblem.class)
			.returnResult()
			.getResponseBody();

		assertThat(response).isNotNull();
		assertThat(response.getStatus()).isEqualTo(BAD_REQUEST);
		assertThat(response.getViolations())
			.extracting(Violation::field, Violation::message)
			.contains(tuple("date", "must not be null"), tuple("typeId", "must not be null"));

		verifyNoInteractions(familyCareServiceMock);
	}

	@Test
	void createActualisationWithInvalidPartyId() {
		final var request = CreateActualisationRequest.create()
			.withPartyId(INVALID_UUID)
			.withDate(LocalDate.parse("2026-05-01"))
			.withTypeId(1);

		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH).build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.bodyValue(request)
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
			.contains(tuple("partyId", "not a valid UUID"));

		verifyNoInteractions(familyCareServiceMock);
	}

	@Test
	void createActualisationIntakeWithMissingRequiredFields() {
		final var request = CreateActualisationIntakeRequest.create()
			.withPartyId(PARTY_ID)
			.withTypeName(" ");

		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH + "/intake").build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.bodyValue(request)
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
				tuple("date", "must not be null"),
				tuple("typeName", "must not be blank"),
				tuple("reasonName", "must not be blank"),
				tuple("fromWhoName", "must not be blank"),
				tuple("organisationName", "must not be blank"));

		verifyNoInteractions(actualisationIntakeServiceMock);
	}

	@Test
	void createActualisationIntakeWithInvalidPartyId() {
		final var request = CreateActualisationIntakeRequest.create()
			.withPartyId(INVALID_UUID)
			.withDate(LocalDate.parse("2026-05-01"))
			.withTypeName("EK Nyansökan Digital Ekonomiskt bistånd")
			.withReasonName("Ekonomiskt bistånd")
			.withFromWhoName("Den enskilde")
			.withOrganisationName("Ekonomiskt bistånd");

		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH + "/intake").build(Map.of("municipalityId", MUNICIPALITY_ID)))
			.bodyValue(request)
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
			.containsExactly(tuple("partyId", "not a valid UUID"));

		verifyNoInteractions(actualisationIntakeServiceMock);
	}

	@Test
	void addActualisationAttachmentWithInvalidPartyId() {
		final var body = new MultipartBodyBuilder();
		body.part("file", "%PDF-1.4".getBytes()).filename("document.pdf");
		body.part("partyId", "not-a-valid-uuid");
		body.part("documentType", "DOC_TYPE");
		body.part("senderType", "SENDER_TYPE");

		final var response = webTestClient.post()
			.uri(builder -> builder.path(PATH + "/{actualisationId}/attachments").build(Map.of("municipalityId", MUNICIPALITY_ID, "actualisationId", 12345)))
			.contentType(MULTIPART_FORM_DATA)
			.bodyValue(body.build())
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
			.containsExactly(tuple("addActualisationAttachment.partyId", "not a valid UUID"));

		verifyNoInteractions(familyCareServiceMock);
	}
}
