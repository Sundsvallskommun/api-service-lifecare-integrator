package se.sundsvall.lifecareintegrator.service.payment;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static tools.jackson.core.StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN;
import static tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES;
import static tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS;

/** Lifecare captures (made-up persons and accounts) read the way the integration reads them. */
final class PaymentFixtures {

	static final JsonMapper JSON = JsonMapper.builder()
		.disable(FAIL_ON_UNKNOWN_PROPERTIES)
		.enable(USE_BIG_DECIMAL_FOR_FLOATS)
		.enable(WRITE_BIGDECIMAL_AS_PLAIN)
		.build();

	private PaymentFixtures() {}

	/** Lifecare's GetPaymentForCreate answer, 2026-09-21. */
	static LifecarePaymentForCreate proposal() {
		return JSON.readValue(readFixture("payment-for-create.json"), LifecarePaymentForCreate.class);
	}

	/** The Payment/Create body Lifecare's web app sent for {@link #request()}, 2026-09-21. */
	static JsonNode capturedCreateBody() {
		return JSON.readTree(readFixture("payment-create.json"));
	}

	/** The request for the captured payment: 1 kr for September 2026 to payee 2. */
	static RegisterPaymentRequest request() {
		return RegisterPaymentRequest.create()
			.withAmount(BigDecimal.ONE)
			.withApplicationMonth("2026-09")
			.withPaymentDate(LocalDate.parse("2026-09-21"))
			.withPaymentMethodCode(14)
			.withPayeeId(2)
			.withInvoiceNumber("123");
	}

	static <T> T read(final String json, final Class<T> type) {
		return JSON.readValue(json, type);
	}

	static <T> T read(final String json, final TypeReference<T> type) {
		return JSON.readValue(json, type);
	}

	static JsonNode toTree(final Object value) {
		return JSON.readTree(JSON.writeValueAsString(value));
	}

	static String toJson(final Object value) {
		return JSON.writeValueAsString(value);
	}

	private static byte[] readFixture(final String name) {
		try (InputStream stream = PaymentFixtures.class.getResourceAsStream("/professionalweb/" + name)) {
			return stream.readAllBytes();
		} catch (final IOException e) {
			throw new UncheckedIOException(e);
		}
	}

}
