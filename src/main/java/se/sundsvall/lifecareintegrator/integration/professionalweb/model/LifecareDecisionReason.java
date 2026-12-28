package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.util.List;

/**
 * A node of a decision type's reasons (Decision/GetMappedDecisionReasons): a heading without a reason code, or a
 * reason, each with the nodes under it.
 */
public class LifecareDecisionReason {

	private String header;

	private String name;

	private Integer reasonCode;

	private List<LifecareDecisionReason> options;

	public String getHeader() {
		return header;
	}

	public void setHeader(final String header) {
		this.header = header;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public Integer getReasonCode() {
		return reasonCode;
	}

	public void setReasonCode(final Integer reasonCode) {
		this.reasonCode = reasonCode;
	}

	public List<LifecareDecisionReason> getOptions() {
		return options;
	}

	public void setOptions(final List<LifecareDecisionReason> options) {
		this.options = options;
	}
}
