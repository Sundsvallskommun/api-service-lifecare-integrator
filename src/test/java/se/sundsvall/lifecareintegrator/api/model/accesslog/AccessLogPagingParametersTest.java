package se.sundsvall.lifecareintegrator.api.model.accesslog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessLogPagingParametersTest {

	@Test
	void testBuilderMethods() {
		final var result = AccessLogPagingParameters.create().withPage(3).withLimit(25);

		assertThat(result.getPage()).isEqualTo(3);
		assertThat(result.getLimit()).isEqualTo(25);
	}

	@Test
	void testDefaults() {
		final var result = AccessLogPagingParameters.create();

		assertThat(result.getPage()).isEqualTo(1);
		assertThat(result.getLimit()).isEqualTo(100);
	}
}
