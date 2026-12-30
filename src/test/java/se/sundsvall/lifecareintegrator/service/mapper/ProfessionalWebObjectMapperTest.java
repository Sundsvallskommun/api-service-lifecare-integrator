package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import se.sundsvall.lifecareintegrator.service.AccessedObject;
import tools.jackson.databind.json.JsonMapper;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.CALCULATION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;

@ExtendWith(OutputCaptureExtension.class)
class ProfessionalWebObjectMapperTest {

	@Test
	void toJsonNode() {
		assertThat(ProfessionalWebObjectMapper.toJsonNode("{\"a\":1}".getBytes(UTF_8))).hasValueSatisfying(node -> assertThat(node.path("a").asInt()).isEqualTo(1));
		assertThat(ProfessionalWebObjectMapper.toJsonNode("{not json".getBytes(UTF_8))).isEmpty();
		assertThat(ProfessionalWebObjectMapper.toJsonNode(new byte[0])).isEmpty();
		assertThat(ProfessionalWebObjectMapper.toJsonNode(null)).isEmpty();
	}

	@Test
	void toJobStimulusObjectGoesByTheService() {
		assertThat(ProfessionalWebObjectMapper.toJobStimulusObject(42))
			.isEqualTo(new AccessedObject(FAMILY_CARE, JOB_STIMULUS, "42", null, "42", null));
	}

	@Test
	void toServiceObject() {
		assertThat(ProfessionalWebObjectMapper.toServiceObject(42, HOUSEHOLD))
			.isEqualTo(new AccessedObject(FAMILY_CARE, SERVICE, "42", null, "42", HOUSEHOLD));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"paymentId\":5}", "{\"paymentId\":\"5\"}"
	})
	void toCreatedObjectReadsTheNewId(final String answer) {
		assertThat(ProfessionalWebObjectMapper.toCreatedObject(PAYMENT, answer.getBytes(UTF_8), "paymentId", "42"))
			.isEqualTo(new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "42", null));
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"", "{not json", "{\"id\":5}", "{\"paymentId\":null}", "{\"paymentId\":5.0}", "{\"paymentId\":{\"a\":1}}", "[5]"
	})
	void toCreatedObjectWithoutAnIdInTheAnswer(final String answer) {
		final var bytes = Optional.ofNullable(answer).map(value -> value.getBytes(UTF_8)).orElse(null);

		assertThat(ProfessionalWebObjectMapper.toCreatedObject(PAYMENT, bytes, "paymentId", "42"))
			.isEqualTo(new AccessedObject(FAMILY_CARE, PAYMENT, null, null, "42", null));
	}

	@Test
	void toReminderObjectReadsTheServiceFromTheAnswer() {
		final var answer = "{\"reminder\":{\"reminderId\":7,\"serviceId\":42}}".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toReminderObject(answer, 7))
			.isEqualTo(new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null));
	}

	@Test
	void toReminderObjectWithoutServiceInTheAnswer() {
		assertThat(ProfessionalWebObjectMapper.toReminderObject("{}".getBytes(UTF_8), 7))
			.isEqualTo(new AccessedObject(FAMILY_CARE, REMINDER, "7", null, null, null));
	}

	@Test
	void toReminderObjects() {
		final var answer = "{\"reminders\":[{\"reminderId\":7,\"text\":\"a\"},{\"text\":\"without id\"}]}".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toReminderObjects(answer, 42)).containsExactly(
			new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null),
			new AccessedObject(FAMILY_CARE, REMINDER, null, null, "42", null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{}", "{\"reminders\":null}", "{\"reminders\":{}}", "[]", "{not json"
	})
	void toReminderObjectsWithoutAListLogsTheGap(final String answer, final CapturedOutput output) {
		assertThat(ProfessionalWebObjectMapper.toReminderObjects(answer.getBytes(UTF_8), 42)).isEmpty();
		assertThat(output).contains("Could not log the REMINDER objects Lifecare answered: the answer holds no list of them");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"", "{\"reminders\":[]}"
	})
	void toReminderObjectsWithNothingGivenOut(final String answer, final CapturedOutput output) {
		final var bytes = Optional.ofNullable(answer).map(value -> value.getBytes(UTF_8)).orElse(null);

		assertThat(ProfessionalWebObjectMapper.toReminderObjects(bytes, 42)).isEmpty();
		assertThat(output).doesNotContain("Could not log");
	}

	@Test
	void toLatestCalculationObjectsUnderEachOnesService() {
		final var answer = "[{\"calculationId\":6,\"serviceId\":42,\"totalSum\":1200.0},{\"calculationId\":40,\"serviceId\":0},{\"calculationId\":41}]".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toLatestCalculationObjects(answer)).containsExactly(
			new AccessedObject(FAMILY_CARE, CALCULATION, "6", null, "42", null),
			new AccessedObject(FAMILY_CARE, CALCULATION, "40", null, null, null),
			new AccessedObject(FAMILY_CARE, CALCULATION, "41", null, null, null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"calculation\":{\"serviceId\":42}}", "{\"calculation\":{\"serviceId\":\"42\"}}"
	})
	void toReadObjectUnderTheServiceTheAnswerNames(final String answer) {
		assertThat(ProfessionalWebObjectMapper.toReadObject(CALCULATION, 7, answer.getBytes(UTF_8), node -> node.path("calculation").path("serviceId")))
			.isEqualTo(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, "42", null));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"{\"serviceId\":0}", "{\"serviceId\":null}", "{}", "not json"
	})
	void toReadObjectWithoutAService(final String answer) {
		assertThat(ProfessionalWebObjectMapper.toReadObject(CALCULATION, 7, answer.getBytes(UTF_8), node -> node.path("serviceId")))
			.isEqualTo(new AccessedObject(FAMILY_CARE, CALCULATION, "7", null, null, null));
	}

	@Test
	void toLatestPaymentObjects() {
		final var answer = "[{\"paymentId\":5,\"amount\":1200.0}]".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toLatestPaymentObjects(answer, 42))
			.containsExactly(new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "42", null));
	}

	@Test
	void toLatestPaymentObjectsWithoutAListLogsTheGap(final CapturedOutput output) {
		assertThat(ProfessionalWebObjectMapper.toLatestPaymentObjects("{\"paymentId\":5}".getBytes(UTF_8), 42)).isEmpty();
		assertThat(output).contains("Could not log the PAYMENT objects Lifecare answered");
	}

	@Test
	void toServiceId() {
		assertThat(ProfessionalWebObjectMapper.toServiceId(JsonMapper.builder().build().readTree("{\"serviceId\":42}"))).isEqualTo("42");
		assertThat(ProfessionalWebObjectMapper.toServiceId(JsonMapper.builder().build().readTree("{}"))).isNull();
	}
}
