package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class LifecareModelsTest {

	private static final JsonMapper JSON = JsonMapper.shared();

	@Test
	void keepsTheFieldsItDoesNotType() {
		final var posting = JSON.readValue("{\"paymentId\":0,\"purpose\":1,\"account\":\"TEST UTB\",\"chain\":{\"id\":2}}", LifecarePosting.class);

		assertThat(posting.purpose()).isEqualTo(1);
		assertThat(posting.other()).containsExactlyInAnyOrderEntriesOf(Map.of("paymentId", 0, "account", "TEST UTB", "chain", Map.of("id", 2)));
	}

	@Test
	void withTypeAndWithOtherCopyTheDecisionWithOnlyThatChanged() {
		final var decision = JSON.readValue("{\"decisionId\":9,\"type\":{\"code\":153},\"aktualiseringId\":null}", LifecareDecision.class);
		final var type = new LifecareDecisionType(152, "avslag", 10, true, false, false, Map.of("reasons", List.of()));

		final var withType = decision.withType(type);
		final var withOther = decision.withOther(Map.of());

		assertThat(withType).isEqualTo(new LifecareDecision(9, null, null, null, null, null, null, null, null, null, null, null, null, null, null, type, null, null,
			decision.other()));
		assertThat(withOther).isEqualTo(new LifecareDecision(9, null, null, null, null, null, null, null, null, null, null, null, null, null, null, decision.type(), null,
			null, Map.of()));
		assertThat(decision.other()).containsOnlyKeys("aktualiseringId");
	}
}
