package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "An expense or special expense row of a normberäkning")
public class NormCalculationExpense {

	@Schema(description = "The row id a change names: E for an expense or S for a special expense, the type id and, when the type repeats, its occurrence", examples = "E-3")
	private String rowId;

	@Schema(description = "The expense type's id in Lifecare", examples = "3")
	private Integer typeId;

	@Schema(description = "The expense type", examples = "Hyra")
	private String typeName;

	@Schema(description = "The amount applied for", examples = "6500")
	private BigDecimal appliedAmount;

	@Schema(description = "The amount approved", examples = "6500")
	private BigDecimal approvedAmount;

	@Schema(description = "The row's note", examples = "Hyresavi maj")
	private String note;

	public static NormCalculationExpense create() {
		return new NormCalculationExpense();
	}

	public String getRowId() {
		return rowId;
	}

	public void setRowId(final String rowId) {
		this.rowId = rowId;
	}

	public NormCalculationExpense withRowId(final String rowId) {
		this.rowId = rowId;
		return this;
	}

	public Integer getTypeId() {
		return typeId;
	}

	public void setTypeId(final Integer typeId) {
		this.typeId = typeId;
	}

	public NormCalculationExpense withTypeId(final Integer typeId) {
		this.typeId = typeId;
		return this;
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public NormCalculationExpense withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public BigDecimal getAppliedAmount() {
		return appliedAmount;
	}

	public void setAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
	}

	public NormCalculationExpense withAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
		return this;
	}

	public BigDecimal getApprovedAmount() {
		return approvedAmount;
	}

	public void setApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
	}

	public NormCalculationExpense withApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationExpense withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationExpense that = (NormCalculationExpense) o;
		return Objects.equals(rowId, that.rowId)
			&& Objects.equals(typeId, that.typeId)
			&& Objects.equals(typeName, that.typeName)
			&& Objects.equals(appliedAmount, that.appliedAmount)
			&& Objects.equals(approvedAmount, that.approvedAmount)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(rowId, typeId, typeName, appliedAmount, approvedAmount, note);
	}

	@Override
	public String toString() {
		return "NormCalculationExpense{" +
			"rowId='" + rowId + '\'' +
			", typeId=" + typeId +
			", typeName='" + typeName + '\'' +
			", appliedAmount=" + appliedAmount +
			", approvedAmount=" + approvedAmount +
			", note='" + note + '\'' +
			'}';
	}
}
