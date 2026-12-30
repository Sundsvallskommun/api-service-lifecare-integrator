package se.sundsvall.lifecareintegrator.api;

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
import se.sundsvall.lifecareintegrator.Application;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentType;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteType;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordBody;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContentsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordSummary;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordsResponse;
import se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.JWT;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.SENT_BY;
import static se.sundsvall.lifecareintegrator.api.CallerHeaders.X_SENT_BY;
import static se.sundsvall.lifecareintegrator.configuration.CallerInterceptor.JWT_ASSERTION_HEADER;

@SpringBootTest(classes = Application.class, webEnvironment = RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("junit")
class FamilyCareRecordResourceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final long SERVICE_ID = 24;
	private static final long ID = 27;
	private static final List<String> AREAS = List.of("EK", "Vux");
	private static final String PERSON_PATH = "/{municipalityId}/family-care/persons/{partyId}";
	private static final String SERVICE_PATH = "/{municipalityId}/family-care/services/{serviceId}";
	private static final Map<String, Object> PERSON = Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID);
	private static final Map<String, Object> PERSON_RECORD = Map.of("municipalityId", MUNICIPALITY_ID, "partyId", PARTY_ID, "id", ID);
	private static final Map<String, Object> SERVICE = Map.of("municipalityId", MUNICIPALITY_ID, "serviceId", SERVICE_ID);
	private static final RecordContent CONTENT = RecordContent.create().withId(27).withTitle("Journalanteckning").withContent("<p>Hej</p>").withOccurenceDate("2026-09-23")
		.withTime("09:02").withEditable(true);
	private static final ChangeRecordRequest CHANGE = ChangeRecordRequest.create().withContent("<p>Hej</p>").withOccurenceDate(LocalDate.parse("2026-09-23"))
		.withTime("09:02").withWriteProtected(true);

	@MockitoBean
	private FamilyCareRecordService recordServiceMock;

	@Autowired
	private WebTestClient webTestClient;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(recordServiceMock);
	}

	private <T> T get(final String path, final Map<String, Object> variables, final Class<T> type) {
		return webTestClient.get()
			.uri(builder -> builder.path(path).queryParam("areas", "EK", "Vux").build(variables))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectBody(type)
			.returnResult()
			.getResponseBody();
	}

	@Test
	void getRecords() {
		final var records = RecordsResponse.create()
			.withJournalNotes(List.of(RecordSummary.create().withId(1).withTitle("Journalanteckning").withWriteProtected(true)))
			.withDocuments(List.of(RecordSummary.create().withId(3).withDocumentKind("Regular")));
		when(recordServiceMock.getRecords(MUNICIPALITY_ID, PARTY_ID, AREAS)).thenReturn(records);

		assertThat(get(PERSON_PATH + "/records", PERSON, RecordsResponse.class)).isEqualTo(records);

		verify(recordServiceMock).getRecords(MUNICIPALITY_ID, PARTY_ID, AREAS);
	}

	@Test
	void getJournalNoteContents() {
		final var contents = RecordContentsResponse.create().withContents(List.of(RecordBody.create().withId(1).withContent("<p>Hej</p>"), RecordBody.create().withId(7)));
		when(recordServiceMock.getJournalNoteContents(MUNICIPALITY_ID, PARTY_ID, AREAS)).thenReturn(contents);

		assertThat(get(PERSON_PATH + "/journal-notes/contents", PERSON, RecordContentsResponse.class)).isEqualTo(contents);

		verify(recordServiceMock).getJournalNoteContents(MUNICIPALITY_ID, PARTY_ID, AREAS);
	}

	@Test
	void getDocumentContents() {
		final var contents = RecordContentsResponse.create().withContents(List.of(RecordBody.create().withId(3).withContent("<p>Brev</p>")));
		when(recordServiceMock.getDocumentContents(MUNICIPALITY_ID, PARTY_ID, AREAS)).thenReturn(contents);

		assertThat(get(PERSON_PATH + "/documents/contents", PERSON, RecordContentsResponse.class)).isEqualTo(contents);

		verify(recordServiceMock).getDocumentContents(MUNICIPALITY_ID, PARTY_ID, AREAS);
	}

	@Test
	void getJournalNote() {
		when(recordServiceMock.getJournalNote(MUNICIPALITY_ID, PARTY_ID, ID, AREAS)).thenReturn(CONTENT);

		assertThat(get(PERSON_PATH + "/journal-notes/{id}", PERSON_RECORD, RecordContent.class)).isEqualTo(CONTENT);

		verify(recordServiceMock).getJournalNote(MUNICIPALITY_ID, PARTY_ID, ID, AREAS);
	}

	@Test
	void getDocument() {
		when(recordServiceMock.getDocument(MUNICIPALITY_ID, PARTY_ID, ID, AREAS)).thenReturn(CONTENT);

		assertThat(get(PERSON_PATH + "/documents/{id}", PERSON_RECORD, RecordContent.class)).isEqualTo(CONTENT);

		verify(recordServiceMock).getDocument(MUNICIPALITY_ID, PARTY_ID, ID, AREAS);
	}

	@Test
	void getAttachedFile() {
		final var pdf = "%PDF-1.4".getBytes(UTF_8);
		when(recordServiceMock.getAttachedFile(MUNICIPALITY_ID, PARTY_ID, ID, AREAS)).thenReturn(pdf);

		final var result = webTestClient.get()
			.uri(builder -> builder.path(PERSON_PATH + "/documents/{id}/file").queryParam("areas", "EK", "Vux").build(PERSON_RECORD))
			.accept(APPLICATION_PDF)
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.exchange()
			.expectStatus().isOk()
			.expectHeader().contentType(APPLICATION_PDF)
			.expectBody(byte[].class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(pdf);
		verify(recordServiceMock).getAttachedFile(MUNICIPALITY_ID, PARTY_ID, ID, AREAS);
	}

	@Test
	void changeJournalNote() {
		when(recordServiceMock.changeJournalNote(MUNICIPALITY_ID, PARTY_ID, ID, AREAS, CHANGE)).thenReturn(CONTENT);

		final var result = webTestClient.put()
			.uri(builder -> builder.path(PERSON_PATH + "/journal-notes/{id}").queryParam("areas", "EK,Vux").build(PERSON_RECORD))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(CHANGE)
			.exchange()
			.expectStatus().isOk()
			.expectBody(RecordContent.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(CONTENT);
		verify(recordServiceMock).changeJournalNote(MUNICIPALITY_ID, PARTY_ID, ID, AREAS, CHANGE);
	}

	@Test
	void changeDocument() {
		when(recordServiceMock.changeDocument(MUNICIPALITY_ID, PARTY_ID, ID, AREAS, CHANGE)).thenReturn(CONTENT);

		final var result = webTestClient.put()
			.uri(builder -> builder.path(PERSON_PATH + "/documents/{id}").queryParam("areas", "EK", "Vux").build(PERSON_RECORD))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(CHANGE)
			.exchange()
			.expectStatus().isOk()
			.expectBody(RecordContent.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(CONTENT);
		verify(recordServiceMock).changeDocument(MUNICIPALITY_ID, PARTY_ID, ID, AREAS, CHANGE);
	}

	@Test
	void getJournalNoteTypes() {
		final var types = JournalNoteTypesResponse.create().withNoteTypes(List.of(JournalNoteType.create().withCode(1).withName("Journalanteckning").withProtectedByDefault(false)));
		when(recordServiceMock.getJournalNoteTypes(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(types);

		assertThat(get(SERVICE_PATH + "/journal-note-types", SERVICE, JournalNoteTypesResponse.class)).isEqualTo(types);

		verify(recordServiceMock).getJournalNoteTypes(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void getDocumentTypes() {
		final var types = DocumentTypesResponse.create().withDocumentTypes(List.of(DocumentType.create().withCode(13).withName("BE Brev").withCanChangeOccurenceDate(true)
			.withProtectedByDefault(false)));
		when(recordServiceMock.getDocumentTypes(MUNICIPALITY_ID, SERVICE_ID)).thenReturn(types);

		assertThat(get(SERVICE_PATH + "/document-types", SERVICE, DocumentTypesResponse.class)).isEqualTo(types);

		verify(recordServiceMock).getDocumentTypes(MUNICIPALITY_ID, SERVICE_ID);
	}

	@Test
	void createJournalNote() {
		final var request = CreateJournalNoteRequest.create().withNoteTypeCode(1).withContent("<p>Hej</p>").withTitle("Telefonsamtal").withWriteProtected(false)
			.withOccurenceDate(LocalDate.parse("2026-09-23")).withOccurenceTime("11:50");
		when(recordServiceMock.createJournalNote(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(Optional.of(CreateResponse.create().withId(27)));

		final var result = webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/journal-notes").build(SERVICE))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/journal-notes")
			.expectBody(CreateResponse.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(CreateResponse.create().withId(27));
		verify(recordServiceMock).createJournalNote(MUNICIPALITY_ID, SERVICE_ID, request);
	}

	@Test
	void createDocumentAnsweredWithoutAnId() {
		final var request = CreateDocumentRequest.create().withDocumentTypeCode(13).withContent("<p>Hej</p>");
		when(recordServiceMock.createDocument(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(Optional.empty());

		webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/documents").build(SERVICE))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/documents")
			.expectBody().isEmpty();

		verify(recordServiceMock).createDocument(MUNICIPALITY_ID, SERVICE_ID, request);
	}

	@Test
	void createDocument() {
		final var request = CreateDocumentRequest.create().withDocumentTypeCode(13).withContent("<p>Hej</p>").withTitle("Brev").withWriteProtected(true)
			.withOccurenceDate(LocalDate.parse("2026-09-23"));
		when(recordServiceMock.createDocument(MUNICIPALITY_ID, SERVICE_ID, request)).thenReturn(Optional.of(CreateResponse.create().withId(28)));

		final var result = webTestClient.post()
			.uri(builder -> builder.path(SERVICE_PATH + "/documents").build(SERVICE))
			.header(JWT_ASSERTION_HEADER, JWT)
			.header(X_SENT_BY, SENT_BY)
			.bodyValue(request)
			.exchange()
			.expectStatus().isCreated()
			.expectHeader().location("/2281/family-care/services/24/documents")
			.expectBody(CreateResponse.class)
			.returnResult()
			.getResponseBody();

		assertThat(result).isEqualTo(CreateResponse.create().withId(28));
		verify(recordServiceMock).createDocument(MUNICIPALITY_ID, SERVICE_ID, request);
	}
}
