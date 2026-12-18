package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "An income row of a normberäkning")
public class NormCalculationIncome {

	@Schema(description = "The income type", examples = "Lön efter skatt")
	private String typeName;

	@Schema(description = "The applicant's amount as entered", examples = "5000")
	private BigDecimal amountApplicant;

	@Schema(description = "The co-applicant's amount as entered", examples = "0")
	private BigDecimal amountCoApplicant;

	@Schema(description = "The applicant's amount once jobbstimulans is taken off", examples = "3750")
	private BigDecimal countedApplicant;

	@Schema(description = "The co-applicant's amount once jobbstimulans is taken off", examples = "0")
	private BigDecimal countedCoApplicant;

	@Schema(description = "The date the applicant's amount is from", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate applicantDate;

	@Schema(description = "The date the co-applicant's amount is from", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate coApplicantDate;

	@Schema(description = "The row's note", examples = "Lönespecifikation april")
	private String note;

	public static NormCalculationIncome create() {
		return new NormCalculationIncome();
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public NormCalculationIncome withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public BigDecimal getAmountApplicant() {
		return amountApplicant;
	}

	public void setAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
	}

	public NormCalculationIncome withAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
		return this;
	}

	public BigDecimal getAmountCoApplicant() {
		return amountCoApplicant;
	}

	public void setAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
	}

	public NormCalculationIncome withAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
		return this;
	}

	public BigDecimal getCountedApplicant() {
		return countedApplicant;
	}

	public void setCountedApplicant(final BigDecimal countedApplicant) {
		this.countedApplicant = countedApplicant;
	}

	public NormCalculationIncome withCountedApplicant(final BigDecimal countedApplicant) {
		this.countedApplicant = countedApplicant;
		return this;
	}

	public BigDecimal getCountedCoApplicant() {
		return countedCoApplicant;
	}

	public void setCountedCoApplicant(final BigDecimal countedCoApplicant) {
		this.countedCoApplicant = countedCoApplicant;
	}

	public NormCalculationIncome withCountedCoApplicant(final BigDecimal countedCoApplicant) {
		this.countedCoApplicant = countedCoApplicant;
		return this;
	}

	public LocalDate getApplicantDate() {
		return applicantDate;
	}

	public void setApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
	}

	public NormCalculationIncome withApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
		return this;
	}

	public LocalDate getCoApplicantDate() {
		return coApplicantDate;
	}

	public void setCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
	}

	public NormCalculationIncome withCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationIncome withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationIncome that = (NormCalculationIncome) o;
		return Objects.equals(typeName, that.typeName)
			&& Objects.equals(amountApplicant, that.amountApplicant)
			&& Objects.equals(amountCoApplicant, that.amountCoApplicant)
			&& Objects.equals(countedApplicant, that.countedApplicant)
			&& Objects.equals(countedCoApplicant, that.countedCoApplicant)
			&& Objects.equals(applicantDate, that.applicantDate)
			&& Objects.equals(coApplicantDate, that.coApplicantDate)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(typeName, amountApplicant, amountCoApplicant, countedApplicant, countedCoApplicant, applicantDate, coApplicantDate, note);
	}

	@Override
	public String toString() {
		return "NormCalculationIncome{" +
			"typeName='" + typeName + '\'' +
			", amountApplicant=" + amountApplicant +
			", amountCoApplicant=" + amountCoApplicant +
			", countedApplicant=" + countedApplicant +
			", countedCoApplicant=" + countedCoApplicant +
			", applicantDate=" + applicantDate +
			", coApplicantDate=" + coApplicantDate +
			", note='" + note + '\'' +
			'}';
	}
}
