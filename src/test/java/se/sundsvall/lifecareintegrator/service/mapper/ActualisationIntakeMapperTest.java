package se.sundsvall.lifecareintegrator.service.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.common.Lookup;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.ActualisationType;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateActualisationIntakeRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.Organization;
import se.sundsvall.lifecareintegrator.api.model.familycare.ProposalCase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

class ActualisationIntakeMapperTest {

	private static final String PARTY_ID = "81471222-5798-11e9-ae24-57fa13b361e1";
	private static final LocalDate DATE = LocalDate.of(2026, 5, 1);
	private static final int SERVICE_TYPE = 50;
	private static final int INVESTIGATION_TYPE = 60;

	@Test
	void toCreateActualisationRequest() {
		final var result = ActualisationIntakeMapper.toCreateActualisationRequest(intake(), proposal(type()), "cw-1");

		assertThat(result.getPartyId()).isEqualTo(PARTY_ID);
		assertThat(result.getDate()).isEqualTo(DATE);
		assertThat(result.getCaseworkerId()).isEqualTo("cw-1");
		assertThat(result.getTypeId()).isEqualTo(2);
		assertThat(result.getReasonId()).isEqualTo(21);
		assertThat(result.getFromWhoId()).isEqualTo(31);
		assertThat(result.getOrganisationId()).isEqualTo(41);
		assertThat(result.getOrganisationUnitId()).isEqualTo("unit-41");
		assertThat(result.getSpecifiesId()).isNull();
		assertThat(result.getWorkingStatusId()).isNull();
		assertThat(result.getServiceId()).isNull();
		assertThat(result.getInvestigationId()).isNull();
	}

	@Test
	void toCreateActualisationRequestComparesNamesTrimmedIgnoringCase() {
		final var intake = intake()
			.withTypeName("  ek nyansökan digital ekonomiskt bistånd ")
			.withReasonName("EKONOMISKT BISTÅND")
			.withFromWhoName(" den enskilde")
			.withOrganisationName("ekonomiskt bistånd ");

		final var result = ActualisationIntakeMapper.toCreateActualisationRequest(intake, proposal(type()), null);

		assertThat(result.getTypeId()).isEqualTo(2);
		assertThat(result.getReasonId()).isEqualTo(21);
		assertThat(result.getFromWhoId()).isEqualTo(31);
		assertThat(result.getOrganisationId()).isEqualTo(41);
		assertThat(result.getCaseworkerId()).isNull();
	}

	@Test
	void toCreateActualisationRequestSetsSpecifyTypeAndNamedWorkingStatusWhenTheTypeAsksForThem() {
		final var type = type().withSpecifyTypeMandatory(true).withWorkingStatus(true);

		final var result = ActualisationIntakeMapper.toCreateActualisationRequest(intake(), proposal(type), null);

		assertThat(result.getSpecifiesId()).isEqualTo(71);
		assertThat(result.getWorkingStatusId()).isEqualTo(81);
	}

	@Test
	void toCreateActualisationRequestLinksTheFirstAcceptedService() {
		final var result = ActualisationIntakeMapper.toCreateActualisationRequest(intake().withLinkExistingCases(true), proposal(type()), null);

		assertThat(result.getServiceId()).isEqualTo(102);
		assertThat(result.getInvestigationId()).isNull();
	}

	@Test
	void toCreateActualisationRequestLinksAnAcceptedInvestigationWhenNoServiceIsAccepted() {
		final var type = type().withServiceTypes(List.of());

		final var result = ActualisationIntakeMapper.toCreateActualisationRequest(intake().withLinkExistingCases(true), proposal(type), null);

		assertThat(result.getServiceId()).isNull();
		assertThat(result.getInvestigationId()).isEqualTo(201);
	}

	@ParameterizedTest
	@MethodSource("missingNames")
	void toCreateActualisationRequestRefusesANameLifecareLacks(final UnaryOperator<CreateActualisationIntakeRequest> change, final String detail) {
		final var intake = change.apply(intake());
		final var proposal = proposal(type());

		assertThatThrownBy(() -> ActualisationIntakeMapper.toCreateActualisationRequest(intake, proposal, null))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(UNPROCESSABLE_CONTENT);
				assertThat(problem.getDetail()).isEqualTo(detail);
			});
	}

	@Test
	void toCreateActualisationRequestWithoutProposalRefusesTheType() {
		final var intake = intake();

		assertThatThrownBy(() -> ActualisationIntakeMapper.toCreateActualisationRequest(intake, null, null))
			.isInstanceOfSatisfying(ThrowableProblem.class,
				problem -> assertThat(problem.getDetail()).isEqualTo("Lifecare offers no actualisation type named 'EK Nyansökan Digital Ekonomiskt bistånd'"));
	}

	private static Stream<Arguments> missingNames() {
		return Stream.of(
			Arguments.of((UnaryOperator<CreateActualisationIntakeRequest>) intake -> intake.withTypeName("Okänd"), "Lifecare offers no actualisation type named 'Okänd'"),
			Arguments.of((UnaryOperator<CreateActualisationIntakeRequest>) intake -> intake.withReasonName("Okänd"), "Lifecare offers no actualisation reason named 'Okänd'"),
			Arguments.of((UnaryOperator<CreateActualisationIntakeRequest>) intake -> intake.withFromWhoName("Okänd"), "Lifecare offers no actualisation from-who value named 'Okänd'"),
			Arguments.of((UnaryOperator<CreateActualisationIntakeRequest>) intake -> intake.withOrganisationName("Okänd"), "Lifecare offers no actualisation organisation named 'Okänd'"));
	}

	private static CreateActualisationIntakeRequest intake() {
		return CreateActualisationIntakeRequest.create()
			.withPartyId(PARTY_ID)
			.withDate(DATE)
			.withTypeName("EK Nyansökan Digital Ekonomiskt bistånd")
			.withReasonName("Ekonomiskt bistånd")
			.withFromWhoName("Den enskilde")
			.withOrganisationName("Ekonomiskt bistånd");
	}

	/** The wanted entries come second, so a match that falls back to the first entry fails. */
	private static ActualisationType type() {
		return ActualisationType.create()
			.withId(2)
			.withName("EK Nyansökan Digital Ekonomiskt bistånd")
			.withReasons(List.of(lookup(20, "Annat"), lookup(21, "Ekonomiskt bistånd")))
			.withFromWho(List.of(lookup(30, "Anhörig"), lookup(31, "Den enskilde")))
			.withServiceTypes(List.of(lookup(SERVICE_TYPE, "Ekonomiskt bistånd")))
			.withInvestigationTypes(List.of(lookup(INVESTIGATION_TYPE, "Utredning")));
	}

	private static ActualisationProposal proposal(final ActualisationType type) {
		return ActualisationProposal.create()
			.withActualisationTypes(List.of(ActualisationType.create().withId(1).withName("Annan typ"), type))
			.withOrganizations(List.of(
				Organization.create().withId(40).withUnitId("unit-40").withName("Annan organisation"),
				Organization.create().withId(41).withUnitId("unit-41").withName("Ekonomiskt bistånd")))
			.withSpecifyTypes(List.of(lookup(71, "Specificering")))
			.withWorkingStatus(List.of(lookup(0, null), lookup(81, "Arbetssökande")))
			.withServices(List.of(
				ProposalCase.create().withId(101).withType(99),
				ProposalCase.create().withId(102).withType(SERVICE_TYPE)))
			.withInvestigations(List.of(ProposalCase.create().withId(201).withType(INVESTIGATION_TYPE)));
	}

	private static Lookup lookup(final int id, final String name) {
		return Lookup.create().withId(id).withName(name);
	}
}
