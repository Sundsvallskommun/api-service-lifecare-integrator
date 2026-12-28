package se.sundsvall.lifecareintegrator.service.decision;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Consumer;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static tools.jackson.core.StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN;
import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;
import static tools.jackson.databind.MapperFeature.SORT_CREATOR_PROPERTIES_FIRST;

/** Lifecare captures (made-up persons) read the way the integration reads them. */
final class DecisionFixtures {

	static final String DECISION_MAKER = "RPA_031DEV";

	static final String MESSAGE = "<p style=\"font-family: 'Times New Roman'; font-size: 12pt;\">Din ans&ouml;kan om f&ouml;rs&ouml;rjningsst&ouml;d enligt 12 Kap 1&sect; SoL&nbsp; Socialtj&auml;nstlagen f&ouml;r period xx-xx har avslagits/delvis avslagits.</p>";

	static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.enable(USE_BIG_DECIMAL_FOR_FLOATS)
		.enable(WRITE_BIGDECIMAL_AS_PLAIN)
		.disable(SORT_CREATOR_PROPERTIES_FIRST)
		.build();

	private DecisionFixtures() {}

	/** Lifecare's GetProposalForService answer for a new decision, 2026-09-23. */
	static LifecareDecisionProposal createProposal() {
		return JSON.readValue(readFixture("decision-create-proposal.json"), LifecareDecisionProposal.class);
	}

	/** {@link #createProposal()} with its JSON changed first. */
	static LifecareDecisionProposal createProposal(final Consumer<ObjectNode> change) {
		return readChanged("decision-create-proposal.json", change, LifecareDecisionProposal.class);
	}

	/** The Decision/Create body Lifecare's web app sent for {@link #grant()}, 2026-09-23. */
	static JsonNode capturedCreateBody() {
		return JSON.readTree(readFixture("decision-create.json"));
	}

	/** The proposal read for a change: only its decision types and decision makers are used. */
	static LifecareDecisionProposal updateProposal() {
		return JSON.readValue(readFixture("decision-update-proposal.json"), LifecareDecisionProposal.class);
	}

	/** Lifecare's GetDecision answer for decision 98, 2026-09-23. */
	static LifecareDecision savedDecision() {
		return JSON.readValue(readFixture("decision-update-saved.json"), LifecareDecision.class);
	}

	/** {@link #savedDecision()} with its JSON changed first. */
	static LifecareDecision savedDecision(final Consumer<ObjectNode> change) {
		return readChanged("decision-update-saved.json", change, LifecareDecision.class);
	}

	/** The Decision/Update body Lifecare's web app sent for {@link #refusal()} on {@link #savedDecision()}, 2026-09-23. */
	static JsonNode capturedUpdateBody() {
		return JSON.readTree(readFixture("decision-update.json"));
	}

	/** The captured grant: 5 kr for September 2026 with reason 16. */
	static DecisionRequest grant() {
		return DecisionRequest.create()
			.withDecisionTypeCode(153)
			.withPeriodFrom(LocalDate.parse("2026-09-01"))
			.withPeriodTo(LocalDate.parse("2026-09-30"))
			.withAmount(new BigDecimal("5"))
			.withReasonCode(16)
			.withMessage("<p>test av beslutsmeddelande</p>")
			.withWriteProtect(false);
	}

	/** The captured refusal, without a period or reason. */
	static DecisionRequest refusal() {
		return DecisionRequest.create()
			.withDecisionTypeCode(152)
			.withAmount(BigDecimal.ZERO)
			.withMessage(MESSAGE)
			.withWriteProtect(false);
	}

	static <T> T read(final String json, final Class<T> type) {
		return JSON.readValue(json, type);
	}

	static JsonNode toTree(final Object value) {
		return JSON.readTree(JSON.writeValueAsString(value));
	}

	private static <T> T readChanged(final String fixture, final Consumer<ObjectNode> change, final Class<T> type) {
		final var json = (ObjectNode) JSON.readTree(readFixture(fixture));
		change.accept(json);
		return JSON.treeToValue(json, type);
	}

	private static byte[] readFixture(final String name) {
		try (InputStream stream = DecisionFixtures.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
