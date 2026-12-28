package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/** Lifecare's proposal for a new decision on a service (Decision/GetProposalForService). */
public record LifecareDecisionProposal(LifecareDecision decision, List<LifecareDecisionMaker> decisionMakers, List<LifecareDecisionType> decisionTypes) {
}
