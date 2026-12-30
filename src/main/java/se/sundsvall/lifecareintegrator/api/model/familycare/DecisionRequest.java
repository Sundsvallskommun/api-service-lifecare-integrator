package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A decision to save in Lifecare")
public class DecisionRequest {

	@Schema(description = "The code of a decision type active on the service. A saved decision keeps its type", examples = "153")
	@NotNull
	private Integer decisionTypeCode;

	@Schema(description = "The decision date. Left out, Lifecare's", examples = "2026-09-23")
	private LocalDate date;

	@Schema(description = "The start of the period. Required when the decision type requires it", examples = "2026-09-01")
	private LocalDate periodFrom;

	@Schema(description = "The end of the period. Required when the decision type requires it", examples = "2026-09-30")
	private LocalDate periodTo;

	@Schema(description = "The amount. Left out, 0", examples = "3000")
	private BigDecimal amount;

	@Schema(description = "The code of a reason of the decision type", examples = "19")
	private Integer reasonCode;

	@Schema(description = "The code of the co-applicant's reason. Required when the household has a co-applicant and the decision gives a reason", examples = "2")
	private Integer coApplicantReasonCode;

	@Schema(description = "The decision message as HTML", examples = "<p>Beslut</p>")
	@Size(max = 1048576)
	private String message;

	@Schema(description = "Write-protect the decision message in Lifecare. It needs a message with text, and the decision can no longer be changed after it", examples = "false")
	private Boolean writeProtect;

	public static DecisionRequest create() {
		return new DecisionRequest();
	}

	public Integer getDecisionTypeCode() {
		return decisionTypeCode;
	}

	public void setDecisionTypeCode(final Integer decisionTypeCode) {
		this.decisionTypeCode = decisionTypeCode;
	}

	public DecisionRequest withDecisionTypeCode(final Integer decisionTypeCode) {
		this.decisionTypeCode = decisionTypeCode;
		return this;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(final LocalDate date) {
		this.date = date;
	}

	public DecisionRequest withDate(final LocalDate date) {
		this.date = date;
		return this;
	}

	public LocalDate getPeriodFrom() {
		return periodFrom;
	}

	public void setPeriodFrom(final LocalDate periodFrom) {
		this.periodFrom = periodFrom;
	}

	public DecisionRequest withPeriodFrom(final LocalDate periodFrom) {
		this.periodFrom = periodFrom;
		return this;
	}

	public LocalDate getPeriodTo() {
		return periodTo;
	}

	public void setPeriodTo(final LocalDate periodTo) {
		this.periodTo = periodTo;
	}

	public DecisionRequest withPeriodTo(final LocalDate periodTo) {
		this.periodTo = periodTo;
		return this;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public DecisionRequest withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	public Integer getReasonCode() {
		return reasonCode;
	}

	public void setReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
	}

	public DecisionRequest withReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
		return this;
	}

	public Integer getCoApplicantReasonCode() {
		return coApplicantReasonCode;
	}

	public void setCoApplicantReasonCode(final Integer coApplicantReasonCode) {
		this.coApplicantReasonCode = coApplicantReasonCode;
	}

	public DecisionRequest withCoApplicantReasonCode(final Integer coApplicantReasonCode) {
		this.coApplicantReasonCode = coApplicantReasonCode;
		return this;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(final String message) {
		this.message = message;
	}

	public DecisionRequest withMessage(final String message) {
		this.message = message;
		return this;
	}

	public Boolean getWriteProtect() {
		return writeProtect;
	}

	public void setWriteProtect(final Boolean writeProtect) {
		this.writeProtect = writeProtect;
	}

	public DecisionRequest withWriteProtect(final Boolean writeProtect) {
		this.writeProtect = writeProtect;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final DecisionRequest that = (DecisionRequest) o;
		return Objects.equals(decisionTypeCode, that.decisionTypeCode)
			&& Objects.equals(date, that.date)
			&& Objects.equals(periodFrom, that.periodFrom)
			&& Objects.equals(periodTo, that.periodTo)
			&& Objects.equals(amount, that.amount)
			&& Objects.equals(reasonCode, that.reasonCode)
			&& Objects.equals(coApplicantReasonCode, that.coApplicantReasonCode)
			&& Objects.equals(message, that.message)
			&& Objects.equals(writeProtect, that.writeProtect);
	}

	@Override
	public int hashCode() {
		return Objects.hash(decisionTypeCode, date, periodFrom, periodTo, amount, reasonCode, coApplicantReasonCode, message, writeProtect);
	}

	@Override
	public String toString() {
		return "DecisionRequest{" +
			"decisionTypeCode=" + decisionTypeCode +
			", date=" + date +
			", periodFrom=" + periodFrom +
			", periodTo=" + periodTo +
			", amount=" + amount +
			", reasonCode=" + reasonCode +
			", coApplicantReasonCode=" + coApplicantReasonCode +
			", message='" + message + '\'' +
			", writeProtect=" + writeProtect +
			'}';
	}
}
