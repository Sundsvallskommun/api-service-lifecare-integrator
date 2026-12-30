package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import java.util.Objects;

@Schema(description = "A change to a normberäkning's norm or household size")
public class NormCalculationHeaderChange {

	@Schema(description = "The norm to change to, from the catalogue", examples = "6")
	private Integer normId;

	@Schema(description = "Whether the household has a size of its own; false counts the members. Absent with a size given means true", examples = "true")
	private Boolean customHouseholdSize;

	@Schema(description = "The household's own size", examples = "3")
	@Positive
	private Integer householdSize;

	public static NormCalculationHeaderChange create() {
		return new NormCalculationHeaderChange();
	}

	public Integer getNormId() {
		return normId;
	}

	public void setNormId(final Integer normId) {
		this.normId = normId;
	}

	public NormCalculationHeaderChange withNormId(final Integer normId) {
		this.normId = normId;
		return this;
	}

	public Boolean getCustomHouseholdSize() {
		return customHouseholdSize;
	}

	public void setCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
	}

	public NormCalculationHeaderChange withCustomHouseholdSize(final Boolean customHouseholdSize) {
		this.customHouseholdSize = customHouseholdSize;
		return this;
	}

	public Integer getHouseholdSize() {
		return householdSize;
	}

	public void setHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
	}

	public NormCalculationHeaderChange withHouseholdSize(final Integer householdSize) {
		this.householdSize = householdSize;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationHeaderChange that = (NormCalculationHeaderChange) o;
		return Objects.equals(normId, that.normId)
			&& Objects.equals(customHouseholdSize, that.customHouseholdSize)
			&& Objects.equals(householdSize, that.householdSize);
	}

	@Override
	public int hashCode() {
		return Objects.hash(normId, customHouseholdSize, householdSize);
	}

	@Override
	public String toString() {
		return "NormCalculationHeaderChange{" +
			"normId=" + normId +
			", customHouseholdSize=" + customHouseholdSize +
			", householdSize=" + householdSize +
			'}';
	}
}
