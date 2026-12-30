package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.annotation.JsonSerialize;

/**
 * A decision as Lifecare proposes it and saves it, and as Decision/Create and Decision/Update take it. Its category is
 * the integer {@code decisionType}; {@code type} is the decision type itself.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecareDecision(
	Integer decisionId,
	Integer serviceId,
	Integer decisionCode,
	Integer decisionType,
	String date,
	String fromDate,
	String toDate,
	@JsonSerialize(nullsUsing = NoReasonCodeSerializer.class) Integer reasonCode,
	String reason,
	@JsonSerialize(nullsUsing = NoReasonCodeSerializer.class) Integer reasonCodeCoApplicant,
	String reasonCoApplicant,
	String decisionMaker,
	List<LifecareDecisionPerson> decisionPersons,
	BigDecimal amount,
	String coApplicant,
	LifecareDecisionType type,
	String message,
	Boolean lockedMessage,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {

	public LifecareDecision withType(final LifecareDecisionType newType) {
		return new LifecareDecision(decisionId, serviceId, decisionCode, decisionType, date, fromDate, toDate, reasonCode, reason, reasonCodeCoApplicant, reasonCoApplicant,
			decisionMaker, decisionPersons, amount, coApplicant, newType, message, lockedMessage, other);
	}

	public LifecareDecision withOther(final Map<String, Object> newOther) {
		return new LifecareDecision(decisionId, serviceId, decisionCode, decisionType, date, fromDate, toDate, reasonCode, reason, reasonCodeCoApplicant, reasonCoApplicant,
			decisionMaker, decisionPersons, amount, coApplicant, type, message, lockedMessage, newOther);
	}
}
