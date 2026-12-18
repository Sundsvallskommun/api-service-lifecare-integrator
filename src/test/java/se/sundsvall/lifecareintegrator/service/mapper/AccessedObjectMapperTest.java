package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import se.sundsvall.lifecareintegrator.api.model.common.Decision;
import se.sundsvall.lifecareintegrator.api.model.familycare.Actualisation;
import se.sundsvall.lifecareintegrator.api.model.familycare.Calculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.CalculationPerson;
import se.sundsvall.lifecareintegrator.api.model.familycare.CaseService;
import se.sundsvall.lifecareintegrator.api.model.familycare.Contact;
import se.sundsvall.lifecareintegrator.api.model.familycare.Execution;
import se.sundsvall.lifecareintegrator.api.model.familycare.FamilyCareDecisionDetails;
import se.sundsvall.lifecareintegrator.api.model.familycare.Investigation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationMember;
import se.sundsvall.lifecareintegrator.api.model.familycare.Payment;
import se.sundsvall.lifecareintegrator.api.model.familycare.RelatedPerson;
import se.sundsvall.lifecareintegrator.api.model.familycare.ResourceAllocation;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessSource;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.ACTUALISATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CONTACT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DOCUMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.EXECUTION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.INVESTIGATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PERSON;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.RESOURCE_ALLOCATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.CALCULATION_PROPOSAL;

class AccessedObjectMapperTest {

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final String RELATED_PARTY_ID = "22222222-5798-11e9-ae24-57fa13b361e2";

	@ParameterizedTest
	@CsvSource({
		"ELDERLY_CARE, SOL, ELDERLY_CARE_SOL",
		"ELDERLY_CARE, LSS, ELDERLY_CARE_LSS",
		"ELDERLY_CARE, SFB, ELDERLY_CARE_LSS"
	})
	void toDecisionObjectsForAnElderlyCareDecision(final String source, final String law, final AccessSource expectedSource) {
		final var decision = Decision.create().withSource(source).withLaw(law).withDecisionId("17");

		final var result = AccessedObjectMapper.toDecisionObjects(List.of(decision), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(expectedSource, DECISION, "17", PARTY_ID, null, null));
	}

	@Test
	void toDecisionObjectsForAFamilyCareDecisionAddsItsPersonsWithAPartyId() {
		final var decision = Decision.create().withSource("FAMILY_CARE").withDecisionId("3")
			.withFamilyCareDetails(FamilyCareDecisionDetails.create().withServiceId(42).withPersons(List.of(
				RelatedPerson.create().withPartyId(RELATED_PARTY_ID).withName("Kalle"),
				RelatedPerson.create().withName("Without party id"))));

		final var result = AccessedObjectMapper.toDecisionObjects(List.of(decision), PARTY_ID);

		assertThat(result).containsExactly(
			new AccessedObject(FAMILY_CARE, DECISION, "3", PARTY_ID, "42", null),
			new AccessedObject(FAMILY_CARE, PERSON, RELATED_PARTY_ID, PARTY_ID, null, null));
	}

	@Test
	void toActualisationObjects() {
		final var result = AccessedObjectMapper.toActualisationObjects(List.of(
			Actualisation.create().withId(1).withServiceId(42),
			Actualisation.create().withId(2)), PARTY_ID);

		assertThat(result).containsExactly(
			new AccessedObject(FAMILY_CARE, ACTUALISATION, "1", PARTY_ID, "42", null),
			new AccessedObject(FAMILY_CARE, ACTUALISATION, "2", PARTY_ID, null, null));
	}

	@Test
	void toNormCalculationObjectsLogOnTheApplicantAndAddTheMembersWithAPartyId() {
		final var calculation = NormCalculation.create().withCalculationId(30).withServiceId(42).withMembers(List.of(
			NormCalculationMember.create().withRole("applicant").withPartyId(PARTY_ID),
			NormCalculationMember.create().withRole("child").withPartyId(RELATED_PARTY_ID),
			NormCalculationMember.create().withName("Without party id")));

		assertThat(AccessedObjectMapper.toNormCalculationObject(calculation)).isEqualTo(new AccessedObject(FAMILY_CARE, CALCULATION, "30", PARTY_ID, "42", null));
		assertThat(AccessedObjectMapper.toNormCalculationMemberObjects(calculation)).containsExactly(
			new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, null),
			new AccessedObject(FAMILY_CARE, PERSON, RELATED_PARTY_ID, PARTY_ID, null, null));
	}

	@Test
	void toNormCalculationObjectsWithoutMembers() {
		final var calculation = NormCalculation.create().withCalculationId(30);

		assertThat(AccessedObjectMapper.toNormCalculationObject(calculation)).isEqualTo(new AccessedObject(FAMILY_CARE, CALCULATION, "30", null, null, null));
		assertThat(AccessedObjectMapper.toNormCalculationMemberObjects(calculation)).isEmpty();
	}

	@Test
	void toCalculationObjectsAddsItsPersonsWithAPartyId() {
		final var calculation = Calculation.create().withId(5).withServiceId(42).withPersons(List.of(
			CalculationPerson.create().withPartyId(RELATED_PARTY_ID),
			CalculationPerson.create().withName("Without party id")));

		final var result = AccessedObjectMapper.toCalculationObjects(List.of(calculation), PARTY_ID);

		assertThat(result).containsExactly(
			new AccessedObject(FAMILY_CARE, CALCULATION, "5", PARTY_ID, "42", null),
			new AccessedObject(FAMILY_CARE, PERSON, RELATED_PARTY_ID, PARTY_ID, null, null));
	}

	@Test
	void toPaymentObjects() {
		final var result = AccessedObjectMapper.toPaymentObjects(List.of(Payment.create().withId(7).withServiceId(42)), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, PAYMENT, "7", PARTY_ID, "42", null));
	}

	@Test
	void toInvestigationObjectsLogsOnlyTheInvestigation() {
		final var investigation = Investigation.create().withId(8).withPersons(List.of(RelatedPerson.create().withName("Name only")));

		final var result = AccessedObjectMapper.toInvestigationObjects(List.of(investigation), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, INVESTIGATION, "8", PARTY_ID, null, null));
	}

	@Test
	void toServiceObjectsUsesTheIdAsServiceId() {
		final var result = AccessedObjectMapper.toServiceObjects(List.of(CaseService.create().withId(42)), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, SERVICE, "42", PARTY_ID, "42", null));
	}

	@Test
	void toExecutionObjects() {
		final var result = AccessedObjectMapper.toExecutionObjects(List.of(Execution.create().withId(9)), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, EXECUTION, "9", PARTY_ID, null, null));
	}

	@Test
	void toResourceAllocationObjects() {
		final var result = AccessedObjectMapper.toResourceAllocationObjects(List.of(ResourceAllocation.create().withId(10).withServiceId(42)), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, RESOURCE_ALLOCATION, "10", PARTY_ID, "42", null));
	}

	@Test
	void toContactObjects() {
		final var result = AccessedObjectMapper.toContactObjects(List.of(Contact.create().withId("c-1")), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, CONTACT, "c-1", PARTY_ID, null, null));
	}

	@Test
	void toFamilyCareObjectWithoutIdKeepsTheIdEmpty() {
		final var result = AccessedObjectMapper.toActualisationObjects(List.of(Actualisation.create()), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, ACTUALISATION, null, PARTY_ID, null, null));
	}

	@Test
	void toCalculationObjectsWithoutPersons() {
		final var result = AccessedObjectMapper.toCalculationObjects(List.of(Calculation.create().withId(5)), PARTY_ID);

		assertThat(result).containsExactly(new AccessedObject(FAMILY_CARE, CALCULATION, "5", PARTY_ID, null, null));
	}

	@Test
	void toFamilyCareObjectNamedByAProfessionalWebCall() {
		assertThat(AccessedObjectMapper.toFamilyCareObject(DECISION, 9L, "42")).isEqualTo(new AccessedObject(FAMILY_CARE, DECISION, "9", null, "42", null));
	}

	@Test
	void toDocumentObject() {
		assertThat(AccessedObjectMapper.toDocumentObject("doc-1")).isEqualTo(new AccessedObject(FAMILY_CARE, DOCUMENT, "doc-1", null, null, null));
	}

	@Test
	void toPersonObjectWithView() {
		assertThat(AccessedObjectMapper.toPersonObject(PARTY_ID, PARTY_ID, CALCULATION_PROPOSAL))
			.isEqualTo(new AccessedObject(FAMILY_CARE, PERSON, PARTY_ID, PARTY_ID, null, CALCULATION_PROPOSAL));
	}
}
