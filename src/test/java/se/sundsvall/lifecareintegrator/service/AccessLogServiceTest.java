package se.sundsvall.lifecareintegrator.service;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogObjectParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogReferenceParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogUserParameters;
import se.sundsvall.lifecareintegrator.integration.db.AccessLogRepository;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessLogEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.data.domain.Sort.Direction.DESC;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.CREATE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessAction.READ;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.ELDERLY_CARE_SOL;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.service.AccessLogService.REFERENCE_HEADER;

@ExtendWith({
	MockitoExtension.class, OutputCaptureExtension.class
})
class AccessLogServiceTest {

	private static final String MUNICIPALITY_ID = "2281";
	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final Sort NEWEST_FIRST = Sort.by(DESC, "created").and(Sort.by(DESC, "id"));

	@Mock
	private AccessLogRepository repositoryMock;

	@Captor
	private ArgumentCaptor<List<AccessLogEntity>> entitiesCaptor;

	@Captor
	private ArgumentCaptor<AccessLogEntity> entityCaptor;

	@InjectMocks
	private AccessLogService accessLogService;

	@BeforeEach
	void setCaller() {
		final var request = new MockHttpServletRequest();
		request.addHeader(REFERENCE_HEADER, "ERRAND-42");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		CallingSystem.set("caremanagement");
		Identifier.set(Identifier.parse("joe01doe; type=adAccount"));
	}

	@AfterEach
	void resetRequest() {
		Identifier.remove();
		RequestContextHolder.resetRequestAttributes();
	}

	@Test
	void logReadsWritesOneRowPerObjectWithTheCaller() {
		final var decision = new AccessedObject(ELDERLY_CARE_SOL, DECISION, "17", PARTY_ID, null, null);

		accessLogService.logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, null), decision));

		verify(repositoryMock).saveAll(entitiesCaptor.capture());
		assertThat(entitiesCaptor.getValue())
			.extracting(AccessLogEntity::getMunicipalityId, AccessLogEntity::getAction, AccessLogEntity::getSource, AccessLogEntity::getObjectType,
				AccessLogEntity::getObjectId, AccessLogEntity::getPartyId, AccessLogEntity::getClientId, AccessLogEntity::getSentBy,
				AccessLogEntity::getSentByType, AccessLogEntity::getReference)
			.containsExactly(
				tuple(MUNICIPALITY_ID, READ, FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, "caremanagement", "joe01doe", "adAccount", "ERRAND-42"),
				tuple(MUNICIPALITY_ID, READ, ELDERLY_CARE_SOL, DECISION, "17", PARTY_ID, "caremanagement", "joe01doe", "adAccount", "ERRAND-42"));
	}

	@Test
	void logReadsWithoutObjectsDoesNotTouchTheDatabase() {
		accessLogService.logReads(MUNICIPALITY_ID, List.of());

		verifyNoInteractions(repositoryMock);
	}

	@Test
	void logReadsThatCannotBeWrittenWithholdsTheAnswer() {
		when(repositoryMock.saveAll(anyList())).thenThrow(new DataAccessResourceFailureException("down"));
		final var objects = List.of(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, null));

		assertThatThrownBy(() -> accessLogService.logReads(MUNICIPALITY_ID, objects))
			.isInstanceOf(ThrowableProblem.class)
			.hasFieldOrPropertyWithValue("status", SERVICE_UNAVAILABLE);
	}

	@Test
	void logWriteWritesTheRow() {
		final var calculation = new AccessedObject(FAMILY_CARE, CALCULATION, "7", PARTY_ID, "42", null);

		accessLogService.logWrite(MUNICIPALITY_ID, CREATE, calculation);

		verify(repositoryMock).save(entityCaptor.capture());
		assertThat(entityCaptor.getValue())
			.extracting(AccessLogEntity::getAction, AccessLogEntity::getObjectType, AccessLogEntity::getObjectId, AccessLogEntity::getServiceId, AccessLogEntity::getReference)
			.containsExactly(CREATE, CALCULATION, "7", "42", "ERRAND-42");
	}

	@Test
	void logWriteThatCannotBeWrittenLetsTheWriteStand(final CapturedOutput output) {
		when(repositoryMock.save(any())).thenThrow(new DataAccessResourceFailureException("down"));
		final var calculation = new AccessedObject(FAMILY_CARE, CALCULATION, "7", PARTY_ID, "42", null);

		accessLogService.logWrite(MUNICIPALITY_ID, CREATE, calculation);

		assertThat(output).contains("Could not log CREATE of FAMILY_CARE CALCULATION 7 by caremanagement with reference ERRAND-42");
	}

	@Test
	void logWriteThatCannotBeWrittenLogsTheCallerWithoutLineBreaks(final CapturedOutput output) {
		final var request = new MockHttpServletRequest();
		request.addHeader(REFERENCE_HEADER, "ERRAND-42\r\nforged line");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
		CallingSystem.set("caremanagement\nforged");
		when(repositoryMock.save(any())).thenThrow(new DataAccessResourceFailureException("down"));

		accessLogService.logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, CALCULATION, "7", PARTY_ID, "42", null));

		assertThat(output).contains("by caremanagementforged with reference ERRAND-42forged line");
	}

	@Test
	void getByObjectLeavesOutTheReference() {
		final var entity = createEntity();
		when(repositoryMock.findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(eq(MUNICIPALITY_ID), eq(FAMILY_CARE), eq(PERSON), eq(PARTY_ID), any()))
			.thenReturn(new PageImpl<>(List.of(entity), PageRequest.of(1, 10), 11));

		final var result = accessLogService.getByObject(MUNICIPALITY_ID, AccessLogObjectParameters.create().withSource("FAMILY_CARE").withType("PERSON").withId(PARTY_ID).withPage(2).withLimit(10));

		assertThat(result.accessLogEntries()).singleElement().satisfies(entry -> {
			assertThat(entry.getObjectId()).isEqualTo(PARTY_ID);
			assertThat(entry.getReference()).isNull();
		});
		assertThat(result.metaData().getPage()).isEqualTo(2);
		assertThat(result.metaData().getTotalRecords()).isEqualTo(11);
		verify(repositoryMock).findByMunicipalityIdAndSourceAndObjectTypeAndObjectId(MUNICIPALITY_ID, FAMILY_CARE, PERSON, PARTY_ID, PageRequest.of(1, 10, NEWEST_FIRST));
	}

	@Test
	void getByReferenceKeepsTheReference() {
		when(repositoryMock.findByMunicipalityIdAndReference(eq(MUNICIPALITY_ID), eq("ERRAND-42"), any())).thenReturn(new PageImpl<>(List.of(createEntity())));

		final var result = accessLogService.getByReference(MUNICIPALITY_ID, AccessLogReferenceParameters.create().withReference("ERRAND-42"));

		assertThat(result.accessLogEntries()).singleElement().extracting("reference").isEqualTo("ERRAND-42");
		verify(repositoryMock).findByMunicipalityIdAndReference(MUNICIPALITY_ID, "ERRAND-42", PageRequest.of(0, 100, NEWEST_FIRST));
	}

	@Test
	void getByUserKeepsTheReference() {
		when(repositoryMock.findByMunicipalityIdAndSentBy(eq(MUNICIPALITY_ID), eq("JOE01DOE"), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(createEntity())));

		final var result = accessLogService.getByUser(MUNICIPALITY_ID, AccessLogUserParameters.create().withUser("JOE01DOE"));

		assertThat(result.accessLogEntries()).singleElement().extracting("reference").isEqualTo("ERRAND-42");
	}

	private static AccessLogEntity createEntity() {
		return AccessLogEntity.create()
			.withCreated(OffsetDateTime.now())
			.withMunicipalityId(MUNICIPALITY_ID)
			.withAction(READ)
			.withSource(FAMILY_CARE)
			.withObjectType(PERSON)
			.withObjectId(PARTY_ID)
			.withPartyId(PARTY_ID)
			.withClientId("caremanagement")
			.withSentBy("joe01doe")
			.withSentByType("adAccount")
			.withReference("ERRAND-42");
	}

	@Test
	void logReadsWritesAnObjectGivenOutTwiceOnce() {
		final var person = new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, null);

		accessLogService.logReads(MUNICIPALITY_ID, List.of(person, person));

		verify(repositoryMock).saveAll(entitiesCaptor.capture());
		assertThat(entitiesCaptor.getValue()).hasSize(1);
	}

	@Test
	void logWriteWithoutAnIdFromLifecareWritesNoRow(final CapturedOutput output) {
		accessLogService.logWrite(MUNICIPALITY_ID, CREATE, new AccessedObject(FAMILY_CARE, CALCULATION, null, PARTY_ID, "42", null));

		verifyNoInteractions(repositoryMock);
		assertThat(output).contains("Could not log CREATE of FAMILY_CARE CALCULATION by caremanagement with reference ERRAND-42: Lifecare answered without an id");
	}

	@Test
	void logReadsLeavesOutAnObjectWithoutAnId(final CapturedOutput output) {
		final var withId = new AccessedObject(FAMILY_CARE, CALCULATION, "7", PARTY_ID, null, null);
		final var withoutId = new AccessedObject(FAMILY_CARE, CONTACT, null, PARTY_ID, null, null);

		accessLogService.logReads(MUNICIPALITY_ID, List.of(withId, withoutId));

		verify(repositoryMock).saveAll(entitiesCaptor.capture());
		assertThat(entitiesCaptor.getValue()).extracting(AccessLogEntity::getObjectId).containsExactly("7");
		assertThat(output).contains("Could not log READ of FAMILY_CARE CONTACT by caremanagement with reference ERRAND-42: Lifecare answered without an id");
	}

	@Test
	void logReadsWithOnlyObjectsWithoutAnIdDoesNotTouchTheDatabase() {
		accessLogService.logReads(MUNICIPALITY_ID, List.of(new AccessedObject(FAMILY_CARE, CONTACT, null, PARTY_ID, null, null)));

		verifyNoInteractions(repositoryMock);
	}
}
