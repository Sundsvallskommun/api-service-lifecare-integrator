package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** Someone Lifecare lets make a decision on the service. The id is the caseworker's signature. */
public record LifecareDecisionMaker(String id, String name, String title) {
}
