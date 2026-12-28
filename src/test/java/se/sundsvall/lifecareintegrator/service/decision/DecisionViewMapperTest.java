package se.sundsvall.lifecareintegrator.service.decision;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReason;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionType;
import se.sundsvall.lifecareintegrator.api.model.familycare.SavedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionReason;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionFixtures.read;

class DecisionViewMapperTest {

	private static final String SAVED = """
		{
		  "decisionId": 98, "serviceId": 24, "decisionCode": 153, "decisionType": 0, "date": "2026-09-23",
		  "fromDate": "2026-09-01", "toDate": "2026-09-30", "reasonCode": 19,
		  "reason": "Arbetar deltid ofrivilligt, otillräcklig inkomst", "decisionMaker": "TEST",
		  "decisionMakerName": "Test Handläggare", "amount": 3000,
		  "decisionPersons": [{"personId": "19880209T050", "name": "Testsson, Test", "coApplicant": false, "personIdFormatted": "880209-T050"}],
		  "type": {"code": 153, "type": 10}, "message": "<p>Beslut</p>", "lockedMessage": false
		}""";

	@Test
	void showsTheSavedDecisionAsLifecareHasItWithoutThePersonnummer() {
		assertThat(DecisionViewMapper.toSavedDecision(read(SAVED, LifecareDecision.class))).isEqualTo(SavedDecision.create()
			.withId(98)
			.withDecisionTypeCode(153)
			.withCategory(0)
			.withDate("2026-09-23")
			.withPeriodFrom("2026-09-01")
			.withPeriodTo("2026-09-30")
			.withAmount(new BigDecimal("3000"))
			.withReasonCode(19)
			.withReason("Arbetar deltid ofrivilligt, otillräcklig inkomst")
			.withMessage("<p>Beslut</p>")
			.withLocked(false));
	}

	@Test
	void showsTheCoApplicantsReason() {
		final var json = (ObjectNode) JSON.readTree(SAVED);
		json.put("reasonCodeCoApplicant", 2).put("reasonCoApplicant", "Arbetslös, väntar på ersättning/stöd");
		final var saved = JSON.treeToValue(json, LifecareDecision.class);

		final var decision = DecisionViewMapper.toSavedDecision(saved);

		assertThat(decision.getCoApplicantReasonCode()).isEqualTo(2);
		assertThat(decision.getCoApplicantReason()).isEqualTo("Arbetslös, väntar på ersättning/stöd");
	}

	@Test
	void readsLifecaresEmptyValuesAsAbsent() {
		final var decision = DecisionViewMapper.toSavedDecision(read("""
			{"decisionId": 7, "decisionCode": 161, "decisionType": 9, "date": "", "fromDate": "", "toDate": null,
			 "reasonCode": 0, "reason": "", "reasonCodeCoApplicant": "", "reasonCoApplicant": "", "message": null, "lockedMessage": true}""", LifecareDecision.class));

		assertThat(decision).isEqualTo(SavedDecision.create()
			.withId(7)
			.withDecisionTypeCode(161)
			.withCategory(9)
			.withDate("")
			.withAmount(BigDecimal.ZERO)
			.withLocked(true));
		assertThat(DecisionViewMapper.toSavedDecision(read("{}", LifecareDecision.class))).isEqualTo(SavedDecision.create()
			.withDate("")
			.withAmount(BigDecimal.ZERO)
			.withLocked(false));
	}

	@Test
	void listsTheActiveDecisionTypesInLifecaresOrderWithTheirCategory() {
		final var types = DecisionViewMapper.toDecisionTypes(read("""
			{"decisionTypes": [
			  {"code": 152, "name": "avslag", "type": 10, "isActive": true, "requiresFromDate": false, "requiresToDate": false},
			  {"code": 153, "name": "bifall", "type": 0, "isActive": true, "requiresFromDate": true, "requiresToDate": true},
			  {"code": 161, "name": "EK Återkrav", "type": 9, "isActive": true, "requiresFromDate": false, "requiresToDate": false},
			  {"code": 9, "name": "Utgången", "type": 9, "isActive": false, "requiresFromDate": false, "requiresToDate": false}
			]}""", LifecareDecisionProposal.class));

		assertThat(types).containsExactly(
			DecisionType.create().withCode(152).withName("avslag").withCategory(10),
			DecisionType.create().withCode(153).withName("bifall").withCategory(0),
			DecisionType.create().withCode(161).withName("EK Återkrav").withCategory(9));
		assertThat(DecisionViewMapper.toDecisionTypes(new LifecareDecisionProposal(null, null, null))).isEmpty();
	}

	@Test
	void listsTheReasonsUnderTheHeadingEachSitsIn() {
		final var reasons = DecisionViewMapper.toDecisionReasons(JSON.readValue("""
			[
			  {"header": "Arbetar deltid, ofrivilligt", "name": "Arbetar deltid, ofrivilligt", "reasonCode": null,
			   "options": [{"header": "", "name": "Arbetar deltid ofrivilligt, otillräcklig inkomst", "reasonCode": 19, "options": []}]},
			  {"header": "", "name": "Rubrik utan header", "reasonCode": null,
			   "options": [{"header": "", "name": "Underrubrik", "reasonCode": null,
			     "options": [{"header": "", "name": "Djup orsak", "reasonCode": 21, "options": []}]}]},
			  {"header": "Egen", "name": "Orsak med egen header", "reasonCode": 22,
			   "options": [{"header": null, "name": "Barn", "reasonCode": 23}]}
			]""", new TypeReference<List<LifecareDecisionReason>>() {}));

		assertThat(reasons).containsExactly(
			DecisionReason.create().withCode(19).withName("Arbetar deltid ofrivilligt, otillräcklig inkomst").withHeader("Arbetar deltid, ofrivilligt"),
			DecisionReason.create().withCode(21).withName("Djup orsak").withHeader("Underrubrik"),
			DecisionReason.create().withCode(22).withName("Orsak med egen header").withHeader("Egen"),
			DecisionReason.create().withCode(23).withName("Barn").withHeader("Egen"));
		assertThat(DecisionViewMapper.toDecisionReasons(List.of())).isEmpty();
	}
}
