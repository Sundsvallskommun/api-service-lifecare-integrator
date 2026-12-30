package se.sundsvall.lifecareintegrator.service.record;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordBody;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContentsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordsResponse;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.party.PartyIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.RecordCategory;

import static java.util.stream.Collectors.toSet;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.UPDATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ATTACHMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.DOCUMENT_PROPOSAL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.JOURNAL_NOTE_PROPOSAL;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;
import static se.sundsvall.lifecareintegrator.service.mapper.ProfessionalWebObjectMapper.toServiceObject;
import static se.sundsvall.lifecareintegrator.service.record.RecordBodyBuilder.buildChanged;
import static se.sundsvall.lifecareintegrator.service.record.RecordBodyBuilder.buildDocument;
import static se.sundsvall.lifecareintegrator.service.record.RecordBodyBuilder.buildJournalNote;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.isAttachedFile;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.isEditable;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.isInCategory;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.selectActiveNoteTypes;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.selectInAreas;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.selectWritableDocumentTypes;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.toDocumentTypes;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.toJournalNoteTypes;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.toRecordContent;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.toRecordsResponse;

/**
 * A person's journal notes and documents in Lifecare, read and written the way Lifecare's web app does. Lifecare lists
 * a person's records across everything the person has, so only the rows written under one of the areas the caller
 * names are kept, and a record is read or changed by id only when it is one of those rows, of the kind asked for.
 */
@Service
public class FamilyCareRecordService {

	static final String NOT_THE_PERSONS_JOURNAL_NOTE = "The journal note is not one of the person's in Lifecare";
	static final String NOT_THE_PERSONS_DOCUMENT = "The document is not one of the person's in Lifecare";
	static final String NOT_THE_PERSONS_FILE = "The attached file is not one of the person's in Lifecare";
	static final String NOT_EDITABLE = "The record is write-protected or locked in Lifecare and can no longer be changed";
	static final String UNKNOWN_NOTE_TYPE = "The note type is not an active one on the service in Lifecare";
	static final String UNKNOWN_DOCUMENT_TYPE = "The document type is not an active one on the service in Lifecare, or is a form";
	static final String NO_NOTE_PROPOSAL = "Lifecare answered no journal note proposal for the service";
	static final String NO_DOCUMENT_PROPOSAL = "Lifecare answered no document proposal for the service";
	static final String NO_RECORD = "Lifecare answered record %s without the record";

	private static final Logger LOG = LoggerFactory.getLogger(FamilyCareRecordService.class);

	/** What differs between journal notes and documents: their group in the list and the calls that read and save one. */
	private record Kind(RecordCategory category, String notThePersons, LongFunction<Optional<LifecareRecord>> readToShow,
		LongFunction<Optional<LifecareRecord>> readToEdit, Consumer<LifecareRecord> update) {
	}

	private final ProfessionalWebIntegration integration;
	private final PartyIntegration partyIntegration;
	private final AccessLogService accessLogService;
	private final Kind journalNote;
	private final Kind document;

	public FamilyCareRecordService(final ProfessionalWebIntegration integration, final PartyIntegration partyIntegration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.partyIntegration = partyIntegration;
		this.accessLogService = accessLogService;
		this.journalNote = new Kind(RecordCategory.JOURNAL_NOTE, NOT_THE_PERSONS_JOURNAL_NOTE, integration::getJournalNoteToShow, integration::getJournalNoteToEdit,
			integration::updateJournalNote);
		this.document = new Kind(RecordCategory.DOCUMENT, NOT_THE_PERSONS_DOCUMENT, integration::getDocumentToShow, integration::getDocumentToEdit,
			integration::updateDocument);
	}

	public RecordsResponse getRecords(final String municipalityId, final String partyId, final List<String> areas) {
		return toRecordsResponse(readRows(municipalityId, partyId, areas));
	}

	public RecordContentsResponse getJournalNoteContents(final String municipalityId, final String partyId, final List<String> areas) {
		return readContents(municipalityId, partyId, areas, journalNote);
	}

	public RecordContentsResponse getDocumentContents(final String municipalityId, final String partyId, final List<String> areas) {
		return readContents(municipalityId, partyId, areas, document);
	}

	public RecordContent getJournalNote(final String municipalityId, final String partyId, final long id, final List<String> areas) {
		return readRecord(municipalityId, partyId, id, areas, journalNote);
	}

	public RecordContent getDocument(final String municipalityId, final String partyId, final long id, final List<String> areas) {
		return readRecord(municipalityId, partyId, id, areas, document);
	}

	/** The file of one of the person's attached documents in the areas, as Lifecare stores it. */
	public byte[] getAttachedFile(final String municipalityId, final String partyId, final long id, final List<String> areas) {
		final var row = requireThePersonsFile(municipalityId, partyId, id, areas);
		final var file = integration.getAttachedPdf(id);
		accessLogService.logReads(municipalityId, List.of(toRecordObject(ATTACHMENT, row, partyId)));
		return file;
	}

	public RecordContent changeJournalNote(final String municipalityId, final String partyId, final long id, final List<String> areas,
		final ChangeRecordRequest request) {
		return changeRecord(municipalityId, partyId, id, areas, request, journalNote);
	}

	public RecordContent changeDocument(final String municipalityId, final String partyId, final long id, final List<String> areas,
		final ChangeRecordRequest request) {
		return changeRecord(municipalityId, partyId, id, areas, request, document);
	}

	public JournalNoteTypesResponse getJournalNoteTypes(final String municipalityId, final long serviceId) {
		final var noteTypes = toJournalNoteTypes(readNoteProposal(serviceId));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, JOURNAL_NOTE_PROPOSAL)));
		return noteTypes;
	}

	public DocumentTypesResponse getDocumentTypes(final String municipalityId, final long serviceId) {
		final var documentTypes = toDocumentTypes(readDocumentProposal(serviceId));
		accessLogService.logReads(municipalityId, List.of(toServiceObject(serviceId, DOCUMENT_PROPOSAL)));
		return documentTypes;
	}

	/**
	 * Creates a journal note on the service from the proposal's blank note. A second call creates a second note.
	 *
	 * @return the note's id in Lifecare, or empty when Lifecare answers the create without it
	 */
	public Optional<CreateResponse> createJournalNote(final String municipalityId, final long serviceId, final CreateJournalNoteRequest request) {
		final var proposal = readNoteProposal(serviceId);
		final var noteType = selectActiveNoteTypes(proposal).stream()
			.filter(candidate -> request.getNoteTypeCode().equals(candidate.id()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, UNKNOWN_NOTE_TYPE));
		final var blank = Optional.ofNullable(proposal.documentJournalNote()).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_NOTE_PROPOSAL));

		return logCreated(municipalityId, serviceId, integration.createJournalNote(buildJournalNote(blank, noteType, request)));
	}

	/**
	 * Creates a document on the service from the proposal's blank document. A second call creates a second document.
	 *
	 * @return the document's id in Lifecare, or empty when Lifecare answers the create without it
	 */
	public Optional<CreateResponse> createDocument(final String municipalityId, final long serviceId, final CreateDocumentRequest request) {
		final var proposal = readDocumentProposal(serviceId);
		final var documentType = selectWritableDocumentTypes(proposal).stream()
			.filter(candidate -> request.getDocumentTypeCode().equals(candidate.documentCode()))
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(UNPROCESSABLE_CONTENT, UNKNOWN_DOCUMENT_TYPE));
		final var blank = Optional.ofNullable(proposal.document()).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_DOCUMENT_PROPOSAL));

		return logCreated(municipalityId, serviceId, integration.createDocument(buildDocument(blank, documentType, request)));
	}

	private Optional<CreateResponse> logCreated(final String municipalityId, final long serviceId, final Optional<LifecareListedRecord> created) {
		final var id = created.map(LifecareListedRecord::id);
		accessLogService.logWrite(municipalityId, CREATE, toFamilyCareObject(DOCUMENT, id.orElse(null), null, (int) serviceId));
		return id.map(recordId -> CreateResponse.create().withId(recordId));
	}

	/**
	 * Each content is read on its own to show, not to edit, so a bulk read does not look like the records were opened for
	 * editing. A content Lifecare will not give is left out rather than failing the rest.
	 */
	private RecordContentsResponse readContents(final String municipalityId, final String partyId, final List<String> areas, final Kind kind) {
		final var rows = readRows(municipalityId, partyId, areas).stream()
			.filter(row -> isInCategory(row, kind.category()))
			.filter(RecordViewMapper::hasText)
			.toList();
		final var contents = rows.stream()
			.map(row -> readContent(kind, row.id()))
			.toList();
		final var readIds = contents.stream()
			.filter(body -> body.getContent() != null)
			.map(RecordBody::getId)
			.collect(toSet());
		accessLogService.logReads(municipalityId, rows.stream()
			.filter(row -> readIds.contains(row.id()))
			.map(row -> toRecordObject(DOCUMENT, row, partyId))
			.toList());
		return RecordContentsResponse.create().withContents(contents);
	}

	private static RecordBody readContent(final Kind kind, final Integer id) {
		try {
			return kind.readToShow().apply(id)
				.map(record -> RecordBody.create().withId(id).withContent(Optional.ofNullable(record.content()).orElse("")))
				.orElseGet(() -> RecordBody.create().withId(id));
		} catch (final RuntimeException e) {
			LOG.info("Left out the content of Lifecare record {} ({})", id, e.getClass().getSimpleName());
			return RecordBody.create().withId(id);
		}
	}

	private RecordContent readRecord(final String municipalityId, final String partyId, final long id, final List<String> areas, final Kind kind) {
		final var row = requireThePersons(municipalityId, partyId, id, areas, kind);
		final var record = readToEdit(id, kind);
		accessLogService.logReads(municipalityId, List.of(toRecordObject(DOCUMENT, row, partyId)));
		return toRecordContent(record);
	}

	/**
	 * Reads the record as its editor opens it, applies the change and saves the whole object back. Whether it can be
	 * changed is read from Lifecare, so a record locked since it was opened is refused rather than overwritten.
	 */
	private RecordContent changeRecord(final String municipalityId, final String partyId, final long id, final List<String> areas, final ChangeRecordRequest request,
		final Kind kind) {
		final var row = requireThePersons(municipalityId, partyId, id, areas, kind);
		final var current = readToEdit(id, kind);
		if (!isEditable(current)) {
			throw Problem.valueOf(CONFLICT, NOT_EDITABLE);
		}
		final var changed = buildChanged(current, request);
		kind.update().accept(changed);
		accessLogService.logWrite(municipalityId, UPDATE, toRecordObject(DOCUMENT, row, partyId));
		return toRecordContent(changed);
	}

	private LifecareListedRecord requireThePersons(final String municipalityId, final String partyId, final long id, final List<String> areas, final Kind kind) {
		return readRows(municipalityId, partyId, areas).stream()
			.filter(row -> isInCategory(row, kind.category()))
			.filter(row -> row.id() != null && row.id() == id)
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, kind.notThePersons()));
	}

	private LifecareListedRecord requireThePersonsFile(final String municipalityId, final String partyId, final long id, final List<String> areas) {
		return readRows(municipalityId, partyId, areas).stream()
			.filter(RecordViewMapper::isAttachedFile)
			.filter(row -> row.id() != null && row.id() == id)
			.findFirst()
			.orElseThrow(() -> Problem.valueOf(NOT_FOUND, NOT_THE_PERSONS_FILE));
	}

	/** The person's record, under the service it is written under, or none when that is an application or investigation. */
	private static AccessedObject toRecordObject(final AccessObjectType type, final LifecareListedRecord row, final String partyId) {
		final var serviceId = Optional.ofNullable(row.ownerId())
			.filter(_ -> "Service".equals(row.ownerName()))
			.orElse(null);
		return toFamilyCareObject(type, row.id(), partyId, serviceId);
	}

	private List<LifecareListedRecord> readRows(final String municipalityId, final String partyId, final List<String> areas) {
		return integration.getRecordsForPerson(partyIntegration.getPersonNumber(municipalityId, partyId))
			.map(list -> selectInAreas(list, areas))
			.orElse(List.of());
	}

	private static LifecareRecord readToEdit(final long id, final Kind kind) {
		return kind.readToEdit().apply(id).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_RECORD.formatted(id)));
	}

	private LifecareNoteProposal readNoteProposal(final long serviceId) {
		return integration.getNoteProposalForService(serviceId).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_NOTE_PROPOSAL));
	}

	private LifecareDocumentProposal readDocumentProposal(final long serviceId) {
		return integration.getDocumentProposalForService(serviceId).orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_DOCUMENT_PROPOSAL));
	}
}
