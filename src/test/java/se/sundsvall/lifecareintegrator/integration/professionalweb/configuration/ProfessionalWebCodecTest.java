package se.sundsvall.lifecareintegrator.integration.professionalweb.configuration;

import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import feign.codec.Decoder;
import feign.codec.Encoder;
import feign.optionals.OptionalDecoder;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.ResolvableType;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDecision;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareDocumentProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimuliRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareListedRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareNoteProposal;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayee;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePosting;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareRecord;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminder;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareReminderProposal;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static feign.Request.HttpMethod.GET;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.optional;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;

class ProfessionalWebCodecTest {

	private static final JsonMapper TREES = JsonMapper.builder().enable(USE_BIG_DECIMAL_FOR_FLOATS).build();
	private static final JsonMapper JSON = ProfessionalWebApi2Configuration.createJsonMapper();
	private static final Encoder ENCODER = new ProfessionalWebEncoder(JSON);
	private static final Decoder DECODER = new OptionalDecoder(new ProfessionalWebDecoder(JSON));
	private static final Type OPTIONAL_PAYEE = ResolvableType.forClassWithGenerics(Optional.class, LifecarePayee.class).getType();
	private static final Type LATEST_PAYMENTS = ResolvableType.forClassWithGenerics(List.class, LifecareLatestPayment.class).getType();
	private static final Type OPTIONAL_BOOLEAN = ResolvableType.forClassWithGenerics(Optional.class, Boolean.class).getType();
	private static final Type OPTIONAL_STRING = ResolvableType.forClassWithGenerics(Optional.class, String.class).getType();

	private static byte[] readFixture(final String name) throws IOException {
		try (InputStream stream = ProfessionalWebCodecTest.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		}
	}

	private static Object decode(final int status, final byte[] body, final Type type) throws IOException {
		final var request = Request.create(GET, "/", Map.of(), null, UTF_8, null);
		return DECODER.decode(Response.builder().status(status).request(request).headers(Map.of()).body(body).build(), type);
	}

	private static <T> T read(final byte[] json, final Class<T> type) throws IOException {
		return type.cast(decode(200, json, type));
	}

	private static byte[] write(final Object value) {
		final var template = new RequestTemplate();
		ENCODER.encode(value, value.getClass(), template);
		return template.body();
	}

	@Test
	void capturedCreateBodyIsWrittenBackUnchanged() throws IOException {
		final var captured = readFixture("payment-create.json");

		final var written = write(read(captured, LifecarePayment.class));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
		assertThat(new String(written, UTF_8))
			.contains("\"amount\":1,", "\"maxAmountForPayment\":1000.0", "\"approvedAmount\":4.0", "\"economicUnit\":{\"economicalUnitId\":1,");
	}

	@Test
	void proposedPaymentIsWrittenBackWithTheTypedFieldsItLacksAsNull() throws IOException {
		final var proposal = (ObjectNode) TREES.readTree(readFixture("payment-for-create.json"));
		final var payment = read(readFixture("payment-for-create.json"), LifecarePaymentForCreate.class).payment();

		final var written = TREES.readTree(write(payment));

		final var expected = (ObjectNode) proposal.get("payment");
		expected.putNull("creditAccount");
		expected.putNull("simpleAccount");
		((ObjectNode) expected.get("paymentPersons").get(0)).putNull("personIdAndName");
		assertThat(written).isEqualTo(expected);
	}

	@Test
	void writesAnIntegralAmountWithoutExponentAndKeepsOtherDecimals() {
		final var integral = new LifecarePosting(null, null, new BigDecimal("100.00").stripTrailingZeros(), Map.of());
		final var decimal = new LifecarePosting(null, null, new BigDecimal("12.5"), Map.of());

		assertThat(new String(write(integral), UTF_8)).contains("\"amount\":100,");
		assertThat(new String(write(decimal), UTF_8)).contains("\"amount\":12.5,");
	}

	@Test
	void writesBackOnlyTheTypedFieldsOfAnObjectWithoutOthers() throws IOException {
		final var posting = read("{\"purpose\":1}".getBytes(UTF_8), LifecarePosting.class);

		assertThat(posting.other()).isEmpty();
		assertThat(TREES.readTree(write(posting))).isEqualTo(TREES.readTree("{\"purpose\":1,\"purposeText\":null,\"amount\":null}"));
	}

	@Test
	void readsAReadOnlyModelIgnoringFieldsItDoesNotType() throws IOException {
		final var payee = read("{\"payeeId\":2,\"isActive\":true,\"unknown\":{\"a\":1}}".getBytes(UTF_8), LifecarePayee.class);

		assertThat(payee.payeeId()).isEqualTo(2);
		assertThat(payee.isActive()).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"decision-create.json", "decision-update.json"
	})
	void capturedDecisionBodyIsWrittenBackUnchanged(final String fixture) throws IOException {
		final var captured = readFixture(fixture);

		final var written = write(read(captured, LifecareDecision.class));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"job-stimulus-save.json", "job-stimulus-save-co-applicant.json"
	})
	void capturedJobStimulusSaveBodyIsWrittenBackUnchanged(final String fixture) throws IOException {
		final var captured = readFixture(fixture);

		final var written = write(read(captured, LifecareJobStimulus.class));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"reminder-create.json", "reminder-update.json"
	})
	void capturedReminderBodyIsWrittenBackUnchanged(final String fixture) throws IOException {
		final var captured = readFixture(fixture);

		final var written = write(read(captured, LifecareReminder.class));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(captured));
	}

	@Test
	void proposedReminderIsWrittenBackUnchanged() throws IOException {
		final var proposal = readFixture("reminder-proposal.json");

		final var written = write(read(proposal, LifecareReminderProposal.class).reminderForAdd());

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(proposal).get("reminderForAdd"));
	}

	@Test
	void proposedRecordsAreWrittenBackUnchanged() throws IOException {
		final var notes = readFixture("record-note-proposal.json");
		final var documents = readFixture("record-document-proposal.json");

		final var note = write(read(notes, LifecareNoteProposal.class).documentJournalNote());
		final var document = write(read(documents, LifecareDocumentProposal.class).document());

		assertThat(TREES.readTree(note)).isEqualTo(TREES.readTree(notes).get("documentJournalNote"));
		assertThat(TREES.readTree(document)).isEqualTo(TREES.readTree(documents).get("document"));
	}

	@Test
	void recordForEditIsWrittenBackUnchanged() throws IOException {
		final var forEdit = readFixture("record-for-edit.json");

		final var written = write(read(forEdit, LifecareRecord.class));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(forEdit));
	}

	@ParameterizedTest
	@CsvSource({
		"calculation-create.json, se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation",
		"calculation-update.json, se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareCalculation",
		"calculation-placement-request.json, se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePlacementRequest",
		"calculation-amount-request.json, se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareAmountRequest",
		"calculation-shared-cost-request.json, se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareSharedCostRequest"
	})
	void sentCalculationBodyIsWrittenBackUnchanged(final String fixture, final Class<?> type) throws IOException {
		final var sent = readFixture(fixture);

		final var written = write(read(sent, type));

		assertThat(TREES.readTree(written)).isEqualTo(TREES.readTree(sent));
	}

	@Test
	void sendsTheJobStimulusPeriodsAlongWithTheCalculationAsLifecareAnsweredThem() throws IOException {
		final var sent = TREES.readTree(readFixture("calculation-job-stimuli-request.json"));
		final var calculation = read(TREES.writeValueAsBytes(sent.get("calculation")), LifecareCalculation.class);

		final var written = write(new LifecareJobStimuliRequest(calculation, read(TREES.writeValueAsBytes(sent.get("jobStimulus")), LifecareJobStimulus.class)));

		assertThat(TREES.readTree(written)).isEqualTo(sent);
	}

	@Test
	void readsTheRowACreateAnswers() throws IOException {
		final var created = read(readFixture("record-created.json"), LifecareListedRecord.class);

		assertThat(created.id()).isEqualTo(27);
		assertThat(created.documentTypeName()).isEqualTo("JournalNote");
		assertThat(created.isProtected()).isFalse();
	}

	@Test
	void readsABareJsonString() throws IOException {
		assertThat(decode(200, "\"2030-01-14\"".getBytes(UTF_8), OPTIONAL_STRING)).isEqualTo(Optional.of("2030-01-14"));
	}

	@Test
	void savedDecisionIsWrittenBackWithTheTypedFieldsItLacksAsNull() throws IOException {
		final var saved = (ObjectNode) TREES.readTree(readFixture("decision-update-saved.json"));

		final var written = TREES.readTree(write(read(readFixture("decision-update-saved.json"), LifecareDecision.class)));

		final var person = (ObjectNode) saved.get("decisionPersons").get(0);
		person.putNull("personIdAndName");
		person.putNull("receivedDateIsInvalid");
		person.putNull("isValid");
		assertThat(written).isEqualTo(saved);
	}

	@Test
	void writesADecisionWithoutAReasonCodeAsAnEmptyStringAndReadsOneBack() throws IOException {
		final var decision = read("{\"reasonCode\":\"\",\"reasonCodeCoApplicant\":0}".getBytes(UTF_8), LifecareDecision.class);

		assertThat(decision.reasonCode()).isNull();
		assertThat(decision.reasonCodeCoApplicant()).isZero();
		final var written = TREES.readTree(write(read("{}".getBytes(UTF_8), LifecareDecision.class)));
		assertThat(written.get("reasonCode").stringValue()).isEmpty();
		assertThat(written.get("reasonCodeCoApplicant").stringValue()).isEmpty();
	}

	@Test
	void noBodyIsNothingAnEmptyListOrFalse() throws IOException {
		assertThat(decode(200, new byte[0], OPTIONAL_PAYEE)).isEqualTo(Optional.empty());
		assertThat(decode(200, null, OPTIONAL_PAYEE)).isEqualTo(Optional.empty());
		assertThat(decode(204, null, OPTIONAL_PAYEE)).isEqualTo(Optional.empty());
		assertThat(decode(200, new byte[0], LATEST_PAYMENTS)).isEqualTo(List.of());
		assertThat(decode(200, null, LATEST_PAYMENTS)).isEqualTo(List.of());
		assertThat(decode(200, new byte[0], OPTIONAL_BOOLEAN)).isEqualTo(Optional.of(false));
	}

	@Test
	void jsonNullIsNothingOrAnEmptyList() throws IOException {
		assertThat(decode(200, "null".getBytes(UTF_8), OPTIONAL_PAYEE)).isEqualTo(Optional.empty());
		assertThat(decode(200, "null".getBytes(UTF_8), LATEST_PAYMENTS)).isEqualTo(List.of());
	}

	@Test
	void readsAModelAsAnOptionalAndABoolean() throws IOException {
		assertThat(decode(200, "{\"payeeId\":2}".getBytes(UTF_8), OPTIONAL_PAYEE))
			.asInstanceOf(optional(LifecarePayee.class))
			.map(LifecarePayee::payeeId)
			.hasValue(2);
		assertThat(decode(200, "true".getBytes(UTF_8), OPTIONAL_BOOLEAN)).isEqualTo(Optional.of(true));
	}

	@Test
	void readsAList() throws IOException {
		final var payments = decode(200, "[{\"paymentId\":4,\"amount\":1.0},{\"paymentId\":5}]".getBytes(UTF_8), LATEST_PAYMENTS);

		assertThat(payments).asInstanceOf(list(LifecareLatestPayment.class))
			.extracting(LifecareLatestPayment::paymentId, LifecareLatestPayment::amount)
			.containsExactly(tuple(4, new BigDecimal("1.0")), tuple(5, null));
	}

	@Test
	void answersBytesAsTheyCame() throws IOException {
		final var html = "<html>åäö</html>".getBytes(UTF_8);

		assertThat(decode(200, html, byte[].class)).isEqualTo(html);
		assertThat(decode(200, null, byte[].class)).isEqualTo(new byte[0]);
	}

	@Test
	void sendsBytesAsTheyAre() {
		final var body = "{ \"amount\": 1.50 }".getBytes(UTF_8);
		final var template = new RequestTemplate();

		ENCODER.encode(body, byte[].class, template);

		assertThat(template.body()).isEqualTo(body);
	}
}
