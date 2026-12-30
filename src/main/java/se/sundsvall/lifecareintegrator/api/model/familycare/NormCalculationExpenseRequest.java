package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "An expense or special expense of a normberäkning")
public class NormCalculationExpenseRequest {

	@Schema(description = "The expense type's name in Lifecare's catalogue, compared trimmed and ignoring case", examples = "Hyra")
	@NotBlank
	private String typeName;

	@Schema(description = "The amount applied for. Left out, the approved amount", examples = "6500")
	private BigDecimal appliedAmount;

	@Schema(description = "The amount approved. With both amounts 0 or left out the expense is left out", examples = "6500")
	private BigDecimal approvedAmount;

	@Schema(description = "A note on the row. Lifecare keeps the first 80 characters", examples = "Hyresavi maj")
	private String note;

	public static NormCalculationExpenseRequest create() {
		return new NormCalculationExpenseRequest();
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public NormCalculationExpenseRequest withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public BigDecimal getAppliedAmount() {
		return appliedAmount;
	}

	public void setAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
	}

	public NormCalculationExpenseRequest withAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
		return this;
	}

	public BigDecimal getApprovedAmount() {
		return approvedAmount;
	}

	public void setApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
	}

	public NormCalculationExpenseRequest withApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationExpenseRequest withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationExpenseRequest that = (NormCalculationExpenseRequest) o;
		return Objects.equals(typeName, that.typeName)
			&& Objects.equals(appliedAmount, that.appliedAmount)
			&& Objects.equals(approvedAmount, that.approvedAmount)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(typeName, appliedAmount, approvedAmount, note);
	}

	@Override
	public String toString() {
		return "NormCalculationExpenseRequest{" +
			"typeName='" + typeName + '\'' +
			", appliedAmount=" + appliedAmount +
			", approvedAmount=" + approvedAmount +
			", note='" + note + '\'' +
			'}';
	}
}
