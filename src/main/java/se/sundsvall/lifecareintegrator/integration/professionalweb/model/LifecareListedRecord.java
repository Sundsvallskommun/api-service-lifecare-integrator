package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A row of Document/GetDocumentsListForClient's answer, and the answer of Document/CreateJournalNote and
 * CreateDocument.
 *
 * @param id               the record's id, by which it is read again
 * @param typeCode         the note type's code on a journal note, the document type's code on a document
 * @param ownerId          the id of what the record is written under
 * @param ownerName        the kind of what the record is written under: Application, Investigation or Service
 * @param ownerTypeText    the type of what the record is written under, its name starting with its area, such as EK
 * @param documentTypeName Lifecare's kind of record: JournalNote, Regular, Form or Pdf
 */
public record LifecareListedRecord(
	Integer id,
	String title,
	String date,
	String time,
	String type,
	Integer typeCode,
	Integer ownerId,
	@JsonProperty("owner_Name") String ownerName,
	String ownerTypeText,
	String responsibleCaseworker,
	String updateSignature,
	String updateDate,
	Boolean locked,
	@JsonProperty("protected") Boolean isProtected,
	@JsonProperty("documentType_Name") String documentTypeName) {
}
