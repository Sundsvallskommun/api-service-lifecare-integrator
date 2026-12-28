package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A month Lifecare takes payments for, as yyyyMM. */
public class LifecarePaymentConcernMonth {

	private String concernMonth;

	private String displayMonth;

	public String getConcernMonth() {
		return concernMonth;
	}

	public void setConcernMonth(final String concernMonth) {
		this.concernMonth = concernMonth;
	}

	public String getDisplayMonth() {
		return displayMonth;
	}

	public void setDisplayMonth(final String displayMonth) {
		this.displayMonth = displayMonth;
	}
}
