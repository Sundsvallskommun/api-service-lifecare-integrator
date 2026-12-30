package se.sundsvall.lifecareintegrator.service.print;

import java.util.List;
import org.springframework.stereotype.Service;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.service.mapper.AccessedObjectMapper.toFamilyCareObject;

@Service
public class FamilyCarePrintService {

	private final ProfessionalWebIntegration integration;
	private final AccessLogService accessLogService;

	public FamilyCarePrintService(final ProfessionalWebIntegration integration, final AccessLogService accessLogService) {
		this.integration = integration;
		this.accessLogService = accessLogService;
	}

	public byte[] getNormCalculationPdf(final String municipalityId, final long calculationId) {
		return logRead(municipalityId, integration.getCalculationPdf(calculationId), toFamilyCareObject(CALCULATION, calculationId, null));
	}

	public byte[] getDecisionPdf(final String municipalityId, final long decisionId) {
		return logRead(municipalityId, integration.getDecisionPdf(decisionId), toFamilyCareObject(DECISION, decisionId, null));
	}

	public byte[] getDocumentPdf(final String municipalityId, final long documentId) {
		return logRead(municipalityId, integration.getDocumentPdf(documentId), toFamilyCareObject(DOCUMENT, documentId, null));
	}

	private byte[] logRead(final String municipalityId, final byte[] pdf, final AccessedObject printed) {
		accessLogService.logReads(municipalityId, List.of(printed));
		return pdf;
	}
}
