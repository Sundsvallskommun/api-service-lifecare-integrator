package se.sundsvall.lifecareintegrator.service.decision;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReason;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionType;
import se.sundsvall.lifecareintegrator.api.model.familycare.SavedDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionReason;

import static java.math.BigDecimal.ZERO;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.isTrue;
import static se.sundsvall.lifecareintegrator.service.decision.DecisionBodyBuilder.listOf;

/**
 * Lifecare's decision answers in the service's own models. The personnummer of the decision's persons is left behind.
 */
final class DecisionViewMapper {

	private DecisionViewMapper() {}

	/** The active decision types, in Lifecare's order. */
	static List<DecisionType> toDecisionTypes(final LifecareDecisionProposal proposal) {
		return listOf(proposal.getDecisionTypes()).stream()
			.filter(type -> isTrue(type.getIsActive()))
			.map(type -> DecisionType.create()
				.withCode(type.getCode())
				.withName(type.getName())
				.withCategory(type.getType()))
			.toList();
	}

	/** The reasons that can be chosen (the tree's nodes with a reason code), each with the heading it sits under. */
	static List<DecisionReason> toDecisionReasons(final List<LifecareDecisionReason> tree) {
		return toDecisionReasons(tree, "").toList();
	}

	/** A saved decision's category is its integer {@code decisionType}, not its {@code type}. */
	static SavedDecision toSavedDecision(final LifecareDecision saved) {
		return SavedDecision.create()
			.withId(saved.getDecisionId())
			.withDecisionTypeCode(saved.getDecisionCode())
			.withCategory(saved.getDecisionType())
			.withDate(toText(saved.getDate()).orElse(""))
			.withPeriodFrom(toText(saved.getFromDate()).orElse(null))
			.withPeriodTo(toText(saved.getToDate()).orElse(null))
			.withAmount(Optional.ofNullable(saved.getAmount()).orElse(ZERO))
			.withReasonCode(toReasonCode(saved.getReasonCode()))
			.withReason(toText(saved.getReason()).orElse(null))
			.withCoApplicantReasonCode(toReasonCode(saved.getReasonCodeCoApplicant()))
			.withCoApplicantReason(toText(saved.getReasonCoApplicant()).orElse(null))
			.withMessage(toText(saved.getMessage()).orElse(null))
			.withLocked(isTrue(saved.getLockedMessage()));
	}

	/** A node without a reason code is a heading for the nodes under it, unless they sit under a header of their own. */
	private static Stream<DecisionReason> toDecisionReasons(final List<LifecareDecisionReason> nodes, final String header) {
		return listOf(nodes).stream().flatMap(node -> {
			final var nodeHeader = toText(node.getHeader()).orElse(header);
			final var code = Optional.ofNullable(node.getReasonCode());
			final var own = code.map(value -> DecisionReason.create()
				.withCode(value)
				.withName(toText(node.getName()).orElse(null))
				.withHeader(nodeHeader))
				.stream();
			final var childHeader = code.map(_ -> nodeHeader).orElseGet(() -> toText(node.getName()).orElse(""));
			return Stream.concat(own, toDecisionReasons(node.getOptions(), childHeader));
		});
	}

	/** Lifecare sends 0, or an empty string, for no reason. */
	private static Integer toReasonCode(final Integer code) {
		return Optional.ofNullable(code).filter(value -> value > 0).orElse(null);
	}

	private static Optional<String> toText(final String value) {
		return Optional.ofNullable(value).filter(text -> !text.isEmpty());
	}
}
