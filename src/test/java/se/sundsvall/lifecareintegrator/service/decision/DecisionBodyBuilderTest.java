package se.sundsvall.lifecareintegrator.service.decision;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.CO_APPLICANT_REASON_REQUIRED;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.CO_APPLICANT_WITHOUT_ID;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.LOCKED;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.NOTHING_TO_PROTECT;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.NO_DECISION;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.PERIOD_REQUIRED;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.TYPE_CHANGED;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.UNKNOWN_DECISION_MAKER;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.UNKNOWN_TYPE;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.buildCreate;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.buildUpdate;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.DECISION_MAKER;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.capturedCreateBody;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.capturedUpdateBody;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.createProposal;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.grant;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.read;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.refusal;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.savedDecision;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.updateProposal;

class DecisionBodyBuilderTest {

	private static void assertRefused(final Runnable call, final String detail) {
		assertProblem(catchThrowable(call::run), UNPROCESSABLE_CONTENT, detail);
	}

	private static void assertProblem(final Throwable thrown, final HttpStatus status, final String detail) {
		assertThat(thrown).isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
			assertThat(problem.getStatus()).isEqualTo(status);
			assertThat(problem.getDetail()).isEqualTo(detail);
		});
	}

	/** The proposal with a co-applicant added to the household, a copy of the applicant with another personId. */
	private static LifecareDecisionProposal withCoApplicant(final String personId) {
		final var proposal = createProposal();
		final var coApplicant = read("""
			{"decisionId": 0, "personId": %s, "name": "Jeppson, Test", "coApplicant": true, "included": false, "personIdFormatted": "900112-T239"}
			""".formatted(personId), LifecareDecisionPerson.class);
		final var persons = new ArrayList<>(proposal.getDecision().getDecisionPersons());
		persons.add(coApplicant);
		proposal.getDecision().setDecisionPersons(persons);
		return proposal;
	}

	private static LifecareDecisionProposal withType(final String json) {
		final var proposal = createProposal();
		final var types = new ArrayList<>(proposal.getDecisionTypes());
		types.add(read(json, LifecareDecisionType.class));
		proposal.setDecisionTypes(types);
		return proposal;
	}

	// Decision/Create

	@Test
	void createTurnsTheCapturedProposalIntoExactlyTheCapturedBody() {
		final var body = buildCreate(createProposal(), grant(), DECISION_MAKER);

		assertThat(toTree(body)).isEqualTo(capturedCreateBody());
	}

	@Test
	void createNamesTheCaseworkerWhateverTheCaseOfTheirSignature() {
		final var body = buildCreate(createProposal(), grant(), "test");

		assertThat(body.getDecisionMaker()).isEqualTo("TEST");
		assertThat(body.getOtherFields()).containsEntry("decisionMakerTitle", "Testhandläggare");
		// A blank decision leaves the name to Lifecare.
		assertThat(body.getOtherFields()).containsEntry("decisionMakerName", null);
	}

	@Test
	void createRefusesADecisionMakerLifecareDoesNotKnowNeverFallingBack() {
		assertRefused(() -> buildCreate(createProposal(), grant(), "oli09bor"), UNKNOWN_DECISION_MAKER.formatted("oli09bor"));
		assertRefused(() -> buildCreate(createProposal(), grant(), null), UNKNOWN_DECISION_MAKER.formatted((Object) null));
	}

	@Test
	void createSavesAnyActiveTypeWhateverItsCategory() {
		final var proposal = withType("""
			{"code": 161, "name": "EK Återkrav Ekonomiskt bistånd, grundbeslut", "type": 9, "isActive": true, "requiresFromDate": false, "requiresToDate": false}
			""");

		final var body = buildCreate(proposal, grant().withDecisionTypeCode(161), DECISION_MAKER);

		assertThat(body.getDecisionCode()).isEqualTo(161);
	}

	@Test
	void createRefusesAnInactiveOrUnknownType() {
		final var proposal = withType("""
			{"code": 9, "name": "Utgången", "type": 0, "isActive": false}
			""");

		assertRefused(() -> buildCreate(proposal, grant().withDecisionTypeCode(9), DECISION_MAKER), UNKNOWN_TYPE.formatted(9));
		assertRefused(() -> buildCreate(createProposal(), grant().withDecisionTypeCode(4711), DECISION_MAKER), UNKNOWN_TYPE.formatted(4711));
	}

	@Test
	void createNamesTheCoApplicantAndTheirReasonAsTheWebAppDoes() {
		final var body = buildCreate(withCoApplicant("\"19850101T222\""), grant().withCoApplicantReasonCode(1), DECISION_MAKER);

		assertThat(body.getCoApplicant()).isEqualTo("19850101T222");
		assertThat(body.getReasonCode()).isEqualTo(16);
		assertThat(body.getReasonCodeCoApplicant()).isEqualTo(1);
		assertThat(body.getDecisionPersons()).extracting(LifecareDecisionPerson::getCoApplicant, LifecareDecisionPerson::getIncluded)
			.containsExactly(tuple(false, true), tuple(true, true));
	}

	@Test
	void createRefusesACoApplicantWithoutAReasonWhenTheApplicantHasOne() {
		assertRefused(() -> buildCreate(withCoApplicant("\"19850101T222\""), grant(), DECISION_MAKER), CO_APPLICANT_REASON_REQUIRED);
	}

	@Test
	void createTakesACoApplicantWithoutAReasonWhenTheDecisionHasNone() {
		final var body = buildCreate(withCoApplicant("\"19850101T222\""), refusal(), DECISION_MAKER);

		assertThat(body.getCoApplicant()).isEqualTo("19850101T222");
		assertThat(toTree(body).get("reasonCodeCoApplicant").stringValue()).isEmpty();
	}

	@Test
	void createRefusesACoApplicantLifecareGivesNoPersonnummer() {
		assertRefused(() -> buildCreate(withCoApplicant("null"), grant().withCoApplicantReasonCode(1), DECISION_MAKER), CO_APPLICANT_WITHOUT_ID);
		assertRefused(() -> buildCreate(withCoApplicant("\"\""), grant().withCoApplicantReasonCode(1), DECISION_MAKER), CO_APPLICANT_WITHOUT_ID);
	}

	@Test
	void createIgnoresACoApplicantReasonWithoutACoApplicant() {
		final var body = toTree(buildCreate(createProposal(), grant().withCoApplicantReasonCode(1), DECISION_MAKER));

		assertThat(body.get("coApplicant").stringValue()).isEqualTo("NOONE");
		assertThat(body.get("reasonCodeCoApplicant").stringValue()).isEmpty();
	}

	@Test
	void createRefusesAGrantWithoutThePeriodItsTypeRequiresButTakesARefusalWithoutOne() {
		assertRefused(() -> buildCreate(createProposal(), grant().withPeriodFrom(null), DECISION_MAKER), PERIOD_REQUIRED);
		assertRefused(() -> buildCreate(createProposal(), grant().withPeriodTo(null), DECISION_MAKER), PERIOD_REQUIRED);

		final var body = toTree(buildCreate(createProposal(), refusal().withMessage(null), DECISION_MAKER));

		assertThat(body.get("decisionCode").asInt()).isEqualTo(152);
		assertThat(body.get("fromDate").stringValue()).isEmpty();
		assertThat(body.get("reasonCode").stringValue()).isEmpty();
		assertThat(body.get("amount").asInt()).isZero();
		assertThat(body.get("message").isNull()).isTrue();
	}

	@Test
	void createCarriesTheDateAFractionalAmountAndWriteProtection() {
		final var request = grant()
			.withDate(LocalDate.parse("2026-09-24"))
			.withAmount(new BigDecimal("7900.50"))
			.withMessage("<p>x</p>")
			.withWriteProtect(true);

		final var body = buildCreate(createProposal(), request, DECISION_MAKER);

		assertThat(body.getDate()).isEqualTo("2026-09-24");
		assertThat(body.getAmount()).isEqualTo(new BigDecimal("7900.5"));
		assertThat(body.getLockedMessage()).isTrue();
		assertThat(body.getOtherFields()).doesNotContainKey("sharedCustody");
	}

	@Test
	void createWithoutAnAmountSavesZero() {
		assertThat(toTree(buildCreate(createProposal(), grant().withAmount(null), DECISION_MAKER)).get("amount").asInt()).isZero();
	}

	@Test
	void createRefusesAProposalWithoutADecision() {
		final var proposal = createProposal();
		proposal.setDecision(null);

		assertProblem(catchThrowable(() -> buildCreate(proposal, grant(), DECISION_MAKER)), BAD_GATEWAY, NO_DECISION);
	}

	@Test
	void createLeavesOutATitleLifecareDoesNotGive() {
		final var proposal = createProposal();
		proposal.getDecisionMakers().get(1).setTitle(null);

		assertThat(buildCreate(proposal, grant(), DECISION_MAKER).getOtherFields()).doesNotContainKey("decisionMakerTitle");
	}

	// Decision/Update

	@Test
	void updateTurnsTheSavedDecisionIntoExactlyTheCapturedBody() {
		final var body = buildUpdate(savedDecision(), updateProposal(), refusal(), DECISION_MAKER);

		assertThat(toTree(body)).isEqualTo(capturedUpdateBody());
	}

	@Test
	void updateCarriesTheChangedMessageAndNamesTheCaseworkerWhoSavedIt() {
		final var body = buildUpdate(savedDecision(), updateProposal(), refusal().withMessage("<p>Nytt</p>"), "test");

		assertThat(body.getMessage()).isEqualTo("<p>Nytt</p>");
		assertThat(body.getDecisionMaker()).isEqualTo("TEST");
		assertThat(body.getOtherFields()).containsEntry("decisionMakerName", "Test Handläggare");
		assertThat(body.getType().getOtherFields()).containsEntry("reasons", List.of());
	}

	@Test
	void updateRefusesADecisionWhoseMessageLifecareHasLocked() {
		final var saved = savedDecision();
		saved.setLockedMessage(true);

		assertRefused(() -> buildUpdate(saved, updateProposal(), refusal(), DECISION_MAKER), LOCKED);
	}

	@Test
	void updateRefusesToChangeTheTypeOfASavedDecision() {
		final var request = grant().withAmount(BigDecimal.ZERO).withReasonCode(null);

		assertRefused(() -> buildUpdate(savedDecision(), updateProposal(), request, DECISION_MAKER), TYPE_CHANGED);
	}

	@Test
	void updateSendsNoTypeWhenTheDecisionHasNone() {
		final var saved = savedDecision();
		saved.setType(null);

		assertThat(toTree(buildUpdate(saved, updateProposal(), refusal(), DECISION_MAKER)).get("type").isNull()).isTrue();
	}

	// Write protection

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {
		"   ", "<p></p>", "<p>&nbsp;</p>", "<p><br></p>"
	})
	void writeProtectIsRefusedWithoutAMessage(final String message) {
		assertRefused(() -> buildCreate(createProposal(), grant().withMessage(message).withWriteProtect(true), DECISION_MAKER), NOTHING_TO_PROTECT);
	}

	@Test
	void writeProtectLocksAMessageWithText() {
		assertThat(buildCreate(createProposal(), grant().withMessage("<p>Beslut</p>").withWriteProtect(true), DECISION_MAKER).getLockedMessage()).isTrue();
	}

	@Test
	void anUnprotectedDecisionNeedsNoMessageAndKeepsLifecaresFlag() {
		assertThat(buildCreate(createProposal(), grant().withMessage(null), DECISION_MAKER).getLockedMessage()).isFalse();
		assertThat(buildCreate(createProposal(), grant().withMessage(null).withWriteProtect(null), DECISION_MAKER).getLockedMessage()).isFalse();
	}
}
