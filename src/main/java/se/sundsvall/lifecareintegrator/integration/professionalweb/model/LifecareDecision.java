package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;
import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;

/**
 * A decision as Lifecare proposes it and saves it, and as Decision/Create and Decision/Update take it. Its category is
 * the integer {@code decisionType}; {@code type} is the decision type itself.
 */
public class LifecareDecision extends LifecareObject {

	private Integer decisionId;

	private Integer serviceId;

	private Integer decisionCode;

	private Integer decisionType;

	private String date;

	private String fromDate;

	private String toDate;

	@JsonSerialize(nullsUsing = NoReasonCodeSerializer.class)
	private Integer reasonCode;

	private String reason;

	@JsonSerialize(nullsUsing = NoReasonCodeSerializer.class)
	private Integer reasonCodeCoApplicant;

	private String reasonCoApplicant;

	private String decisionMaker;

	private List<LifecareDecisionPerson> decisionPersons;

	private BigDecimal amount;

	private String coApplicant;

	private LifecareDecisionType type;

	private String message;

	private Boolean lockedMessage;

	public Integer getDecisionId() {
		return decisionId;
	}

	public void setDecisionId(final Integer decisionId) {
		this.decisionId = decisionId;
	}

	public Integer getServiceId() {
		return serviceId;
	}

	public void setServiceId(final Integer serviceId) {
		this.serviceId = serviceId;
	}

	public Integer getDecisionCode() {
		return decisionCode;
	}

	public void setDecisionCode(final Integer decisionCode) {
		this.decisionCode = decisionCode;
	}

	public Integer getDecisionType() {
		return decisionType;
	}

	public void setDecisionType(final Integer decisionType) {
		this.decisionType = decisionType;
	}

	public String getDate() {
		return date;
	}

	public void setDate(final String date) {
		this.date = date;
	}

	public String getFromDate() {
		return fromDate;
	}

	public void setFromDate(final String fromDate) {
		this.fromDate = fromDate;
	}

	public String getToDate() {
		return toDate;
	}

	public void setToDate(final String toDate) {
		this.toDate = toDate;
	}

	public Integer getReasonCode() {
		return reasonCode;
	}

	public void setReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(final String reason) {
		this.reason = reason;
	}

	public Integer getReasonCodeCoApplicant() {
		return reasonCodeCoApplicant;
	}

	public void setReasonCodeCoApplicant(final Integer reasonCodeCoApplicant) {
		this.reasonCodeCoApplicant = reasonCodeCoApplicant;
	}

	public String getReasonCoApplicant() {
		return reasonCoApplicant;
	}

	public void setReasonCoApplicant(final String reasonCoApplicant) {
		this.reasonCoApplicant = reasonCoApplicant;
	}

	public String getDecisionMaker() {
		return decisionMaker;
	}

	public void setDecisionMaker(final String decisionMaker) {
		this.decisionMaker = decisionMaker;
	}

	public List<LifecareDecisionPerson> getDecisionPersons() {
		return decisionPersons;
	}

	public void setDecisionPersons(final List<LifecareDecisionPerson> decisionPersons) {
		this.decisionPersons = decisionPersons;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public String getCoApplicant() {
		return coApplicant;
	}

	public void setCoApplicant(final String coApplicant) {
		this.coApplicant = coApplicant;
	}

	public LifecareDecisionType getType() {
		return type;
	}

	public void setType(final LifecareDecisionType type) {
		this.type = type;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(final String message) {
		this.message = message;
	}

	public Boolean getLockedMessage() {
		return lockedMessage;
	}

	public void setLockedMessage(final Boolean lockedMessage) {
		this.lockedMessage = lockedMessage;
	}
}
