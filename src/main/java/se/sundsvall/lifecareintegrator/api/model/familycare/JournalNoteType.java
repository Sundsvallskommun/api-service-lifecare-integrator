package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A type a new journal note on a service can have in Lifecare")
public class JournalNoteType {

	@Schema(description = "The note type's code, given as noteTypeCode", examples = "1")
	private Integer code;

	@Schema(description = "The note type's name", examples = "Journalanteckning")
	private String name;

	@Schema(description = "Whether a note of the type is saved write-protected unless the request says otherwise", examples = "false")
	private Boolean protectedByDefault;

	public static JournalNoteType create() {
		return new JournalNoteType();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public JournalNoteType withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public JournalNoteType withName(final String name) {
		this.name = name;
		return this;
	}

	public Boolean getProtectedByDefault() {
		return protectedByDefault;
	}

	public void setProtectedByDefault(final Boolean protectedByDefault) {
		this.protectedByDefault = protectedByDefault;
	}

	public JournalNoteType withProtectedByDefault(final Boolean protectedByDefault) {
		this.protectedByDefault = protectedByDefault;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final JournalNoteType that = (JournalNoteType) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(name, that.name)
			&& Objects.equals(protectedByDefault, that.protectedByDefault);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, name, protectedByDefault);
	}

	@Override
	public String toString() {
		return "JournalNoteType{" +
			"code=" + code +
			", name='" + name + '\'' +
			", protectedByDefault=" + protectedByDefault +
			'}';
	}
}
