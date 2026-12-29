package se.sundsvall.lifecareintegrator.service.record;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentType;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteType;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordSummary;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordsResponse;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecordList;

import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.RecordCategory.DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.record.RecordViewMapper.RecordCategory.JOURNAL_NOTE;

/** Maps Lifecare's journal note and document answers onto the service's models, without the personnummer. */
final class RecordViewMapper {

	enum RecordCategory {
		JOURNAL_NOTE,
		DOCUMENT
	}

	private static final String KIND_JOURNAL_NOTE = "JournalNote";

	// Lifecare's type codes are undocumented. These are the ones Lifecare's own list shows under Journal (1
	// Journalanteckning, 3 Beslut) and under Dokument (1 Inkommen handling, 13 brev, 14 and 15 dokument och blanketter);
	// a row of any other code is shown under neither.
	private static final Set<Integer> JOURNAL_NOTE_TYPE_CODES = Set.of(1, 3);
	private static final Set<Integer> DOCUMENT_TYPE_CODES = Set.of(1, 13, 14, 15);

	private static final Set<String> KINDS_WITHOUT_TEXT = Set.of("Form", "Pdf");

	private RecordViewMapper() {}

	/**
	 * The person's rows written under one of the areas, in Lifecare's order. A row's area is the first word of its owner
	 * type's name, such as EK in "EK Ekonomiskt bistånd". A row without an owner type is left out.
	 */
	static List<LifecareListedRecord> selectInAreas(final LifecareRecordList list, final Collection<String> areas) {
		final var wanted = areas.stream()
			.map(String::strip)
			.filter(area -> !area.isEmpty())
			.map(area -> area.toUpperCase(Locale.ROOT))
			.collect(Collectors.toUnmodifiableSet());
		return orEmpty(list.documentModels()).stream()
			.filter(row -> isInAreas(row, wanted))
			.toList();
	}

	private static boolean isInAreas(final LifecareListedRecord row, final Set<String> areas) {
		final var ownerType = Optional.ofNullable(row.ownerTypeText()).orElse("").strip();
		return !ownerType.isEmpty() && areas.contains(ownerType.split("\\s+", 2)[0].toUpperCase(Locale.ROOT));
	}

	/**
	 * The group a row is shown under. Journal notes and documents have type code lists of their own, so the row's kind
	 * decides the group and the code whether it is shown.
	 */
	static Optional<RecordCategory> toCategory(final LifecareListedRecord row) {
		final var typeCode = row.typeCode();
		if (typeCode == null) {
			return Optional.empty();
		}
		if (KIND_JOURNAL_NOTE.equals(row.documentTypeName())) {
			return Optional.of(JOURNAL_NOTE).filter(category -> JOURNAL_NOTE_TYPE_CODES.contains(typeCode));
		}
		return Optional.of(DOCUMENT).filter(category -> DOCUMENT_TYPE_CODES.contains(typeCode));
	}

	static boolean isInCategory(final LifecareListedRecord row, final RecordCategory category) {
		return toCategory(row).filter(category::equals).isPresent();
	}

	static boolean hasText(final LifecareListedRecord row) {
		return !KINDS_WITHOUT_TEXT.contains(row.documentTypeName());
	}

	static RecordsResponse toRecordsResponse(final List<LifecareListedRecord> rows) {
		return RecordsResponse.create()
			.withJournalNotes(toRecords(rows, JOURNAL_NOTE))
			.withDocuments(toRecords(rows, DOCUMENT));
	}

	private static List<RecordSummary> toRecords(final List<LifecareListedRecord> rows, final RecordCategory category) {
		return rows.stream()
			.filter(row -> isInCategory(row, category))
			.map(RecordViewMapper::toRecord)
			.toList();
	}

	static RecordSummary toRecord(final LifecareListedRecord row) {
		final var dateTime = Optional.ofNullable(row.time())
			.filter(StringUtils::hasLength)
			.map(time -> row.date() + "T" + time)
			.orElse(row.date());
		final var modifiedBy = Optional.ofNullable(row.updateSignature())
			.filter(StringUtils::hasLength)
			.map(signature -> signature + " " + row.updateDate())
			.orElse(row.updateDate());
		return RecordSummary.create()
			.withId(row.id())
			.withTitle(row.title())
			.withDateTime(dateTime)
			.withType(row.type())
			.withOwnerType(row.ownerTypeText())
			.withResponsibleCaseworker(row.responsibleCaseworker())
			.withModifiedBy(modifiedBy)
			.withLocked(Boolean.TRUE.equals(row.locked()))
			.withWriteProtected(Boolean.TRUE.equals(row.isProtected()))
			.withDocumentKind(row.documentTypeName());
	}

	/** A record can be changed until it is write-protected or locked, by its flag, a lock signature or a lock date. */
	static boolean isEditable(final LifecareRecord record) {
		return !Boolean.TRUE.equals(record.isProtected())
			&& !Boolean.TRUE.equals(record.locked())
			&& !StringUtils.hasLength(record.lockedSignature())
			&& !StringUtils.hasLength(record.lockedDate());
	}

	static RecordContent toRecordContent(final LifecareRecord record) {
		return RecordContent.create()
			.withId(record.documentId())
			.withTitle(toText(record.title()))
			.withContent(toText(record.content()))
			.withOccurenceDate(toText(record.occurenceDate()))
			.withTime(toText(Optional.ofNullable(record.time()).orElse(record.occurenceTime())))
			.withEditable(isEditable(record));
	}

	/** The active note types, ordered by their sort order as Lifecare's editor shows them. */
	static List<LifecareNoteType> selectActiveNoteTypes(final LifecareNoteProposal proposal) {
		return orEmpty(proposal.documentNoteTypes()).stream()
			.filter(noteType -> Boolean.TRUE.equals(noteType.isActive()))
			.sorted(Comparator.comparingInt(noteType -> Optional.ofNullable(noteType.sortOrder()).orElse(0)))
			.toList();
	}

	static JournalNoteTypesResponse toJournalNoteTypes(final LifecareNoteProposal proposal) {
		return JournalNoteTypesResponse.create()
			.withNoteTypes(selectActiveNoteTypes(proposal).stream()
				.map(noteType -> JournalNoteType.create()
					.withCode(noteType.id())
					.withName(noteType.name())
					.withProtectedByDefault(Boolean.TRUE.equals(noteType.writeProtectAuto())))
				.toList());
	}

	/** The active document types a written document can have, forms left out, ordered by their sort order. */
	static List<LifecareDocumentType> selectWritableDocumentTypes(final LifecareDocumentProposal proposal) {
		return orEmpty(proposal.documentTypes()).stream()
			.filter(documentType -> Boolean.TRUE.equals(documentType.isActive()))
			.filter(documentType -> !Boolean.TRUE.equals(documentType.isForm()))
			.sorted(Comparator.comparingInt(documentType -> Optional.ofNullable(documentType.sortOrder()).orElse(0)))
			.toList();
	}

	static DocumentTypesResponse toDocumentTypes(final LifecareDocumentProposal proposal) {
		return DocumentTypesResponse.create()
			.withDocumentTypes(selectWritableDocumentTypes(proposal).stream()
				.map(documentType -> DocumentType.create()
					.withCode(documentType.documentCode())
					.withName(documentType.name())
					.withCanChangeOccurenceDate(Boolean.TRUE.equals(documentType.canChangeOccurenceDate()))
					.withProtectedByDefault(Boolean.TRUE.equals(documentType.writeProtectAuto())))
				.toList());
	}

	static <T> List<T> orEmpty(final List<T> list) {
		return Optional.ofNullable(list).orElse(List.of());
	}

	private static String toText(final String text) {
		return Optional.ofNullable(text).orElse("");
	}
}
