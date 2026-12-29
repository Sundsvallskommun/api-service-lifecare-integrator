package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * A person's journal notes and documents, across everything the person has, as Document/GetDocumentsListForClient
 * answers them.
 */
public record LifecareRecordList(List<LifecareListedRecord> documentModels) {
}
