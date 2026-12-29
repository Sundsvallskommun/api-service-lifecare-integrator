package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The reasons a decision of a decision type can give")
public class DecisionReasonsResponse {

	@ArraySchema(schema = @Schema(description = "The reasons, in Lifecare's order"))
	private List<DecisionReason> reasons;

	public static DecisionReasonsResponse create() {
		return new DecisionReasonsResponse();
	}

	public List<DecisionReason> getReasons() {
		return reasons;
	}

	public void setReasons(final List<DecisionReason> reasons) {
		this.reasons = reasons;
	}

	public DecisionReasonsResponse withReasons(final List<DecisionReason> reasons) {
		this.reasons = reasons;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DecisionReasonsResponse that = (DecisionReasonsResponse) o;
		return Objects.equals(reasons, that.reasons);
	}

	@Override
	public int hashCode() {
		return Objects.hash(reasons);
	}

	@Override
	public String toString() {
		return "DecisionReasonsResponse{" +
			"reasons=" + reasons +
			'}';
	}
}
