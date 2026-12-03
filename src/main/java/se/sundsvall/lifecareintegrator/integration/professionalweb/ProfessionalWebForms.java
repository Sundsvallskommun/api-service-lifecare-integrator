package se.sundsvall.lifecareintegrator.integration.professionalweb;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Encodes and changes form fields the way a browser posts them, for the sign-in forms and the prints' parameter
 * questions.
 */
public final class ProfessionalWebForms {

	private static final Pattern FIELD_SEPARATOR = Pattern.compile("&");

	private ProfessionalWebForms() {}

	/**
	 * Encodes the fields in the order given, so a name may occur more than once as it does in a browser form.
	 *
	 * @param  fields the name and value of each field
	 * @return        the application/x-www-form-urlencoded body
	 */
	public static byte[] encode(final List<? extends Map.Entry<String, String>> fields) {
		return fields.stream()
			.map(field -> URLEncoder.encode(field.getKey(), UTF_8) + "=" + URLEncoder.encode(field.getValue(), UTF_8))
			.collect(Collectors.joining("&"))
			.getBytes(UTF_8);
	}

	/**
	 * Gives every field called {@code name} the value {@code value}, keeping all other fields as they were.
	 *
	 * @param  form  an application/x-www-form-urlencoded body
	 * @param  name  the field to change
	 * @param  value its new value
	 * @return       the body with the field changed
	 */
	public static byte[] replaceValue(final byte[] form, final String name, final String value) {
		return FIELD_SEPARATOR.splitAsStream(new String(form, UTF_8))
			.map(field -> replaceValue(field, name, value))
			.collect(Collectors.joining("&"))
			.getBytes(UTF_8);
	}

	private static String replaceValue(final String field, final String name, final String value) {
		if (!name.equals(URLDecoder.decode(field.split("=", 2)[0], UTF_8))) {
			return field;
		}
		return URLEncoder.encode(name, UTF_8) + "=" + URLEncoder.encode(value, UTF_8);
	}
}
