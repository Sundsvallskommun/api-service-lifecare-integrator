package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "One of the latest normberäkningar on a service in Lifecare")
public class LatestNormCalculation {

	@Schema(description = "The calculation's id in Lifecare", examples = "30")
	private Integer calculationId;

	@Schema(description = "Whether the calculation is saved as final, after which Lifecare allows no change", examples = "true")
	private Boolean finalized;

	public static LatestNormCalculation create() {
		return new LatestNormCalculation();
	}

	public Integer getCalculationId() {
		return calculationId;
	}

	public void setCalculationId(final Integer calculationId) {
		this.calculationId = calculationId;
	}

	public LatestNormCalculation withCalculationId(final Integer calculationId) {
		this.calculationId = calculationId;
		return this;
	}

	public Boolean getFinalized() {
		return finalized;
	}

	public void setFinalized(final Boolean finalized) {
		this.finalized = finalized;
	}

	public LatestNormCalculation withFinalized(final Boolean finalized) {
		this.finalized = finalized;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final LatestNormCalculation that = (LatestNormCalculation) o;
		return Objects.equals(calculationId, that.calculationId) && Objects.equals(finalized, that.finalized);
	}

	@Override
	public int hashCode() {
		return Objects.hash(calculationId, finalized);
	}

	@Override
	public String toString() {
		return "LatestNormCalculation{" +
			"calculationId=" + calculationId +
			", finalized=" + finalized +
			'}';
	}
}
