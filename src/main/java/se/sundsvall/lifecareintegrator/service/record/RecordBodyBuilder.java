package se.sundsvall.lifecareintegrator.service.record;

import java.time.LocalDate;
import java.util.Optional;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;

/**
 * Builds the bodies Lifecare's Document/CreateJournalNote, CreateDocument, UpdateJournalNote and UpdateDocument take,
 * the way Lifecare's web app does: the record Lifecare handed out with the caseworker's choices set, so nothing
 * Lifecare's editor sends is lost.
 */
final class RecordBodyBuilder {

	private RecordBodyBuilder() {}

	/** The proposal's blank note, filled in. Write protection is always sent: the request's, else the note type's. */
	static LifecareRecord buildJournalNote(final LifecareRecord blank, final LifecareNoteType noteType, final CreateJournalNoteRequest request) {
		return new LifecareRecord(blank.documentId(), blank.serviceId(), toTitle(request.getTitle(), noteType.name()), request.getContent(), noteType.id(),
			blank.documentTypeCode(),
			Optional.ofNullable(request.getOccurenceDate()).map(LocalDate::toString).orElse(blank.occurenceDate()),
			Optional.ofNullable(request.getOccurenceTime()).orElse(blank.occurenceTime()),
			blank.time(),
			Optional.ofNullable(request.getWriteProtected()).orElse(Boolean.TRUE.equals(noteType.writeProtectAuto())),
			blank.locked(), blank.lockedSignature(), blank.lockedDate(), blank.other());
	}

	/** The proposal's blank document, filled in. A type that fixes its date keeps the date Lifecare proposed. */
	static LifecareRecord buildDocument(final LifecareRecord blank, final LifecareDocumentType documentType, final CreateDocumentRequest request) {
		final var occurenceDate = Optional.ofNullable(request.getOccurenceDate())
			.filter(date -> Boolean.TRUE.equals(documentType.canChangeOccurenceDate()))
			.map(LocalDate::toString)
			.orElse(blank.occurenceDate());
		return new LifecareRecord(blank.documentId(), blank.serviceId(), toTitle(request.getTitle(), documentType.name()), request.getContent(), blank.noteTypeCode(),
			documentType.documentCode(), occurenceDate, blank.occurenceTime(), blank.time(),
			Optional.ofNullable(request.getWriteProtected()).orElse(Boolean.TRUE.equals(documentType.writeProtectAuto())),
			blank.locked(), blank.lockedSignature(), blank.lockedDate(), blank.other());
	}

	/**
	 * The record as its editor opened it, with the change. A time is written to both time and occurenceTime, which
	 * Lifecare carries side by side. Write protection is only ever switched on.
	 */
	static LifecareRecord buildChanged(final LifecareRecord current, final ChangeRecordRequest request) {
		final var time = Optional.ofNullable(request.getTime());
		final var isProtected = Optional.ofNullable(request.getWriteProtected())
			.filter(Boolean.TRUE::equals)
			.orElse(current.isProtected());
		return new LifecareRecord(current.documentId(), current.serviceId(), current.title(), request.getContent(), current.noteTypeCode(),
			current.documentTypeCode(),
			Optional.ofNullable(request.getOccurenceDate()).map(LocalDate::toString).orElse(current.occurenceDate()),
			time.orElse(current.occurenceTime()), time.orElse(current.time()), isProtected,
			current.locked(), current.lockedSignature(), current.lockedDate(), current.other());
	}

	private static String toTitle(final String title, final String typeName) {
		return Optional.ofNullable(title)
			.map(String::strip)
			.filter(stripped -> !stripped.isEmpty())
			.orElse(typeName);
	}
}
