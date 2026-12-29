package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A journal note or document on a person in Lifecare, as the person's list shows it")
public class RecordSummary {

	@Schema(description = "The record's id in Lifecare", examples = "27")
	private Integer id;

	@Schema(description = "The record's title", examples = "Journalanteckning")
	private String title;

	@Schema(description = "The record's date, followed by T and its time when Lifecare gives one", examples = "2026-08-05T11:06")
	private String dateTime;

	@Schema(description = "The name of the record's note or document type", examples = "Journalanteckning")
	private String type;

	@Schema(description = "The type of what the record is written under, its name starting with its area", examples = "EK Ekonomiskt bistånd")
	private String ownerType;

	@Schema(description = "The record's responsible caseworker", examples = "RPA_031DEV")
	private String responsibleCaseworker;

	@Schema(description = "Who last changed the record, followed by the date, or only the date when Lifecare names no one", examples = "RPA_031DEV 2026-08-05")
	private String modifiedBy;

	@Schema(description = "Whether Lifecare has locked the record", examples = "false")
	private Boolean locked;

	@Schema(description = "Whether the record is write-protected (skrivskyddad)", examples = "false")
	private Boolean writeProtected;

	@Schema(description = "Lifecare's kind of record: JournalNote, Regular, Form or Pdf", examples = "JournalNote")
	private String documentKind;

	public static RecordSummary create() {
		return new RecordSummary();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public RecordSummary withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public RecordSummary withTitle(final String title) {
		this.title = title;
		return this;
	}

	public String getDateTime() {
		return dateTime;
	}

	public void setDateTime(final String dateTime) {
		this.dateTime = dateTime;
	}

	public RecordSummary withDateTime(final String dateTime) {
		this.dateTime = dateTime;
		return this;
	}

	public String getType() {
		return type;
	}

	public void setType(final String type) {
		this.type = type;
	}

	public RecordSummary withType(final String type) {
		this.type = type;
		return this;
	}

	public String getOwnerType() {
		return ownerType;
	}

	public void setOwnerType(final String ownerType) {
		this.ownerType = ownerType;
	}

	public RecordSummary withOwnerType(final String ownerType) {
		this.ownerType = ownerType;
		return this;
	}

	public String getResponsibleCaseworker() {
		return responsibleCaseworker;
	}

	public void setResponsibleCaseworker(final String responsibleCaseworker) {
		this.responsibleCaseworker = responsibleCaseworker;
	}

	public RecordSummary withResponsibleCaseworker(final String responsibleCaseworker) {
		this.responsibleCaseworker = responsibleCaseworker;
		return this;
	}

	public String getModifiedBy() {
		return modifiedBy;
	}

	public void setModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
	}

	public RecordSummary withModifiedBy(final String modifiedBy) {
		this.modifiedBy = modifiedBy;
		return this;
	}

	public Boolean getLocked() {
		return locked;
	}

	public void setLocked(final Boolean locked) {
		this.locked = locked;
	}

	public RecordSummary withLocked(final Boolean locked) {
		this.locked = locked;
		return this;
	}

	public Boolean getWriteProtected() {
		return writeProtected;
	}

	public void setWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
	}

	public RecordSummary withWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
		return this;
	}

	public String getDocumentKind() {
		return documentKind;
	}

	public void setDocumentKind(final String documentKind) {
		this.documentKind = documentKind;
	}

	public RecordSummary withDocumentKind(final String documentKind) {
		this.documentKind = documentKind;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RecordSummary that = (RecordSummary) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(title, that.title)
			&& Objects.equals(dateTime, that.dateTime)
			&& Objects.equals(type, that.type)
			&& Objects.equals(ownerType, that.ownerType)
			&& Objects.equals(responsibleCaseworker, that.responsibleCaseworker)
			&& Objects.equals(modifiedBy, that.modifiedBy)
			&& Objects.equals(locked, that.locked)
			&& Objects.equals(writeProtected, that.writeProtected)
			&& Objects.equals(documentKind, that.documentKind);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, title, dateTime, type, ownerType, responsibleCaseworker, modifiedBy, locked, writeProtected, documentKind);
	}

	@Override
	public String toString() {
		return "RecordSummary{" +
			"id=" + id +
			", title='" + title + '\'' +
			", dateTime='" + dateTime + '\'' +
			", type='" + type + '\'' +
			", ownerType='" + ownerType + '\'' +
			", responsibleCaseworker='" + responsibleCaseworker + '\'' +
			", modifiedBy='" + modifiedBy + '\'' +
			", locked=" + locked +
			", writeProtected=" + writeProtected +
			", documentKind='" + documentKind + '\'' +
			'}';
	}
}
