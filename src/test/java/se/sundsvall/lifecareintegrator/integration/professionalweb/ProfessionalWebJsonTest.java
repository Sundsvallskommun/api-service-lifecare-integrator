package se.sundsvall.lifecareintegrator.integration.professionalweb;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayee;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePosting;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;

class ProfessionalWebJsonTest {

	private static final JsonMapper TREES = JsonMapper.builder().enable(USE_BIG_DECIMAL_FOR_FLOATS).build();

	private static byte[] readFixture(final String name) throws IOException {
		try (InputStream stream = ProfessionalWebJsonTest.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		}
	}

	@Test
	void capturedCreateBodyIsWrittenBackUnchanged() throws IOException {
		final var captured = readFixture("payment-create.json");

		final var written = ProfessionalWebJson.toBytes(ProfessionalWebJson.read(captured, LifecarePayment.class).orElseThrow());

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
		assertThat(new String(written, UTF_8))
			.contains("\"amount\":1,", "\"maxAmountForPayment\":1000.0", "\"approvedAmount\":4.0", "\"economicUnit\":{\"economicalUnitId\":1,");
	}

	@Test
	void proposedPaymentIsWrittenBackWithTheTypedFieldsItLacksAsNull() throws IOException {
		final var proposal = (ObjectNode) TREES.readTree(readFixture("payment-for-create.json"));
		final var payment = ProfessionalWebJson.read(readFixture("payment-for-create.json"), LifecarePaymentForCreate.class).orElseThrow().getPayment();

		final var written = TREES.readTree(ProfessionalWebJson.toBytes(payment));

		final var expected = (ObjectNode) proposal.get("payment");
		expected.putNull("creditAccount");
		expected.putNull("simpleAccount");
		((ObjectNode) expected.get("paymentPersons").get(0)).putNull("personIdAndName");
		assertThat(written).isEqualTo(expected);
	}

	@Test
	void writesAnIntegralAmountWithoutExponentAndKeepsOtherDecimals() {
		final var integral = new LifecarePosting();
		integral.setAmount(new BigDecimal("100.00").stripTrailingZeros());
		final var decimal = new LifecarePosting();
		decimal.setAmount(new BigDecimal("12.5"));

		assertThat(new String(ProfessionalWebJson.toBytes(integral), UTF_8)).contains("\"amount\":100,");
		assertThat(new String(ProfessionalWebJson.toBytes(decimal), UTF_8)).contains("\"amount\":12.5,");
	}

	@Test
	void removedFieldIsNotWrittenBack() {
		final var payment = ProfessionalWebJson.read("{\"aktualiseringId\":null,\"chainId\":2}".getBytes(UTF_8), LifecarePayment.class).orElseThrow();

		payment.removeOtherField("aktualiseringId");

		final JsonNode written = TREES.readTree(ProfessionalWebJson.toBytes(payment));
		assertThat(written.has("aktualiseringId")).isFalse();
		assertThat(written.get("chainId").asInt()).isEqualTo(2);
	}

	@Test
	void readsAReadOnlyModelIgnoringFieldsItDoesNotType() {
		final var payee = ProfessionalWebJson.read("{\"payeeId\":2,\"isActive\":true,\"unknown\":{\"a\":1}}".getBytes(UTF_8), LifecarePayee.class).orElseThrow();

		assertThat(payee.getPayeeId()).isEqualTo(2);
		assertThat(payee.getIsActive()).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"decision-create.json", "decision-update.json"
	})
	void capturedDecisionBodyIsWrittenBackUnchanged(final String fixture) throws IOException {
		final var captured = readFixture(fixture);

		final var written = ProfessionalWebJson.toBytes(ProfessionalWebJson.read(captured, LifecareDecision.class).orElseThrow());

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
	}

	@Test
	void savedDecisionIsWrittenBackWithTheTypedFieldsItLacksAsNull() throws IOException {
		final var saved = (ObjectNode) TREES.readTree(readFixture("decision-update-saved.json"));

		final var written = TREES.readTree(ProfessionalWebJson.toBytes(ProfessionalWebJson.read(readFixture("decision-update-saved.json"), LifecareDecision.class).orElseThrow()));

		final var person = (ObjectNode) saved.get("decisionPersons").get(0);
		person.putNull("personIdAndName");
		person.putNull("receivedDateIsInvalid");
		person.putNull("isValid");
		assertThat(written).isEqualTo(saved);
	}

	@Test
	void writesADecisionWithoutAReasonCodeAsAnEmptyStringAndReadsOneBack() {
		final var decision = ProfessionalWebJson.read("{\"reasonCode\":\"\",\"reasonCodeCoApplicant\":0}".getBytes(UTF_8), LifecareDecision.class).orElseThrow();

		assertThat(decision.getReasonCode()).isNull();
		assertThat(decision.getReasonCodeCoApplicant()).isZero();
		decision.setReasonCodeCoApplicant(null);
		final var written = TREES.readTree(ProfessionalWebJson.toBytes(decision));
		assertThat(written.get("reasonCode").stringValue()).isEmpty();
		assertThat(written.get("reasonCodeCoApplicant").stringValue()).isEmpty();
	}

	@Test
	void noBodyIsNothing() {
		assertThat(ProfessionalWebJson.read(new byte[0], LifecarePayee.class)).isEmpty();
		assertThat(ProfessionalWebJson.read(null, LifecarePayee.class)).isEmpty();
		assertThat(ProfessionalWebJson.readList(new byte[0], LifecareLatestPayment.class)).isEmpty();
		assertThat(ProfessionalWebJson.readList(null, LifecareLatestPayment.class)).isEmpty();
	}

	@Test
	void readsAList() {
		final var payments = ProfessionalWebJson.readList("[{\"paymentId\":4,\"amount\":1.0},{\"paymentId\":5}]".getBytes(UTF_8), LifecareLatestPayment.class);

		assertThat(payments).extracting(LifecareLatestPayment::getPaymentId).containsExactly(4, 5);
		assertThat(payments.getFirst().getAmount()).isEqualTo(new BigDecimal("1.0"));
	}
}
