package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TotpGeneratorTest {

	/** The ASCII secret "12345678901234567890" of RFC 6238 appendix B, in Base32. */
	private static final String RFC_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

	/** RFC 6238 appendix B, SHA1 column, cut to six digits. */
	@ParameterizedTest
	@CsvSource({
		"59, 287082",
		"1111111109, 081804",
		"1111111111, 050471",
		"1234567890, 005924",
		"2000000000, 279037",
		"20000000000, 353130"
	})
	void generateCodeMatchesRfcVectors(final long epochSecond, final String expected) {
		assertThat(TotpGenerator.generateCode(RFC_SECRET, Instant.ofEpochSecond(epochSecond))).isEqualTo(expected);
	}

	@Test
	void generateCodeAcceptsSpacesPaddingAndLowerCase() {
		final var instant = Instant.ofEpochSecond(59);

		assertThat(TotpGenerator.generateCode("gezd gnbv gy3t qojq gezd gnbv gy3t qojq====", instant)).isEqualTo("287082");
	}

	@Test
	void decodeBase32() {
		assertThat(TotpGenerator.decodeBase32(RFC_SECRET)).isEqualTo("12345678901234567890".getBytes(StandardCharsets.US_ASCII));
	}

	@Test
	void decodeBase32RefusesOtherCharacters() {
		assertThatIllegalArgumentException().isThrownBy(() -> TotpGenerator.decodeBase32("ABC1"));
	}
}
