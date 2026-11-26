package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Time-based one-time codes as an authenticator app computes them (RFC 6238 with its defaults: HMAC-SHA1, six digits,
 * a new code every 30 seconds).
 */
public final class TotpGenerator {

	private static final long PERIOD_SECONDS = 30;

	private static final int DIGITS = 6;
	private static final int MODULUS = 1_000_000;
	private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

	private TotpGenerator() {}

	/** The code an authenticator app shows at {@code instant}. The secret may carry spaces and padding. */
	public static String generateCode(final String base32Secret, final Instant instant) {
		final var counter = Math.floorDiv(instant.getEpochSecond(), PERIOD_SECONDS);
		final var hash = hmacSha1(decodeBase32(base32Secret), toBigEndianBytes(counter));

		final var offset = hash[hash.length - 1] & 0x0f;
		final var binary = ((hash[offset] & 0x7f) << 24)
			| ((hash[offset + 1] & 0xff) << 16)
			| ((hash[offset + 2] & 0xff) << 8)
			| (hash[offset + 3] & 0xff);

		return String.format(Locale.ROOT, "%0" + DIGITS + "d", binary % MODULUS);
	}

	static byte[] decodeBase32(final String base32Secret) {
		final var cleaned = base32Secret.replaceAll("[\\s=]", "").toUpperCase(Locale.ROOT);
		final var out = new ByteArrayOutputStream();
		var buffer = 0;
		var bitsInBuffer = 0;

		for (final var character : cleaned.toCharArray()) {
			final var value = BASE32_ALPHABET.indexOf(character);
			if (value < 0) {
				throw new IllegalArgumentException("The TOTP secret is not Base32");
			}
			buffer = (buffer << 5) | value;
			bitsInBuffer += 5;
			if (bitsInBuffer >= 8) {
				bitsInBuffer -= 8;
				out.write((buffer >> bitsInBuffer) & 0xff);
			}
		}
		return out.toByteArray();
	}

	private static byte[] toBigEndianBytes(final long value) {
		final var bytes = new byte[8];
		for (var i = 7; i >= 0; i--) {
			bytes[i] = (byte) (value >>> (8 * (7 - i)));
		}
		return bytes;
	}

	private static byte[] hmacSha1(final byte[] key, final byte[] message) {
		try {
			final var mac = Mac.getInstance("HmacSHA1");
			mac.init(new SecretKeySpec(key, "HmacSHA1"));
			return mac.doFinal(message);
		} catch (final GeneralSecurityException e) {
			throw new IllegalStateException("HmacSHA1 is unavailable", e);
		}
	}
}
