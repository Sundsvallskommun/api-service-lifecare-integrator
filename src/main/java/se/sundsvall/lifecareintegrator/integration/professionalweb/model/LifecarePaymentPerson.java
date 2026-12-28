package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A person a payment concerns. */
public class LifecarePaymentPerson extends LifecareObject {

	private String name;

	private String personIdFormatted;

	private String personIdAndName;

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getPersonIdFormatted() {
		return personIdFormatted;
	}

	public void setPersonIdFormatted(final String personIdFormatted) {
		this.personIdFormatted = personIdFormatted;
	}

	public String getPersonIdAndName() {
		return personIdAndName;
	}

	public void setPersonIdAndName(final String personIdAndName) {
		this.personIdAndName = personIdAndName;
	}
}
