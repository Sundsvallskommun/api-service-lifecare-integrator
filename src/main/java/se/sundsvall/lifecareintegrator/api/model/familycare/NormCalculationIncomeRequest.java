package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "An income of a normberäkning")
public class NormCalculationIncomeRequest {

	@Schema(description = "The income type's name in Lifecare's catalogue, compared trimmed and ignoring case", examples = "Lön efter skatt")
	@NotBlank
	private String typeName;

	@Schema(description = "The applicant's amount, before any jobbstimulans", examples = "5000")
	private BigDecimal amountApplicant;

	@Schema(description = "The co-applicant's amount, before any jobbstimulans", examples = "0")
	private BigDecimal amountCoApplicant;

	@Schema(description = "The date the applicant's amount is from", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate applicantDate;

	@Schema(description = "The date the co-applicant's amount is from", examples = "2026-04-25")
	@DateTimeFormat(iso = DATE)
	private LocalDate coApplicantDate;

	@Schema(description = "A note on the row. Lifecare keeps the first 80 characters", examples = "Lönespecifikation april")
	private String note;

	public static NormCalculationIncomeRequest create() {
		return new NormCalculationIncomeRequest();
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public NormCalculationIncomeRequest withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public BigDecimal getAmountApplicant() {
		return amountApplicant;
	}

	public void setAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
	}

	public NormCalculationIncomeRequest withAmountApplicant(final BigDecimal amountApplicant) {
		this.amountApplicant = amountApplicant;
		return this;
	}

	public BigDecimal getAmountCoApplicant() {
		return amountCoApplicant;
	}

	public void setAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
	}

	public NormCalculationIncomeRequest withAmountCoApplicant(final BigDecimal amountCoApplicant) {
		this.amountCoApplicant = amountCoApplicant;
		return this;
	}

	public LocalDate getApplicantDate() {
		return applicantDate;
	}

	public void setApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
	}

	public NormCalculationIncomeRequest withApplicantDate(final LocalDate applicantDate) {
		this.applicantDate = applicantDate;
		return this;
	}

	public LocalDate getCoApplicantDate() {
		return coApplicantDate;
	}

	public void setCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
	}

	public NormCalculationIncomeRequest withCoApplicantDate(final LocalDate coApplicantDate) {
		this.coApplicantDate = coApplicantDate;
		return this;
	}

	public String getNote() {
		return note;
	}

	public void setNote(final String note) {
		this.note = note;
	}

	public NormCalculationIncomeRequest withNote(final String note) {
		this.note = note;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationIncomeRequest that = (NormCalculationIncomeRequest) o;
		return Objects.equals(typeName, that.typeName)
			&& Objects.equals(amountApplicant, that.amountApplicant)
			&& Objects.equals(amountCoApplicant, that.amountCoApplicant)
			&& Objects.equals(applicantDate, that.applicantDate)
			&& Objects.equals(coApplicantDate, that.coApplicantDate)
			&& Objects.equals(note, that.note);
	}

	@Override
	public int hashCode() {
		return Objects.hash(typeName, amountApplicant, amountCoApplicant, applicantDate, coApplicantDate, note);
	}

	@Override
	public String toString() {
		return "NormCalculationIncomeRequest{" +
			"typeName='" + typeName + '\'' +
			", amountApplicant=" + amountApplicant +
			", amountCoApplicant=" + amountCoApplicant +
			", applicantDate=" + applicantDate +
			", coApplicantDate=" + coApplicantDate +
			", note='" + note + '\'' +
			'}';
	}
}
