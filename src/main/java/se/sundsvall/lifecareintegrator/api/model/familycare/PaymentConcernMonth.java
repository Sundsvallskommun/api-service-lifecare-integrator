package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A month Lifecare takes payments for")
public class PaymentConcernMonth {

	@Schema(description = "The month, yyyy-MM", examples = "2026-09")
	private String month;

	@Schema(description = "The month as Lifecare names it", examples = "September 2026")
	private String label;

	public static PaymentConcernMonth create() {
		return new PaymentConcernMonth();
	}

	public String getMonth() {
		return month;
	}

	public void setMonth(final String month) {
		this.month = month;
	}

	public PaymentConcernMonth withMonth(final String month) {
		this.month = month;
		return this;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(final String label) {
		this.label = label;
	}

	public PaymentConcernMonth withLabel(final String label) {
		this.label = label;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentConcernMonth that = (PaymentConcernMonth) o;
		return Objects.equals(month, that.month)
			&& Objects.equals(label, that.label);
	}

	@Override
	public int hashCode() {
		return Objects.hash(month, label);
	}

	@Override
	public String toString() {
		return "PaymentConcernMonth{" +
			"month='" + month + '\'' +
			", label='" + label + '\'' +
			'}';
	}
}
