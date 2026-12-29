package se.sundsvall.lifecareintegrator.configuration;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;
import se.sundsvall.dept44.util.PiiMasker;
import se.sundsvall.dept44.util.PiiMasker.Category;

import static java.util.Optional.ofNullable;
import static se.sundsvall.dept44.util.PiiMasker.Category.EMAIL;
import static se.sundsvall.dept44.util.PiiMasker.Category.PERSONAL_NUMBER;
import static se.sundsvall.dept44.util.PiiMasker.Category.PHONE_NUMBER;

/**
 * Removes the API key and personal data from Lifecare URLs, messages and exceptions before they are logged or returned.
 * Adds to dept44's {@link PiiMasker} only what it misses here.
 */
public final class Redactor {

	private static final Pattern API_KEY_QUERY_PARAMETER = Pattern.compile("(?i)([?&]key=)[^&\\s]*");
	private static final String API_KEY_REPLACEMENT = "$1[REDACTED]";

	// What PiiMasker misses: a personnummer right after a percent-escape (%3D199001011234), whose hex digits defeat its
	// boundary check, and a test personnummer's letters (19900101TF03). A digit or a UUID group next to the number makes
	// it part of a longer id; the digit that ends a percent-escape does not count
	private static final String PERSON_NUMBER_START = "(?:(?<=%[0-9A-Fa-f]{2})|(?<!\\d)(?<![0-9A-Fa-f]{4}-))";
	private static final String PERSON_NUMBER_END = "(?!\\d)(?!-[0-9A-Fa-f]{4}-)";
	private static final Pattern LONG_FORM_PERSON_NUMBER = Pattern.compile(
		PERSON_NUMBER_START + "(?:19|20)\\d{6}(?:%2[Dd]|[-+])?[0-9A-Za-z]{4}" + PERSON_NUMBER_END);
	private static final String PERSON_NUMBER_REPLACEMENT = "[REDACTED-PNR]";

	// A partyId stays readable: it is opaque, and incidents are traced by it
	private static final Set<Category> PII_CATEGORIES_EXCEPT_UUID = EnumSet.of(PERSONAL_NUMBER, PHONE_NUMBER, EMAIL);

	// Not LogUtils.sanitizeForLogging: it strips å, ä, ö and % too
	private static final Pattern LINE_BREAKING_CHARACTER = Pattern.compile("[\\x00-\\x1F\\x7F\\u0085\\u2028\\u2029]");

	private static final String CAUSE_SEPARATOR = " | caused by: ";

	private Redactor() {}

	public static String redact(final String text) {
		return ofNullable(text)
			.map(Redactor::replaceLineBreakingCharacters)
			.map(Redactor::redactApiKey)
			.map(Redactor::maskPersonalData)
			.orElse(null);
	}

	/**
	 * One redacted line for a throwable and its causes. Log this instead of the throwable, whose stack trace is not
	 * redacted.
	 */
	public static String describeRedacted(final Throwable throwable) {
		final var description = new StringBuilder();

		var current = throwable;
		while (current != null) {
			if (!description.isEmpty()) {
				description.append(CAUSE_SEPARATOR);
			}
			description.append(current.getClass().getSimpleName())
				.append(": ")
				.append(redact(current.getMessage()));

			final var cause = current.getCause();
			if (cause == current) {
				break;
			}
			current = cause;
		}

		return description.toString();
	}

	private static String replaceLineBreakingCharacters(final String text) {
		return LINE_BREAKING_CHARACTER.matcher(text).replaceAll(" ");
	}

	private static String redactApiKey(final String text) {
		return API_KEY_QUERY_PARAMETER.matcher(text).replaceAll(API_KEY_REPLACEMENT);
	}

	private static String maskPersonalData(final String text) {
		final var withoutLongFormPersonNumbers = LONG_FORM_PERSON_NUMBER.matcher(text).replaceAll(PERSON_NUMBER_REPLACEMENT);
		return PiiMasker.maskPii(withoutLongFormPersonNumbers, PII_CATEGORIES_EXCEPT_UUID);
	}
}
