package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The latest normberäkningar on a service in Lifecare")
public class LatestNormCalculationsResponse {

	@ArraySchema(schema = @Schema(description = "The calculations, in the order Lifecare gives them"))
	private List<LatestNormCalculation> calculations;

	public static LatestNormCalculationsResponse create() {
		return new LatestNormCalculationsResponse();
	}

	public List<LatestNormCalculation> getCalculations() {
		return calculations;
	}

	public void setCalculations(final List<LatestNormCalculation> calculations) {
		this.calculations = calculations;
	}

	public LatestNormCalculationsResponse withCalculations(final List<LatestNormCalculation> calculations) {
		this.calculations = calculations;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final LatestNormCalculationsResponse that = (LatestNormCalculationsResponse) o;
		return Objects.equals(calculations, that.calculations);
	}

	@Override
	public int hashCode() {
		return Objects.hash(calculations);
	}

	@Override
	public String toString() {
		return "LatestNormCalculationsResponse{" +
			"calculations=" + calculations +
			'}';
	}
}
