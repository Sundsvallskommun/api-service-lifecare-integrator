package se.sundsvall.lifecareintegrator.api.model.familycare;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A document to create on a service in Lifecare")
public class CreateDocumentRequest {

	@Schema(description = "The code of an active document type that is not a form, from the document types", examples = "13")
	@NotNull
	private Integer documentTypeCode;

	@Schema(description = "The document's content as HTML", examples = "<p>Hej</p>")
	@NotBlank
	@Size(max = 1048576)
	private String content;

	@Schema(description = "The document's title. The document type's name when left out", examples = "Beslut om bistånd")
	@Size(max = 255)
	private String title;

	@Schema(name = "protected", description = "Whether the document is saved write-protected, after which it can no longer be changed. The document type's default when left out", examples = "false")
	@JsonProperty("protected")
	private Boolean writeProtected;

	@Schema(description = "The date the document documents, used only when its type can be given a date of its own. Lifecare proposes today otherwise", examples = "2026-09-23")
	private LocalDate occurenceDate;

	public static CreateDocumentRequest create() {
		return new CreateDocumentRequest();
	}

	public Integer getDocumentTypeCode() {
		return documentTypeCode;
	}

	public void setDocumentTypeCode(final Integer documentTypeCode) {
		this.documentTypeCode = documentTypeCode;
	}

	public CreateDocumentRequest withDocumentTypeCode(final Integer documentTypeCode) {
		this.documentTypeCode = documentTypeCode;
		return this;
	}

	public String getContent() {
		return content;
	}

	public void setContent(final String content) {
		this.content = content;
	}

	public CreateDocumentRequest withContent(final String content) {
		this.content = content;
		return this;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(final String title) {
		this.title = title;
	}

	public CreateDocumentRequest withTitle(final String title) {
		this.title = title;
		return this;
	}

	public Boolean getWriteProtected() {
		return writeProtected;
	}

	public void setWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
	}

	public CreateDocumentRequest withWriteProtected(final Boolean writeProtected) {
		this.writeProtected = writeProtected;
		return this;
	}

	public LocalDate getOccurenceDate() {
		return occurenceDate;
	}

	public void setOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
	}

	public CreateDocumentRequest withOccurenceDate(final LocalDate occurenceDate) {
		this.occurenceDate = occurenceDate;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateDocumentRequest that = (CreateDocumentRequest) o;
		return Objects.equals(documentTypeCode, that.documentTypeCode)
			&& Objects.equals(content, that.content)
			&& Objects.equals(title, that.title)
			&& Objects.equals(writeProtected, that.writeProtected)
			&& Objects.equals(occurenceDate, that.occurenceDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(documentTypeCode, content, title, writeProtected, occurenceDate);
	}

	@Override
	public String toString() {
		return "CreateDocumentRequest{" +
			"documentTypeCode=" + documentTypeCode +
			", content='" + content + '\'' +
			", title='" + title + '\'' +
			", writeProtected=" + writeProtected +
			", occurenceDate=" + occurenceDate +
			'}';
	}
}
