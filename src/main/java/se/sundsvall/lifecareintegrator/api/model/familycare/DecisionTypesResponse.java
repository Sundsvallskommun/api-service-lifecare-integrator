package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The decision types a decision on a service can be saved with")
public class DecisionTypesResponse {

	@ArraySchema(schema = @Schema(description = "The decision types, in Lifecare's order"))
	private List<DecisionType> decisionTypes;

	public static DecisionTypesResponse create() {
		return new DecisionTypesResponse();
	}

	public List<DecisionType> getDecisionTypes() {
		return decisionTypes;
	}

	public void setDecisionTypes(final List<DecisionType> decisionTypes) {
		this.decisionTypes = decisionTypes;
	}

	public DecisionTypesResponse withDecisionTypes(final List<DecisionType> decisionTypes) {
		this.decisionTypes = decisionTypes;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DecisionTypesResponse that = (DecisionTypesResponse) o;
		return Objects.equals(decisionTypes, that.decisionTypes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(decisionTypes);
	}

	@Override
	public String toString() {
		return "DecisionTypesResponse{" +
			"decisionTypes=" + decisionTypes +
			'}';
	}
}
