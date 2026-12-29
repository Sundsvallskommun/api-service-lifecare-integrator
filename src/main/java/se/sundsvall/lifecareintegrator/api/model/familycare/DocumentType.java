package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A type a new document on a service can have in Lifecare")
public class DocumentType {

	@Schema(description = "The document type's code, given as documentTypeCode", examples = "13")
	private Integer code;

	@Schema(description = "The document type's name", examples = "BE Brev")
	private String name;

	@Schema(description = "Whether a document of the type can be given a date of its own", examples = "true")
	private Boolean canChangeOccurenceDate;

	@Schema(description = "Whether a document of the type is saved write-protected unless the request says otherwise", examples = "false")
	private Boolean protectedByDefault;

	public static DocumentType create() {
		return new DocumentType();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public DocumentType withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public DocumentType withName(final String name) {
		this.name = name;
		return this;
	}

	public Boolean getCanChangeOccurenceDate() {
		return canChangeOccurenceDate;
	}

	public void setCanChangeOccurenceDate(final Boolean canChangeOccurenceDate) {
		this.canChangeOccurenceDate = canChangeOccurenceDate;
	}

	public DocumentType withCanChangeOccurenceDate(final Boolean canChangeOccurenceDate) {
		this.canChangeOccurenceDate = canChangeOccurenceDate;
		return this;
	}

	public Boolean getProtectedByDefault() {
		return protectedByDefault;
	}

	public void setProtectedByDefault(final Boolean protectedByDefault) {
		this.protectedByDefault = protectedByDefault;
	}

	public DocumentType withProtectedByDefault(final Boolean protectedByDefault) {
		this.protectedByDefault = protectedByDefault;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DocumentType that = (DocumentType) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(name, that.name)
			&& Objects.equals(canChangeOccurenceDate, that.canChangeOccurenceDate)
			&& Objects.equals(protectedByDefault, that.protectedByDefault);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, name, canChangeOccurenceDate, protectedByDefault);
	}

	@Override
	public String toString() {
		return "DocumentType{" +
			"code=" + code +
			", name='" + name + '\'' +
			", canChangeOccurenceDate=" + canChangeOccurenceDate +
			", protectedByDefault=" + protectedByDefault +
			'}';
	}
}
