package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A decision type a decision on the service can be saved with")
public class DecisionType {

	@Schema(description = "The decision type's code in Lifecare", examples = "153")
	private Integer code;

	@Schema(description = "The decision type's name in Lifecare", examples = "Ek Ekonomiskt bistånd 12 kap 1, 7 §§ SoL, bifall")
	private String name;

	@Schema(description = "Lifecare's category of the decision type, such as 0 for a grant and 10 for a refusal", examples = "0")
	private Integer category;

	public static DecisionType create() {
		return new DecisionType();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public DecisionType withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public DecisionType withName(final String name) {
		this.name = name;
		return this;
	}

	public Integer getCategory() {
		return category;
	}

	public void setCategory(final Integer category) {
		this.category = category;
	}

	public DecisionType withCategory(final Integer category) {
		this.category = category;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DecisionType that = (DecisionType) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(name, that.name)
			&& Objects.equals(category, that.category);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, name, category);
	}

	@Override
	public String toString() {
		return "DecisionType{" +
			"code=" + code +
			", name='" + name + '\'' +
			", category=" + category +
			'}';
	}
}
