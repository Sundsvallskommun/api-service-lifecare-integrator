package se.sundsvall.lifecareintegrator.integration.professionalweb.session;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.util.StringUtils;

/**
 * One HTML form of the sign-in flow, read off the page rather than hardcoded, since the identity provider owns the
 * field names.
 *
 * @param action        absolute URL the form posts to
 * @param fields        every field the form carries, hidden state included, ready to be posted back
 * @param passwordField the name of the password field, when this form is a sign-in form
 * @param usernameField the name of the field the username belongs in, when this form is a sign-in form
 * @param codeField     the name of the field the one-time code belongs in, when this form asks for one
 */
public record SignInForm(String action, Map<String, String> fields, String passwordField, String usernameField, String codeField) {

	/**
	 * MobilityGuard's visible boxes sit outside the form; on submit the page script copies their values into these hidden
	 * fields, so filling them sends what the page sends.
	 */
	static final String MOBILITYGUARD_USERNAME = "uid";
	static final String MOBILITYGUARD_PASSWORD = "otp";

	/**
	 * The hidden field MobilityGuard's TOTP login posts the code in. Its page holds both forms; the code form's submit
	 * stays disabled until the credentials are accepted, which is the only sign of which step the page is on.
	 */
	static final String MOBILITYGUARD_CODE = "token";

	private static final Pattern USERNAME_HINT = Pattern.compile("user|login|uid|account", Pattern.CASE_INSENSITIVE);
	private static final List<String> IGNORED_TYPES = List.of("submit", "button", "reset", "image");

	public boolean isSignIn() {
		return passwordField != null;
	}

	public boolean isOneTimeCode() {
		return codeField != null;
	}

	/**
	 * The form that carries the flow forward: one asking for a code, else one with a password field, else the first, which
	 * posts a SAML assertion onwards. {@code pageUrl} resolves a relative or empty action.
	 */
	public static Optional<SignInForm> extract(final String html, final String pageUrl) {
		final var forms = Jsoup.parse(html, pageUrl).select("form").stream()
			.map(form -> read(form, pageUrl))
			.toList();

		return forms.stream()
			.filter(SignInForm::isOneTimeCode)
			.findFirst()
			.or(() -> forms.stream().filter(SignInForm::isSignIn).findFirst())
			.or(() -> forms.stream().findFirst());
	}

	private static SignInForm read(final Element form, final String pageUrl) {
		final var fields = new LinkedHashMap<String, String>();
		String passwordField = null;
		String firstTextField = null;
		String hintedUsernameField = null;

		for (final var input : form.select("input[name]")) {
			final var name = input.attr("name");
			final var type = input.attr("type").toLowerCase(Locale.ROOT);
			if (!StringUtils.hasText(name) || IGNORED_TYPES.contains(type)) {
				continue;
			}
			fields.put(name, input.attr("value"));

			if ("password".equals(type)) {
				passwordField = Optional.ofNullable(passwordField).orElse(name);
			} else if (!"hidden".equals(type)) {
				hintedUsernameField = firstHint(hintedUsernameField, name);
				firstTextField = firstText(firstTextField, name, type);
			}
		}
		for (final var select : form.select("select[name]")) {
			Optional.ofNullable(select.selectFirst("option[selected]"))
				.or(() -> Optional.ofNullable(select.selectFirst("option")))
				.ifPresent(option -> fields.put(select.attr("name"), option.val()));
		}
		// The identity provider hands the SAML response back in textareas, not inputs.
		for (final var textarea : form.select("textarea[name]")) {
			fields.put(textarea.attr("name"), textarea.wholeText().trim());
		}

		final var action = resolve(form.attr("action"), pageUrl);

		if (fields.containsKey(MOBILITYGUARD_USERNAME) && fields.containsKey(MOBILITYGUARD_PASSWORD)) {
			return new SignInForm(action, fields, MOBILITYGUARD_PASSWORD, MOBILITYGUARD_USERNAME, null);
		}
		if (passwordField == null && fields.containsKey(MOBILITYGUARD_CODE) && acceptsSubmit(form)) {
			return new SignInForm(action, fields, null, null, MOBILITYGUARD_CODE);
		}
		if (passwordField == null) {
			return new SignInForm(action, fields, null, null, null);
		}
		// An ASP.NET login page signs in only when the button's name comes with the form
		Optional.ofNullable(form.selectFirst("input[type=submit][name]"))
			.ifPresent(button -> fields.put(button.attr("name"), button.val()));
		return new SignInForm(action, fields, passwordField, Optional.ofNullable(hintedUsernameField).orElse(firstTextField), null);
	}

	private static boolean acceptsSubmit(final Element form) {
		return form.select("[type=submit][disabled]").isEmpty();
	}

	private static String firstHint(final String current, final String name) {
		if (current == null && USERNAME_HINT.matcher(name).find()) {
			return name;
		}
		return current;
	}

	private static String firstText(final String current, final String name, final String type) {
		if (current == null && List.of("text", "email", "").contains(type)) {
			return name;
		}
		return current;
	}

	/** An empty action means the form posts back to the page it came from. */
	private static String resolve(final String action, final String pageUrl) {
		if (!StringUtils.hasText(action)) {
			return pageUrl;
		}
		return URI.create(pageUrl).resolve(action.trim()).toString();
	}
}
