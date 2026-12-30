package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * Lifecare's proposal for a new document on a service (Document/GetDocumentProposalForService).
 *
 * @param document the blank document Lifecare's web app fills in and sends to Document/CreateDocument
 */
public record LifecareDocumentProposal(
	List<LifecareDocumentType> documentTypes,
	LifecareRecord document) {
}
