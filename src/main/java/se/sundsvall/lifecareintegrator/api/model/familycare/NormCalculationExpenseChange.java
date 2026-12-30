package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "An expense row to add, change or remove")
public class NormCalculationExpenseChange {

	@Schema(description = "add, change or remove", examples = "change")
	@NotBlank
	@Pattern(regexp = "add|change|remove", message = "must be add, change or remove")
	private String action;

	@Schema(description = "The row to change or remove", examples = "E-3")
	private String rowId;

	@Schema(description = "Whether a row to add is a special expense", examples = "false")
	private Boolean special;

	@Schema(description = "The expense type to add, by its id in the catalogue", examples = "3")
	private Integer typeId;

	@Schema(description = "The applied amount", examples = "5500")
	private BigDecimal appliedAmount;

	@Schema(description = "The approved amount", examples = "5500")
	private BigDecimal approvedAmount;

	@Schema(description = "A note on the row; absent keeps the note the row has", examples = "Hyra")
	@Size(max = 80)
	private String note;

	public static NormCalculationExpenseChange create() {
		return new NormCalculationExpenseChange();
	}

	public String getAction() {
		return action;
	}

	public void setAction(final String action) {
		this.action = action;
	}

	public NormCalculationExpenseChange withAction(final String action) {
		this.action = action;
		return this;
	}

	public String getRowId() {
		return rowId;
	}

	public void setRowId(final String rowId) {
		this.rowId = rowId;
	}

	public NormCalculationExpenseChange withRowId(final String rowId) {
		this.rowId = rowId;
		return this;
	}

	public Boolean getSpecial() {
		return special;
	}

	public void setSpecial(final Boolean special) {
		this.special = special;
	}

	public NormCalculationExpenseChange withSpecial(final Boolean special) {
		this.special = special;
		return this;
	}

	public Integer getTypeId() {
		return typeId;
	}

	public void setTypeId(final Integer typeId) {
		this.typeId = typeId;
	}

	public NormCalculationExpenseChange withTypeId(final Integer typeId) {
		this.typeId = typeId;
		return this;
	}

	public BigDecimal getAppliedAmount() {
		return appliedAmount;
	}

	public void setAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
	}

	public NormCalculationExpenseChange withAppliedAmount(final BigDecimal appliedAmount) {
		this.appliedAmount = appliedAmount;
		return this;
	}

	public BigDecimal getApprovedAmount() {
		return approvedAmount;
	}

	public void setApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
	}

	public NormCalculationExpenseChange withApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationExpenseChange withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationExpenseChange that = (NormCalculationExpenseChange) o;
		return Objects.equals(action, that.action)
			&& Objects.equals(rowId, that.rowId)
			&& Objects.equals(special, that.special)
			&& Objects.equals(typeId, that.typeId)
			&& Objects.equals(appliedAmount, that.appliedAmount)
			&& Objects.equals(approvedAmount, that.approvedAmount)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(action, rowId, special, typeId, appliedAmount, approvedAmount, note);
	}

	@Override
	public String toString() {
		return "NormCalculationExpenseChange{" +
			"action='" + action + '\'' +
			", rowId='" + rowId + '\'' +
			", special=" + special +
			", typeId=" + typeId +
			", appliedAmount=" + appliedAmount +
			", approvedAmount=" + approvedAmount +
			", note='" + note + '\'' +
			'}';
	}
}
