package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType;
import se.sundsvall.lifecareintegrator.integration.db.model.AccessView;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;

/**
 * Turns what a ProfessionalWeb call names or Lifecare answers into the objects the access log records. The answers are
 * passed on untouched, so the ids are read out of Lifecare's JSON. An answer that cannot be read gives no ids.
 */
public final class ProfessionalWebObjectMapper {

	private static final Logger LOG = LoggerFactory.getLogger(ProfessionalWebObjectMapper.class);
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ProfessionalWebObjectMapper() {}

	public static AccessedObject toServiceObject(final long serviceId, final AccessView view) {
		return new AccessedObject(FAMILY_CARE, SERVICE, String.valueOf(serviceId), null, String.valueOf(serviceId), view);
	}

	public static AccessedObject toJobStimulusObject(final long serviceId) {
		return toJobStimulusObject(String.valueOf(serviceId));
	}

	/** Job stimulus has no id of its own and goes by the id of its service. */
	public static AccessedObject toJobStimulusObject(final String serviceId) {
		return new AccessedObject(FAMILY_CARE, JOB_STIMULUS, serviceId, null, serviceId, null);
	}

	public static AccessedObject toCreatedObject(final AccessObjectType type, final byte[] answer, final String idField, final long serviceId) {
		return toCreatedObject(type, answer, idField, String.valueOf(serviceId));
	}

	/** The object a create made, with the id Lifecare answered in {@code idField}, or no id when it answered none. */
	public static AccessedObject toCreatedObject(final AccessObjectType type, final byte[] answer, final String idField, final String serviceId) {
		final var id = toJsonNode(answer).map(node -> node.path(idField)).flatMap(ProfessionalWebObjectMapper::toId).orElse(null);
		return new AccessedObject(FAMILY_CARE, type, id, null, serviceId, null);
	}

	public static AccessedObject toReminderObject(final byte[] answer, final long reminderId) {
		final var serviceId = toJsonNode(answer).map(node -> node.path("reminder").path("serviceId")).flatMap(ProfessionalWebObjectMapper::toId).orElse(null);
		return new AccessedObject(FAMILY_CARE, REMINDER, String.valueOf(reminderId), null, serviceId, null);
	}

	/** The object a read names by its id, under the service the answer names in {@code toServiceId}. */
	public static AccessedObject toReadObject(final AccessObjectType type, final long id, final byte[] answer, final UnaryOperator<JsonNode> toServiceId) {
		final var serviceId = toJsonNode(answer).map(toServiceId).flatMap(ProfessionalWebObjectMapper::toOwnServiceId).orElse(null);
		return new AccessedObject(FAMILY_CARE, type, String.valueOf(id), null, serviceId, null);
	}

	public static List<AccessedObject> toReminderObjects(final byte[] answer, final long serviceId) {
		return toObjects(answer, node -> node.path("reminders"), "reminderId", REMINDER, _ -> String.valueOf(serviceId));
	}

	/** The list also gives the person's calculations of an investigation, each under the service it names. */
	public static List<AccessedObject> toLatestCalculationObjects(final byte[] answer) {
		return toObjects(answer, node -> node, "calculationId", CALCULATION, item -> toOwnServiceId(item.path("serviceId")).orElse(null));
	}

	public static List<AccessedObject> toLatestPaymentObjects(final byte[] answer, final long serviceId) {
		return toObjects(answer, node -> node, "paymentId", PAYMENT, _ -> String.valueOf(serviceId));
	}

	/** The {@code serviceId} a request body names, or {@code null} when it names none. */
	public static String toServiceId(final JsonNode request) {
		return toId(request.path("serviceId")).orElse(null);
	}

	/**
	 * An empty answer gives nothing out. An answer that does not hold the expected list is logged, since its objects
	 * cannot be.
	 */
	private static List<AccessedObject> toObjects(final byte[] answer, final UnaryOperator<JsonNode> toList, final String idField,
		final AccessObjectType type, final Function<JsonNode, String> toServiceId) {
		if (answer == null || answer.length == 0) {
			return List.of();
		}
		final var items = toJsonNode(answer).map(toList).filter(JsonNode::isArray);
		if (items.isEmpty()) {
			LOG.error("Could not log the {} objects Lifecare answered: the answer holds no list of them", type);
			return List.of();
		}
		return items.get().values().stream()
			.map(item -> new AccessedObject(FAMILY_CARE, type, toId(item.path(idField)).orElse(null), null, toServiceId.apply(item), null))
			.toList();
	}

	/** Lifecare names no service with 0, as on a calculation of an investigation. */
	private static Optional<String> toOwnServiceId(final JsonNode node) {
		return toId(node).filter(id -> !"0".equals(id));
	}

	private static Optional<String> toId(final JsonNode node) {
		return Optional.of(node)
			.filter(value -> value.isIntegralNumber() || value.isString())
			.map(JsonNode::asString);
	}

	/** Lifecare's or a client's JSON, or nothing when it is empty or cannot be read. */
	public static Optional<JsonNode> toJsonNode(final byte[] json) {
		try {
			return Optional.ofNullable(json).filter(bytes -> bytes.length > 0).map(JSON::readTree);
		} catch (final JacksonException _) {
			return Optional.empty();
		}
	}
}
