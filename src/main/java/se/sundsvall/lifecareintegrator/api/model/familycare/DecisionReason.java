package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A reason a decision of the decision type can give")
public class DecisionReason {

	@Schema(description = "The reason's code in Lifecare", examples = "19")
	private Integer code;

	@Schema(description = "The reason's name in Lifecare", examples = "Arbetar deltid ofrivilligt, otillräcklig inkomst")
	private String name;

	@Schema(description = "The heading the reason sits under in Lifecare's list", examples = "Arbetar deltid, ofrivilligt")
	private String header;

	public static DecisionReason create() {
		return new DecisionReason();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public DecisionReason withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public DecisionReason withName(final String name) {
		this.name = name;
		return this;
	}

	public String getHeader() {
		return header;
	}

	public void setHeader(final String header) {
		this.header = header;
	}

	public DecisionReason withHeader(final String header) {
		this.header = header;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DecisionReason that = (DecisionReason) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(name, that.name)
			&& Objects.equals(header, that.header);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, name, header);
	}

	@Override
	public String toString() {
		return "DecisionReason{" +
			"code=" + code +
			", name='" + name + '\'' +
			", header='" + header + '\'' +
			'}';
	}
}
