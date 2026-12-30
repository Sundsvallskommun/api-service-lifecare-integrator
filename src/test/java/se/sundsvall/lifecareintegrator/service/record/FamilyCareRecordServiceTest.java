package se.sundsvall.lifecareintegrator.service.record;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentType;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteType;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordBody;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordSummary;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecordList;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ATTACHMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DOCUMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.JOURNAL_NOTE_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NOT_EDITABLE;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NOT_THE_PERSONS_DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NOT_THE_PERSONS_FILE;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NOT_THE_PERSONS_JOURNAL_NOTE;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NO_DOCUMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NO_NOTE_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.NO_RECORD;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.UNKNOWN_DOCUMENT_TYPE;
import static se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService.UNKNOWN_NOTE_TYPE;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.CREATED;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.FOR_EDIT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.LIST;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.PROPOSED_NOTE;
import static se.sundsvall.lifecareintegrator.service.record.RecordFixtures.read;

@ExtendWith(MockitoExtension.class)
class FamilyCareRecordServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String PERSON_NUMBER = "199001122390";
	private static final long SERVICE_ID = 2;
	private static final List<String> EK = List.of("EK");

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private PartyIntegration partyIntegrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@Captor
	private ArgumentCaptor<LifecareRecord> bodyCaptor;

	private FamilyCareRecordService service;

	@BeforeEach
	void setUp() {
		service = new FamilyCareRecordService(integrationMock, partyIntegrationMock, accessLogServiceMock);
	}

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(integrationMock, partyIntegrationMock, accessLogServiceMock);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	private static AccessedObject personsDocumentObject(final String id, final String serviceId) {
		return new AccessedObject(FAMILY_CARE, DOCUMENT, id, PARTY_ID, serviceId, null);
	}

	private static AccessedObject documentObject(final String id, final String serviceId) {
		return new AccessedObject(FAMILY_CARE, DOCUMENT, id, null, serviceId, null);
	}

	private static LifecareRecord content(final String content) {
		return new LifecareRecord(null, null, content, null, null, null, null, null, null, null, null, null, null);
	}

	private void givenList() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(integrationMock.getRecordsForPerson(PERSON_NUMBER)).thenReturn(Optional.of(read(LIST, LifecareRecordList.class)));
	}

	private void verifyList() {
		verify(partyIntegrationMock).getPersonNumber(MUNICIPALITY_ID, PARTY_ID);
		verify(integrationMock).getRecordsForPerson(PERSON_NUMBER);
	}

	@Test
	void getRecordsSplitsThePersonsRowsInTheAreas() {
		givenList();

		final var response = service.getRecords(MUNICIPALITY_ID, PARTY_ID, EK);

		assertThat(response.getJournalNotes()).extracting(RecordSummary::getId).containsExactly(1, 6, 7, 9);
		assertThat(response.getDocuments()).extracting(RecordSummary::getId).containsExactly(2, 3, 4, 10);
		verifyList();
	}

	@Test
	void getRecordsOfAPersonLifecareAnswersNothingFor() {
		when(partyIntegrationMock.getPersonNumber(MUNICIPALITY_ID, PARTY_ID)).thenReturn(PERSON_NUMBER);
		when(integrationMock.getRecordsForPerson(PERSON_NUMBER)).thenReturn(Optional.empty());

		final var response = service.getRecords(MUNICIPALITY_ID, PARTY_ID, EK);

		assertThat(response.getJournalNotes()).isEmpty();
		assertThat(response.getDocuments()).isEmpty();
		verifyList();
	}

	@Test
	void getRecordsOfAnotherArea() {
		givenList();

		final var response = service.getRecords(MUNICIPALITY_ID, PARTY_ID, List.of("Vux"));

		assertThat(response.getJournalNotes()).isEmpty();
		assertThat(response.getDocuments()).extracting(RecordSummary::getId).containsExactly(5);
		verifyList();
	}

	@Test
	void getJournalNoteContentsReadsEachToShowAndLeavesOutWhatLifecareRefuses() {
		givenList();
		when(integrationMock.getJournalNoteToShow(1)).thenReturn(Optional.of(content("<p>Hej</p>")));
		when(integrationMock.getJournalNoteToShow(7)).thenThrow(Problem.valueOf(BAD_GATEWAY, "Lifecare answered 500"));

		final var response = service.getJournalNoteContents(MUNICIPALITY_ID, PARTY_ID, EK);

		assertThat(response.getContents()).containsExactly(
			RecordBody.create().withId(1).withContent("<p>Hej</p>"),
			RecordBody.create().withId(6),
			RecordBody.create().withId(7),
			RecordBody.create().withId(9));
		verifyList();
		verify(integrationMock).getJournalNoteToShow(1);
		verify(integrationMock).getJournalNoteToShow(6);
		verify(integrationMock).getJournalNoteToShow(7);
		verify(integrationMock).getJournalNoteToShow(9);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(personsDocumentObject("1", "1")));
	}

	@Test
	void getJournalNoteContentsOfAnEmptyNoteAndAnEmptyAnswer() {
		givenList();
		when(integrationMock.getJournalNoteToShow(1)).thenReturn(Optional.of(content(null)));
		when(integrationMock.getJournalNoteToShow(7)).thenReturn(Optional.empty());

		final var response = service.getJournalNoteContents(MUNICIPALITY_ID, PARTY_ID, EK);

		assertThat(response.getContents()).containsExactly(
			RecordBody.create().withId(1).withContent(""),
			RecordBody.create().withId(6),
			RecordBody.create().withId(7),
			RecordBody.create().withId(9));
		verifyList();
		verify(integrationMock).getJournalNoteToShow(1);
		verify(integrationMock).getJournalNoteToShow(6);
		verify(integrationMock).getJournalNoteToShow(7);
		verify(integrationMock).getJournalNoteToShow(9);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(personsDocumentObject("1", "1")));
	}

	@Test
	void getDocumentContentsSkipsFormsAndPdfs() {
		givenList();
		when(integrationMock.getDocumentToShow(3)).thenReturn(Optional.of(content("<p>Brev</p>")));

		final var response = service.getDocumentContents(MUNICIPALITY_ID, PARTY_ID, EK);

		assertThat(response.getContents()).containsExactly(RecordBody.create().withId(3).withContent("<p>Brev</p>"), RecordBody.create().withId(10));
		verifyList();
		verify(integrationMock).getDocumentToShow(3);
		verify(integrationMock).getDocumentToShow(10);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(personsDocumentObject("3", null)));
	}

	@Test
	void getJournalNoteReadsItAsItsEditorOpensIt() {
		givenList();
		when(integrationMock.getJournalNoteToEdit(7)).thenReturn(Optional.of(read(FOR_EDIT, LifecareRecord.class)));

		final var content = service.getJournalNote(MUNICIPALITY_ID, PARTY_ID, 7, EK);

		assertThat(content).isEqualTo(RecordContent.create().withId(7).withTitle("Anteckning").withContent("<p>old</p>").withOccurenceDate("2026-09-01").withTime("08:00")
			.withEditable(true));
		verifyList();
		verify(integrationMock).getJournalNoteToEdit(7);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(personsDocumentObject("7", "2")));
	}

	@Test
	void getDocumentReadsItAsItsEditorOpensIt() {
		givenList();
		when(integrationMock.getDocumentToEdit(3)).thenReturn(Optional.of(read(FOR_EDIT, LifecareRecord.class, json -> json.put("documentId", 3))));

		assertThat(service.getDocument(MUNICIPALITY_ID, PARTY_ID, 3, EK).getId()).isEqualTo(3);

		verifyList();
		verify(integrationMock).getDocumentToEdit(3);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(personsDocumentObject("3", null)));
	}

	@Test
	void getAttachedFileReadsTheFileOfOneOfThePersonsPdfRows() {
		final var pdf = "%PDF-1.4".getBytes(UTF_8);
		givenList();
		when(integrationMock.getAttachedPdf(2)).thenReturn(pdf);

		assertThat(service.getAttachedFile(MUNICIPALITY_ID, PARTY_ID, 2, EK)).isEqualTo(pdf);

		verifyList();
		verify(integrationMock).getAttachedPdf(2);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, ATTACHMENT, "2", PARTY_ID, null, null)));
	}

	@ParameterizedTest
	@ValueSource(longs = {
		1, 3, 4, 5, 99
	})
	void getAttachedFileRefusesWhatIsNotOneOfThePersonsPdfRowsInTheAreas(final long id) {
		givenList();

		assertProblem(catchThrowable(() -> service.getAttachedFile(MUNICIPALITY_ID, PARTY_ID, id, EK)), NOT_FOUND, NOT_THE_PERSONS_FILE);

		verifyList();
	}

	@ParameterizedTest
	@ValueSource(longs = {
		3, 5, 11, 99
	})
	void getJournalNoteRefusesWhatIsNotOneOfThePersonsNotesInTheAreas(final long id) {
		givenList();

		assertProblem(catchThrowable(() -> service.getJournalNote(MUNICIPALITY_ID, PARTY_ID, id, EK)), NOT_FOUND, NOT_THE_PERSONS_JOURNAL_NOTE);

		verifyList();
	}

	@Test
	void getDocumentRefusesAJournalNote() {
		givenList();

		assertProblem(catchThrowable(() -> service.getDocument(MUNICIPALITY_ID, PARTY_ID, 7, EK)), NOT_FOUND, NOT_THE_PERSONS_DOCUMENT);

		verifyList();
	}

	@Test
	void getJournalNoteAnsweredWithoutTheRecord() {
		givenList();
		when(integrationMock.getJournalNoteToEdit(7)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getJournalNote(MUNICIPALITY_ID, PARTY_ID, 7, EK)), BAD_GATEWAY, NO_RECORD.formatted(7));

		verifyList();
		verify(integrationMock).getJournalNoteToEdit(7);
	}

	@Test
	void changeJournalNoteSavesOntoLifecaresOwnRecord() {
		givenList();
		when(integrationMock.getJournalNoteToEdit(7)).thenReturn(Optional.of(read(FOR_EDIT, LifecareRecord.class)));

		final var content = service.changeJournalNote(MUNICIPALITY_ID, PARTY_ID, 7, EK, ChangeRecordRequest.create().withContent("<p>new</p>").withTime("09:02"));

		assertThat(content).isEqualTo(RecordContent.create().withId(7).withTitle("Anteckning").withContent("<p>new</p>").withOccurenceDate("2026-09-01").withTime("09:02")
			.withEditable(true));
		verifyList();
		verify(integrationMock).getJournalNoteToEdit(7);
		verify(integrationMock).updateJournalNote(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().content()).isEqualTo("<p>new</p>");
		assertThat(bodyCaptor.getValue().occurenceTime()).isEqualTo("09:02");
		assertThat(bodyCaptor.getValue().other()).containsKeys("documentNoteType", "revisions", "ownerId");
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, personsDocumentObject("7", "2"));
	}

	@Test
	void changeDocumentWrittenUnderAnApplicationLogsNoService() {
		givenList();
		when(integrationMock.getDocumentToEdit(3)).thenReturn(Optional.of(read(FOR_EDIT, LifecareRecord.class, json -> json.put("documentId", 3))));

		final var content = service.changeDocument(MUNICIPALITY_ID, PARTY_ID, 3, EK, ChangeRecordRequest.create().withContent("<p>new</p>").withWriteProtected(true));

		assertThat(content.getEditable()).isFalse();
		verifyList();
		verify(integrationMock).getDocumentToEdit(3);
		verify(integrationMock).updateDocument(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().isProtected()).isTrue();
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, UPDATE, personsDocumentObject("3", null));
	}

	@Test
	void changeJournalNoteRefusesALockedRecord() {
		givenList();
		when(integrationMock.getJournalNoteToEdit(7)).thenReturn(Optional.of(read(FOR_EDIT, LifecareRecord.class, json -> json.put("lockedSignature", "ebb14eri"))));

		assertProblem(catchThrowable(() -> service.changeJournalNote(MUNICIPALITY_ID, PARTY_ID, 7, EK, ChangeRecordRequest.create().withContent("x"))), CONFLICT,
			NOT_EDITABLE);

		verifyList();
		verify(integrationMock).getJournalNoteToEdit(7);
	}

	@Test
	void changeDocumentRefusesWhatIsNotOneOfThePersonsDocuments() {
		givenList();

		assertProblem(catchThrowable(() -> service.changeDocument(MUNICIPALITY_ID, PARTY_ID, 8, EK, ChangeRecordRequest.create().withContent("x"))), NOT_FOUND,
			NOT_THE_PERSONS_DOCUMENT);

		verifyList();
	}

	@Test
	void getJournalNoteTypes() {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_NOTE, LifecareNoteProposal.class)));

		assertThat(service.getJournalNoteTypes(MUNICIPALITY_ID, SERVICE_ID).getNoteTypes()).extracting(JournalNoteType::getCode).containsExactly(3, 1);

		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "2", null, "2", JOURNAL_NOTE_PROPOSAL)));
	}

	@Test
	void getDocumentTypes() {
		when(integrationMock.getDocumentProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class)));

		assertThat(service.getDocumentTypes(MUNICIPALITY_ID, SERVICE_ID).getDocumentTypes()).extracting(DocumentType::getCode).containsExactly(13, 4);

		verify(integrationMock).getDocumentProposalForService(SERVICE_ID);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, SERVICE, "2", null, "2", DOCUMENT_PROPOSAL)));
	}

	@Test
	void getJournalNoteTypesWithoutAProposal() {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getJournalNoteTypes(MUNICIPALITY_ID, SERVICE_ID)), BAD_GATEWAY, NO_NOTE_PROPOSAL);

		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
	}

	@Test
	void getDocumentTypesWithoutAProposal() {
		when(integrationMock.getDocumentProposalForService(SERVICE_ID)).thenReturn(Optional.empty());

		assertProblem(catchThrowable(() -> service.getDocumentTypes(MUNICIPALITY_ID, SERVICE_ID)), BAD_GATEWAY, NO_DOCUMENT_PROPOSAL);

		verify(integrationMock).getDocumentProposalForService(SERVICE_ID);
	}

	@Test
	void createJournalNoteFromTheBlankNote() {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_NOTE, LifecareNoteProposal.class)));
		when(integrationMock.createJournalNote(any(LifecareRecord.class))).thenReturn(Optional.of(read(CREATED, LifecareListedRecord.class)));

		final var created = service.createJournalNote(MUNICIPALITY_ID, SERVICE_ID, CreateJournalNoteRequest.create().withNoteTypeCode(1).withContent("<p>Hej</p>"));

		assertThat(created).contains(CreateResponse.create().withId(27));
		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
		verify(integrationMock).createJournalNote(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().noteTypeCode()).isEqualTo(1);
		assertThat(bodyCaptor.getValue().content()).isEqualTo("<p>Hej</p>");
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, documentObject("27", "2"));
	}

	@Test
	void createJournalNoteAnsweredWithoutAnId() {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_NOTE, LifecareNoteProposal.class)));
		when(integrationMock.createJournalNote(any(LifecareRecord.class))).thenReturn(Optional.empty());

		assertThat(service.createJournalNote(MUNICIPALITY_ID, SERVICE_ID, CreateJournalNoteRequest.create().withNoteTypeCode(3).withContent("x"))).isEmpty();

		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
		verify(integrationMock).createJournalNote(any(LifecareRecord.class));
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, documentObject(null, "2"));
	}

	@ParameterizedTest
	@ValueSource(ints = {
		9, 42
	})
	void createJournalNoteRefusesANoteTypeThatIsNotActive(final int noteTypeCode) {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_NOTE, LifecareNoteProposal.class)));

		assertProblem(catchThrowable(() -> service.createJournalNote(MUNICIPALITY_ID, SERVICE_ID, CreateJournalNoteRequest.create().withNoteTypeCode(noteTypeCode)
			.withContent("x"))), UNPROCESSABLE_CONTENT, UNKNOWN_NOTE_TYPE);

		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
	}

	@Test
	void createJournalNoteWithoutABlankNote() {
		when(integrationMock.getNoteProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_NOTE, LifecareNoteProposal.class, json -> json.remove(
			"documentJournalNote"))));

		assertProblem(catchThrowable(() -> service.createJournalNote(MUNICIPALITY_ID, SERVICE_ID, CreateJournalNoteRequest.create().withNoteTypeCode(1).withContent("x"))),
			BAD_GATEWAY, NO_NOTE_PROPOSAL);

		verify(integrationMock).getNoteProposalForService(SERVICE_ID);
	}

	@Test
	void createDocumentFromTheBlankDocument() {
		when(integrationMock.getDocumentProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class)));
		when(integrationMock.createDocument(any(LifecareRecord.class))).thenReturn(Optional.of(read(CREATED, LifecareListedRecord.class, json -> json.put("id", 28))));

		final var created = service.createDocument(MUNICIPALITY_ID, SERVICE_ID, CreateDocumentRequest.create().withDocumentTypeCode(13).withContent("<p>Hej</p>"));

		assertThat(created).contains(CreateResponse.create().withId(28));
		verify(integrationMock).getDocumentProposalForService(SERVICE_ID);
		verify(integrationMock).createDocument(bodyCaptor.capture());
		assertThat(bodyCaptor.getValue().documentTypeCode()).isEqualTo(13);
		verify(accessLogServiceMock).logWrite(MUNICIPALITY_ID, CREATE, documentObject("28", "2"));
	}

	@ParameterizedTest
	@ValueSource(ints = {
		15, 9, 42
	})
	void createDocumentRefusesAFormOrATypeThatIsNotActive(final int documentTypeCode) {
		when(integrationMock.getDocumentProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class)));

		assertProblem(catchThrowable(() -> service.createDocument(MUNICIPALITY_ID, SERVICE_ID, CreateDocumentRequest.create().withDocumentTypeCode(documentTypeCode)
			.withContent("x"))), UNPROCESSABLE_CONTENT, UNKNOWN_DOCUMENT_TYPE);

		verify(integrationMock).getDocumentProposalForService(SERVICE_ID);
	}

	@Test
	void createDocumentWithoutABlankDocument() {
		when(integrationMock.getDocumentProposalForService(SERVICE_ID)).thenReturn(Optional.of(read(PROPOSED_DOCUMENT, LifecareDocumentProposal.class, json -> json.remove(
			"document"))));

		assertProblem(catchThrowable(() -> service.createDocument(MUNICIPALITY_ID, SERVICE_ID, CreateDocumentRequest.create().withDocumentTypeCode(13).withContent("x"))),
			BAD_GATEWAY, NO_DOCUMENT_PROPOSAL);

		verify(integrationMock).getDocumentProposalForService(SERVICE_ID);
	}
}
