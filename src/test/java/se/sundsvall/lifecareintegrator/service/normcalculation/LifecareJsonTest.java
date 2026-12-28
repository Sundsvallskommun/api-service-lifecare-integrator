package se.sundsvall.lifecareintegrator.service.normcalculation;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class LifecareJsonTest {

	@Test
	void numberNodeWritesIntegralValueWithoutDecimals() {
		assertThat(LifecareJson.numberNode(42.0).asText()).isEqualTo("42");
	}

	@Test
	void numberNodeKeepsDecimalsForFractionalValue() {
		assertThat(LifecareJson.numberNode(42.5).asText()).isEqualTo("42.5");
	}

	@Test
	void numberNodeDoesNotNarrowAnOutOfRangeIntegralValue() {
		// Just outside the int range: guarded away from the narrowing cast, written as a double instead of overflowing.
		final var outOfRange = Integer.MAX_VALUE + 1_000.0;

		assertThat(LifecareJson.numberNode(outOfRange).doubleValue()).isEqualTo(outOfRange);
	}

	@Test
	void readsNothingButLifecaresJson() {
		assertThat(LifecareJson.read(null).isMissingNode()).isTrue();
		assertThat(LifecareJson.read(new byte[0]).isMissingNode()).isTrue();
		assertThat(LifecareJson.read("[1]".getBytes(StandardCharsets.UTF_8))).isInstanceOf(JsonNode.class);
	}

	@Test
	void writesWhatItReads() {
		assertThat(LifecareJson.read(LifecareJson.toBytes(LifecareJson.read("{\"a\":1}".getBytes(StandardCharsets.UTF_8)))).path("a").intValue()).isEqualTo(1);
	}
}
