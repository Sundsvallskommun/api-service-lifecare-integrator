package se.sundsvall.lifecareintegrator.service.mapper;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import se.sundsvall.lifecareintegrator.service.AccessedObject;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.DECISION;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.JOB_STIMULUS;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.PAYMENT;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.REMINDER;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessObjectType.SERVICE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessSource.FAMILY_CARE;
import static se.sundsvall.lifecareintegrator.integration.db.model.AccessView.HOUSEHOLD;

class ProfessionalWebObjectMapperTest {

	@Test
	void toObject() {
		assertThat(ProfessionalWebObjectMapper.toObject(DECISION, 9, "42"))
			.isEqualTo(new AccessedObject(FAMILY_CARE, DECISION, "9", null, "42", null));
	}

	@Test
	void toJobStimulusObjectGoesByTheService() {
		assertThat(ProfessionalWebObjectMapper.toJobStimulusObject("42"))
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
		"", "{not json", "{\"id\":5}", "{\"paymentId\":null}", "{\"paymentId\":{\"a\":1}}", "[5]"
	})
	void toCreatedObjectWithoutAnIdInTheAnswer(final String answer) {
		final var bytes = Optional.ofNullable(answer).map(value -> value.getBytes(UTF_8)).orElse(null);

		assertThat(ProfessionalWebObjectMapper.toCreatedObject(PAYMENT, bytes, "paymentId", "42"))
			.isEqualTo(new AccessedObject(FAMILY_CARE, PAYMENT, null, null, "42", null));
	}

	@Test
	void toReminderObjectReadsTheServiceFromTheAnswer() {
		final var answer = "{\"reminder\":{\"reminderId\":7,\"serviceId\":42}}".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toReminderObject(7, answer))
			.isEqualTo(new AccessedObject(FAMILY_CARE, REMINDER, "7", null, "42", null));
	}

	@Test
	void toReminderObjectWithoutServiceInTheAnswer() {
		assertThat(ProfessionalWebObjectMapper.toReminderObject(7, "{}".getBytes(UTF_8)))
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
	void toReminderObjectsWithoutAList(final String answer) {
		assertThat(ProfessionalWebObjectMapper.toReminderObjects(answer.getBytes(UTF_8), 42)).isEmpty();
	}

	@Test
	void toLatestPaymentObjects() {
		final var answer = "[{\"paymentId\":5,\"amount\":1200.0}]".getBytes(UTF_8);

		assertThat(ProfessionalWebObjectMapper.toLatestPaymentObjects(answer, 42))
			.containsExactly(new AccessedObject(FAMILY_CARE, PAYMENT, "5", null, "42", null));
	}

	@Test
	void toLatestPaymentObjectsWithoutAList() {
		assertThat(ProfessionalWebObjectMapper.toLatestPaymentObjects("{\"paymentId\":5}".getBytes(UTF_8), 42)).isEmpty();
	}

	@Test
	void toServiceIdFromBody() {
		assertThat(ProfessionalWebObjectMapper.toServiceIdFromBody("{\"serviceId\":42}".getBytes(UTF_8))).isEqualTo("42");
		assertThat(ProfessionalWebObjectMapper.toServiceIdFromBody("{}".getBytes(UTF_8))).isNull();
	}
}
