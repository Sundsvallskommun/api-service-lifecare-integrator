package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "A decision saved in Lifecare")
public class SavedDecision {

	@Schema(description = "The decision's id in Lifecare", examples = "98")
	private Integer id;

	@Schema(description = "The decision type's code in Lifecare", examples = "153")
	private Integer decisionTypeCode;

	@Schema(description = "Lifecare's category of the decision type, such as 0 for a grant and 10 for a refusal", examples = "0")
	private Integer category;

	@Schema(description = "The decision date, yyyy-MM-dd, or empty when Lifecare has none", examples = "2026-09-23")
	private String date;

	@Schema(description = "The start of the period, yyyy-MM-dd", examples = "2026-09-01")
	private String periodFrom;

	@Schema(description = "The end of the period, yyyy-MM-dd", examples = "2026-09-30")
	private String periodTo;

	@Schema(description = "The amount", examples = "3000")
	private BigDecimal amount;

	@Schema(description = "The reason's code in Lifecare", examples = "19")
	private Integer reasonCode;

	@Schema(description = "The reason's name in Lifecare", examples = "Arbetar deltid ofrivilligt, otillräcklig inkomst")
	private String reason;

	@Schema(description = "The code of the co-applicant's reason in Lifecare", examples = "2")
	private Integer coApplicantReasonCode;

	@Schema(description = "The name of the co-applicant's reason in Lifecare", examples = "Arbetslös, väntar på ersättning/stöd")
	private String coApplicantReason;

	@Schema(description = "The decision message as HTML", examples = "<p>Beslut</p>")
	private String message;

	@Schema(description = "Whether Lifecare has write-protected the decision message, so the decision can no longer be changed", examples = "false")
	private Boolean locked;

	public static SavedDecision create() {
		return new SavedDecision();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public SavedDecision withId(final Integer id) {
		this.id = id;
		return this;
	}

	public Integer getDecisionTypeCode() {
		return decisionTypeCode;
	}

	public void setDecisionTypeCode(final Integer decisionTypeCode) {
		this.decisionTypeCode = decisionTypeCode;
	}

	public SavedDecision withDecisionTypeCode(final Integer decisionTypeCode) {
		this.decisionTypeCode = decisionTypeCode;
		return this;
	}

	public Integer getCategory() {
		return category;
	}

	public void setCategory(final Integer category) {
		this.category = category;
	}

	public SavedDecision withCategory(final Integer category) {
		this.category = category;
		return this;
	}

	public String getDate() {
		return date;
	}

	public void setDate(final String date) {
		this.date = date;
	}

	public SavedDecision withDate(final String date) {
		this.date = date;
		return this;
	}

	public String getPeriodFrom() {
		return periodFrom;
	}

	public void setPeriodFrom(final String periodFrom) {
		this.periodFrom = periodFrom;
	}

	public SavedDecision withPeriodFrom(final String periodFrom) {
		this.periodFrom = periodFrom;
		return this;
	}

	public String getPeriodTo() {
		return periodTo;
	}

	public void setPeriodTo(final String periodTo) {
		this.periodTo = periodTo;
	}

	public SavedDecision withPeriodTo(final String periodTo) {
		this.periodTo = periodTo;
		return this;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public SavedDecision withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	public Integer getReasonCode() {
		return reasonCode;
	}

	public void setReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
	}

	public SavedDecision withReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
		return this;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(final String reason) {
		this.reason = reason;
	}

	public SavedDecision withReason(final String reason) {
		this.reason = reason;
		return this;
	}

	public Integer getCoApplicantReasonCode() {
		return coApplicantReasonCode;
	}

	public void setCoApplicantReasonCode(final Integer coApplicantReasonCode) {
		this.coApplicantReasonCode = coApplicantReasonCode;
	}

	public SavedDecision withCoApplicantReasonCode(final Integer coApplicantReasonCode) {
		this.coApplicantReasonCode = coApplicantReasonCode;
		return this;
	}

	public String getCoApplicantReason() {
		return coApplicantReason;
	}

	public void setCoApplicantReason(final String coApplicantReason) {
		this.coApplicantReason = coApplicantReason;
	}

	public SavedDecision withCoApplicantReason(final String coApplicantReason) {
		this.coApplicantReason = coApplicantReason;
		return this;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(final String message) {
		this.message = message;
	}

	public SavedDecision withMessage(final String message) {
		this.message = message;
		return this;
	}

	public Boolean getLocked() {
		return locked;
	}

	public void setLocked(final Boolean locked) {
		this.locked = locked;
	}

	public SavedDecision withLocked(final Boolean locked) {
		this.locked = locked;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final SavedDecision that = (SavedDecision) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(decisionTypeCode, that.decisionTypeCode)
			&& Objects.equals(category, that.category)
			&& Objects.equals(date, that.date)
			&& Objects.equals(periodFrom, that.periodFrom)
			&& Objects.equals(periodTo, that.periodTo)
			&& Objects.equals(amount, that.amount)
			&& Objects.equals(reasonCode, that.reasonCode)
			&& Objects.equals(reason, that.reason)
			&& Objects.equals(coApplicantReasonCode, that.coApplicantReasonCode)
			&& Objects.equals(coApplicantReason, that.coApplicantReason)
			&& Objects.equals(message, that.message)
			&& Objects.equals(locked, that.locked);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, decisionTypeCode, category, date, periodFrom, periodTo, amount, reasonCode, reason, coApplicantReasonCode, coApplicantReason, message, locked);
	}

	@Override
	public String toString() {
		return "SavedDecision{" +
			"id=" + id +
			", decisionTypeCode=" + decisionTypeCode +
			", category=" + category +
			", date='" + date + '\'' +
			", periodFrom='" + periodFrom + '\'' +
			", periodTo='" + periodTo + '\'' +
			", amount=" + amount +
			", reasonCode=" + reasonCode +
			", reason='" + reason + '\'' +
			", coApplicantReasonCode=" + coApplicantReasonCode +
			", coApplicantReason='" + coApplicantReason + '\'' +
			", message='" + message + '\'' +
			", locked=" + locked +
			'}';
	}
}
