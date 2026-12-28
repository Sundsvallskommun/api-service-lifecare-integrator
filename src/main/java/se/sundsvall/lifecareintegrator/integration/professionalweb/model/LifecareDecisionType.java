package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/**
 * A decision type, as the proposal lists it and as a saved decision carries it in {@code type}. Its category is the
 * integer {@code type}.
 */
public class LifecareDecisionType extends LifecareObject {

	private Integer code;

	private String name;

	private Integer type;

	private Boolean isActive;

	private Boolean requiresFromDate;

	private Boolean requiresToDate;

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public Integer getType() {
		return type;
	}

	public void setType(final Integer type) {
		this.type = type;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(final Boolean isActive) {
		this.isActive = isActive;
	}

	public Boolean getRequiresFromDate() {
		return requiresFromDate;
	}

	public void setRequiresFromDate(final Boolean requiresFromDate) {
		this.requiresFromDate = requiresFromDate;
	}

	public Boolean getRequiresToDate() {
		return requiresToDate;
	}

	public void setRequiresToDate(final Boolean requiresToDate) {
		this.requiresToDate = requiresToDate;
	}
}
