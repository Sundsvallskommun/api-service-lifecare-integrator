package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.Objects;

@Schema(description = "A change to a member's days and norm row")
public class NormCalculationMemberChange {

	@Schema(description = "The member to change", examples = "1201")
	@NotBlank
	private String rowId;

	@Schema(description = "The member's days in the household, absent for the whole period", examples = "15")
	@PositiveOrZero
	private Integer days;

	@Schema(description = "The norm row to put the member on, from the catalogue", examples = "12")
	private Integer normRowId;

	public static NormCalculationMemberChange create() {
		return new NormCalculationMemberChange();
	}

	public String getRowId() {
		return rowId;
	}

	public void setRowId(final String rowId) {
		this.rowId = rowId;
	}

	public NormCalculationMemberChange withRowId(final String rowId) {
		this.rowId = rowId;
		return this;
	}

	public Integer getDays() {
		return days;
	}

	public void setDays(final Integer days) {
		this.days = days;
	}

	public NormCalculationMemberChange withDays(final Integer days) {
		this.days = days;
		return this;
	}

	public Integer getNormRowId() {
		return normRowId;
	}

	public void setNormRowId(final Integer normRowId) {
		this.normRowId = normRowId;
	}

	public NormCalculationMemberChange withNormRowId(final Integer normRowId) {
		this.normRowId = normRowId;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationMemberChange that = (NormCalculationMemberChange) o;
		return Objects.equals(rowId, that.rowId)
			&& Objects.equals(days, that.days)
			&& Objects.equals(normRowId, that.normRowId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(rowId, days, normRowId);
	}

	@Override
	public String toString() {
		return "NormCalculationMemberChange{" +
			"rowId='" + rowId + '\'' +
			", days=" + days +
			", normRowId=" + normRowId +
			'}';
	}
}
