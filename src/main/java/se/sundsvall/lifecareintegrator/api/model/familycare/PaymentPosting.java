package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A posting row of a service")
public class PaymentPosting {

	@Schema(description = "The purpose's code in Lifecare", examples = "1")
	private Integer purpose;

	@Schema(description = "The purpose as text", examples = "Försörjningsstöd")
	private String text;

	public static PaymentPosting create() {
		return new PaymentPosting();
	}

	public Integer getPurpose() {
		return purpose;
	}

	public void setPurpose(final Integer purpose) {
		this.purpose = purpose;
	}

	public PaymentPosting withPurpose(final Integer purpose) {
		this.purpose = purpose;
		return this;
	}

	public String getText() {
		return text;
	}

	public void setText(final String text) {
		this.text = text;
	}

	public PaymentPosting withText(final String text) {
		this.text = text;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentPosting that = (PaymentPosting) o;
		return Objects.equals(purpose, that.purpose)
			&& Objects.equals(text, that.text);
	}

	@Override
	public int hashCode() {
		return Objects.hash(purpose, text);
	}

	@Override
	public String toString() {
		return "PaymentPosting{" +
			"purpose=" + purpose +
			", text='" + text + '\'' +
			'}';
	}
}
