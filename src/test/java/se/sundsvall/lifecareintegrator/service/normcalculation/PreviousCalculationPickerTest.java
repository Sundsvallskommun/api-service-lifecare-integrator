package se.sundsvall.lifecareintegrator.service.normcalculation;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.normcalculation.CalculationFixtures.tree;

class PreviousCalculationPickerTest {

	/** Calculation/ListCalculations for service 1 (capture 2026-09-24), newest first. */
	private static final JsonNode SERVICE = tree("""
		[{"calculationId":31,"startDate":"2026-09-01","isFinalized":true},
		 {"calculationId":30,"startDate":"2026-10-01","isFinalized":true},
		 {"calculationId":29,"startDate":"2026-12-01","isFinalized":false},
		 {"calculationId":28,"startDate":"2026-11-01","isFinalized":false},
		 {"calculationId":12,"startDate":"2026-09-01","isFinalized":true},
		 {"calculationId":5,"startDate":"2026-10-01","isFinalized":true},
		 {"calculationId":2,"startDate":"2026-05-01","isFinalized":true},
		 {"calculationId":1,"startDate":"2026-01-01","isFinalized":false},
		 {"calculationId":0,"startDate":"","isFinalized":true}]""");

	private static Integer previousId(final String periodStart) {
		return PreviousCalculationPicker.pick(SERVICE, periodStart).map(calculation -> calculation.path("calculationId").intValue()).orElse(null);
	}

	@Test
	void picksTheLatestPeriodBeforeTheNewOne() {
		assertThat(previousId("2026-12-01")).isEqualTo(28);
		assertThat(previousId("2026-09-01")).isEqualTo(2);
	}

	@Test
	void prefersTheNewestOfSeveralCalculationsForTheSamePeriod() {
		assertThat(previousId("2026-10-01")).isEqualTo(31);
	}

	@Test
	void prefersAFinalCalculationInTheSamePeriod() {
		final var samePeriod = tree("""
			[{"calculationId":40,"startDate":"2026-08-01","isFinalized":false},{"calculationId":39,"startDate":"2026-08-01","isFinalized":true}]""");

		assertThat(PreviousCalculationPicker.pick(samePeriod, "2026-09-01")).get().satisfies(calculation -> assertThat(calculation.path("calculationId").intValue()).isEqualTo(39));
	}

	@Test
	void hasNothingBeforeTheFirstPeriod() {
		assertThat(previousId("2026-01-01")).isNull();
		assertThat(PreviousCalculationPicker.pick(tree("{}"), "2026-01-01")).isEmpty();
	}
}
