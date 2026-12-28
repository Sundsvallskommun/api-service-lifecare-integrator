package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * A node of a decision type's reasons (Decision/GetMappedDecisionReasons): a heading without a reason code, or a
 * reason, each with the nodes under it.
 */
public record LifecareDecisionReason(String header, String name, Integer reasonCode, List<LifecareDecisionReason> options) {
}
