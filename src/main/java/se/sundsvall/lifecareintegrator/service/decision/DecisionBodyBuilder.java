package se.sundsvall.lifecareintegrator.service.decision;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionMaker;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecisionType;

import static java.math.BigDecimal.ZERO;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

/**
 * Builds the Decision/Create and Decision/Update bodies the way Lifecare's web app does: for a new decision the
 * proposal's blank one, for a change the saved one, filled in with the request. Lifecare takes a wrong decision
 * without complaint, so what cannot be decided safely is refused before anything is sent.
 */
final class DecisionBodyBuilder {

	static final String NO_DECISION = "Lifecare answered a decision proposal without a decision to fill in";
	static final String UNKNOWN_TYPE = "The service has no active decision type with code %s";
	static final String NOTHING_TO_PROTECT = "There is no decision message to write-protect";
	static final String CO_APPLICANT_WITHOUT_ID = "The decision's co-applicant has no personnummer in Lifecare";
	static final String CO_APPLICANT_REASON_REQUIRED = "The decision gives a reason, so the co-applicant's reason must be given too";
	static final String UNKNOWN_DECISION_MAKER = "Lifecare has no decision maker with the signature %s";
	static final String PERIOD_REQUIRED = "The decision type requires a period the decision does not give";
	static final String LOCKED = "The decision's message is write-protected in Lifecare, so the decision cannot be changed";
	static final String TYPE_CHANGED = "The decision type of a saved decision cannot be changed";

	/** What Lifecare's web app sends as coApplicant when the household has no co-applicant. */
	static final String NO_CO_APPLICANT = "NOONE";

	private static final String DECISION_MAKER_NAME = "decisionMakerName";
	private static final String DECISION_MAKER_TITLE = "decisionMakerTitle";
	private static final List<String> LEFT_OUT = List.of("aktualiseringId", "whereDidChildGoType", "guardianType");
	private static final Pattern TAGS = Pattern.compile("<[^<>]*>");

	private DecisionBodyBuilder() {}

	static LifecareDecision buildCreate(final LifecareDecisionProposal proposal, final DecisionRequest request, final String decisionMakerId) {
		final var decision = Optional.ofNullable(proposal.decision())
			.orElseThrow(() -> Problem.valueOf(BAD_GATEWAY, NO_DECISION));
		// Only a new decision goes without it; the web app keeps it on a change.
		return fill(decision.withOther(toOtherWithout(decision.other(), List.of("sharedCustody"))), proposal, request, decisionMakerId);
	}

	/** The saved decision filled in as a new one, its decision type sent back with an empty reasons list. */
	static LifecareDecision buildUpdate(final LifecareDecision saved, final LifecareDecisionProposal proposal, final DecisionRequest request,
		final String decisionMakerId) {
		if (isTrue(saved.lockedMessage())) {
			throw refuse(LOCKED);
		}
		if (!Objects.equals(saved.decisionCode(), request.getDecisionTypeCode())) {
			throw refuse(TYPE_CHANGED);
		}
		final var type = Optional.ofNullable(saved.type()).map(DecisionBodyBuilder::toTypeWithEmptyReasons).orElse(null);
		return fill(saved.withType(type), proposal, request, decisionMakerId);
	}

	/** Whether the message, HTML as the editor sends it, holds any text once its tags and spaces are gone. */
	static boolean hasMessageText(final String html) {
		return Optional.ofNullable(html)
			.map(message -> TAGS.matcher(message).replaceAll("").replace("&nbsp;", " ").strip())
			.filter(text -> !text.isEmpty())
			.isPresent();
	}

	private static LifecareDecision fill(final LifecareDecision decision, final LifecareDecisionProposal proposal, final DecisionRequest request,
		final String decisionMakerId) {
		final var type = findActiveType(listOf(proposal.decisionTypes()), request.getDecisionTypeCode());
		final var writeProtect = isTrue(request.getWriteProtect());
		if (writeProtect && !hasMessageText(request.getMessage())) {
			throw refuse(NOTHING_TO_PROTECT);
		}
		final var coApplicant = findCoApplicantId(listOf(decision.decisionPersons()));
		if (coApplicant.isPresent() && request.getReasonCode() != null && request.getCoApplicantReasonCode() == null) {
			throw refuse(CO_APPLICANT_REASON_REQUIRED);
		}
		final var decisionMaker = findDecisionMaker(listOf(proposal.decisionMakers()), decisionMakerId);
		final var fromDate = toLifecareDate(request.getPeriodFrom());
		final var toDate = toLifecareDate(request.getPeriodTo());
		if ((isTrue(type.requiresFromDate()) && fromDate.isEmpty()) || (isTrue(type.requiresToDate()) && toDate.isEmpty())) {
			throw refuse(PERIOD_REQUIRED);
		}

		final var date = Optional.ofNullable(request.getDate()).map(LocalDate::toString).orElse(decision.date());
		final var reasonCodeCoApplicant = coApplicant.map(_ -> request.getCoApplicantReasonCode()).orElse(null);
		final var persons = Optional.ofNullable(decision.decisionPersons())
			.map(decisionPersons -> decisionPersons.stream().map(DecisionBodyBuilder::include).toList())
			.orElse(null);
		final var amount = Optional.ofNullable(request.getAmount()).orElse(ZERO).stripTrailingZeros();
		return new LifecareDecision(decision.decisionId(), decision.serviceId(), type.code(), decision.decisionType(), date, fromDate, toDate,
			request.getReasonCode(), decision.reason(), reasonCodeCoApplicant, decision.reasonCoApplicant(), decisionMaker.id(), persons, amount,
			coApplicant.orElse(NO_CO_APPLICANT), decision.type(), request.getMessage(), toLockedMessage(writeProtect, decision.lockedMessage()),
			toOtherFields(decision.other(), decisionMaker));
	}

	private static LifecareDecisionType findActiveType(final List<LifecareDecisionType> types, final Integer code) {
		return types.stream()
			.filter(candidate -> code.equals(candidate.code()) && isTrue(candidate.isActive()))
			.findFirst()
			.orElseThrow(() -> refuse(UNKNOWN_TYPE.formatted(code)));
	}

	/** Lifecare's web app names the co-applicant by personId, never NOONE, and asks for their reason too. */
	private static Optional<String> findCoApplicantId(final List<LifecareDecisionPerson> persons) {
		return persons.stream()
			.filter(person -> isTrue(person.coApplicant()))
			.findFirst()
			.map(person -> Optional.ofNullable(person.personId())
				.filter(StringUtils::hasLength)
				.orElseThrow(() -> refuse(CO_APPLICANT_WITHOUT_ID)));
	}

	/** The decision must name the caseworker, matched on signature whatever its case, never the integration account. */
	private static LifecareDecisionMaker findDecisionMaker(final List<LifecareDecisionMaker> decisionMakers, final String signature) {
		return decisionMakers.stream()
			.filter(candidate -> candidate.id() != null && candidate.id().equalsIgnoreCase(signature))
			.findFirst()
			.orElseThrow(() -> refuse(UNKNOWN_DECISION_MAKER.formatted(signature)));
	}

	private static Boolean toLockedMessage(final boolean writeProtect, final Boolean lockedMessage) {
		if (writeProtect) {
			return true;
		}
		return lockedMessage;
	}

	/**
	 * A name or title Lifecare does not give is left out, as the web app's JSON leaves an undefined field out. A saved
	 * decision names its decision maker; a blank one leaves the name to Lifecare.
	 */
	private static Map<String, Object> toOtherFields(final Map<String, Object> other, final LifecareDecisionMaker decisionMaker) {
		final var fields = new LinkedHashMap<>(other);
		if (fields.get(DECISION_MAKER_NAME) instanceof String) {
			putOrRemove(fields, DECISION_MAKER_NAME, decisionMaker.name());
		}
		putOrRemove(fields, DECISION_MAKER_TITLE, decisionMaker.title());
		LEFT_OUT.forEach(fields::remove);
		return fields;
	}

	/** A person the decision concerns, marked as included as the web app marks it. */
	private static LifecareDecisionPerson include(final LifecareDecisionPerson person) {
		final var personIdAndName = toEmptyWhenNull(person.personIdFormatted()) + ", " + toEmptyWhenNull(person.name());
		return new LifecareDecisionPerson(person.personId(), person.name(), person.coApplicant(), true, person.personIdFormatted(), personIdAndName, false, true,
			toOtherWithout(person.other(), List.of("notificationType")));
	}

	private static LifecareDecisionType toTypeWithEmptyReasons(final LifecareDecisionType type) {
		final var other = new LinkedHashMap<>(type.other());
		other.put("reasons", List.of());
		return new LifecareDecisionType(type.code(), type.name(), type.type(), type.isActive(), type.requiresFromDate(), type.requiresToDate(), other);
	}

	private static void putOrRemove(final Map<String, Object> fields, final String field, final String value) {
		if (value == null) {
			fields.remove(field);
			return;
		}
		fields.put(field, value);
	}

	private static Map<String, Object> toOtherWithout(final Map<String, Object> other, final List<String> names) {
		final var copy = new LinkedHashMap<>(other);
		names.forEach(copy::remove);
		return copy;
	}

	/** A date as Lifecare's yyyy-MM-dd, or the empty string Lifecare's web app sends for none. */
	private static String toLifecareDate(final LocalDate date) {
		return Optional.ofNullable(date).map(LocalDate::toString).orElse("");
	}

	private static String toEmptyWhenNull(final String value) {
		return Objects.toString(value, "");
	}

	static <T> List<T> listOf(final List<T> list) {
		return Optional.ofNullable(list).orElse(List.of());
	}

	static boolean isTrue(final Boolean value) {
		return Boolean.TRUE.equals(value);
	}

	private static ThrowableProblem refuse(final String detail) {
		return Problem.valueOf(UNPROCESSABLE_CONTENT, detail);
	}
}
