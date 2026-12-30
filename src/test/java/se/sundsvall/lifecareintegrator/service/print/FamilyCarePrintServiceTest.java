package se.sundsvall.lifecareintegrator.service.print;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import se.sundsvall.lifecareintegrator.integration.professionalweb.ProfessionalWebIntegration;
import se.sundsvall.lifecareintegrator.service.AccessLogService;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

@ExtendWith(MockitoExtension.class)
class FamilyCarePrintServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final byte[] PDF = "%PDF-1.4".getBytes(UTF_8);

	@Mock
	private ProfessionalWebIntegration integrationMock;

	@Mock
	private AccessLogService accessLogServiceMock;

	@InjectMocks
	private FamilyCarePrintService service;

	@AfterEach
	void verifyNoMoreCalls() {
		verifyNoMoreInteractions(integrationMock, accessLogServiceMock);
	}

	@Test
	void getNormCalculationPdf() {
		when(integrationMock.getCalculationPdf(7)).thenReturn(PDF);

		assertThat(service.getNormCalculationPdf(MUNICIPALITY_ID, 7)).isEqualTo(PDF);

		verify(integrationMock).getCalculationPdf(7);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, null, null)));
	}

	@Test
	void getDecisionPdf() {
		when(integrationMock.getDecisionPdf(9)).thenReturn(PDF);

		assertThat(service.getDecisionPdf(MUNICIPALITY_ID, 9)).isEqualTo(PDF);

		verify(integrationMock).getDecisionPdf(9);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DECISION, "9", null, null, null)));
	}

	@Test
	void getDocumentPdf() {
		when(integrationMock.getDocumentPdf(1)).thenReturn(PDF);

		assertThat(service.getDocumentPdf(MUNICIPALITY_ID, 1)).isEqualTo(PDF);

		verify(integrationMock).getDocumentPdf(1);
		verify(accessLogServiceMock).logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, DOCUMENT, "1", null, null, null)));
	}
}
