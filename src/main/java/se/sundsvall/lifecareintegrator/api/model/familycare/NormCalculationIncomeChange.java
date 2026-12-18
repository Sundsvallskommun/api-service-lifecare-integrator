package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "An income row to add, change or remove. A change sends the whole row")
public class NormCalculationIncomeChange {

	@Schema(description = "add, change or remove", examples = "change")
	@NotBlank
	@Pattern(regexp = "add|change|remove", message = "must be add, change or remove")
	private String action;

	@Schema(description = "The row to change or remove", examples = "11")
	private String rowId;

	@Schema(description = "The income type to add, by its name in the catalogue", examples = "Lön efter skatt")
	private String typeName;

	@Schema(description = "The applicant's amount", examples = "5000")
	private BigDecimal amountApplicant;

	@Schema(description = "The co-applicant's amount", examples = "0")
	private BigDecimal amountCoApplicant;

	@Schema(description = "The date of the applicant's amount", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate applicantDate;

	@Schema(description = "The date of the co-applicant's amount", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate coApplicantDate;

	@Schema(description = "A note on the row", examples = "Lön april")
	@Size(max = 80)
	private String note;

	public static NormCalculationIncomeChange create() {
		return new NormCalculationIncomeChange();
	}

	public String getAction() {
		return action;
	}

	public void setAction(final String action) {
		this.action = action;
	}

	public NormCalculationIncomeChange withAction(final String action) {
		this.action = action;
		return this;
	}

	public String getRowId() {
		return rowId;
	}

	public void setRowId(final String rowId) {
		this.rowId = rowId;
	}

	public NormCalculationIncomeChange withRowId(final String rowId) {
		this.rowId = rowId;
		return this;
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public NormCalculationIncomeChange withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public BigDecimal getAmountApplicant() {
		return amountApplicant;
	}

	public void setAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
	}

	public NormCalculationIncomeChange withAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
		return this;
	}

	public BigDecimal getAmountCoApplicant() {
		return amountCoApplicant;
	}

	public void setAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
	}

	public NormCalculationIncomeChange withAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
		return this;
	}

	public LocalDate getApplicantDate() {
		return applicantDate;
	}

	public void setApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
	}

	public NormCalculationIncomeChange withApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
		return this;
	}

	public LocalDate getCoApplicantDate() {
		return coApplicantDate;
	}

	public void setCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
	}

	public NormCalculationIncomeChange withCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationIncomeChange withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationIncomeChange that = (NormCalculationIncomeChange) o;
		return Objects.equals(action, that.action)
			&& Objects.equals(rowId, that.rowId)
			&& Objects.equals(typeName, that.typeName)
			&& Objects.equals(amountApplicant, that.amountApplicant)
			&& Objects.equals(amountCoApplicant, that.amountCoApplicant)
			&& Objects.equals(applicantDate, that.applicantDate)
			&& Objects.equals(coApplicantDate, that.coApplicantDate)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(action, rowId, typeName, amountApplicant, amountCoApplicant, applicantDate, coApplicantDate, note);
	}

	@Override
	public String toString() {
		return "NormCalculationIncomeChange{" +
			"action='" + action + '\'' +
			", rowId='" + rowId + '\'' +
			", typeName='" + typeName + '\'' +
			", amountApplicant=" + amountApplicant +
			", amountCoApplicant=" + amountCoApplicant +
			", applicantDate=" + applicantDate +
			", coApplicantDate=" + coApplicantDate +
			", note='" + note + '\'' +
			'}';
	}
}
