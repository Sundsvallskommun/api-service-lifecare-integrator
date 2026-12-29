package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * Lifecare's proposal for a new journal note on a service (Document/GetNoteProposalForService).
 *
 * @param documentJournalNote the blank note Lifecare's web app fills in and sends to Document/CreateJournalNote
 */
public record LifecareNoteProposal(
	List<LifecareNoteType> documentNoteTypes,
	LifecareRecord documentJournalNote) {
}
