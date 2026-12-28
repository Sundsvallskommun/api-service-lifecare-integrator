package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** Lifecare's proposal for a new decision on a service (Decision/GetProposalForService). */
public class LifecareDecisionProposal {

	private LifecareDecision decision;

	private List<LifecareDecisionMaker> decisionMakers;

	private List<LifecareDecisionType> decisionTypes;

	public LifecareDecision getDecision() {
		return decision;
	}

	public void setDecision(final LifecareDecision decision) {
		this.decision = decision;
	}

	public List<LifecareDecisionMaker> getDecisionMakers() {
		return decisionMakers;
	}

	public void setDecisionMakers(final List<LifecareDecisionMaker> decisionMakers) {
		this.decisionMakers = decisionMakers;
	}

	public List<LifecareDecisionType> getDecisionTypes() {
		return decisionTypes;
	}

	public void setDecisionTypes(final List<LifecareDecisionType> decisionTypes) {
		this.decisionTypes = decisionTypes;
	}
}
