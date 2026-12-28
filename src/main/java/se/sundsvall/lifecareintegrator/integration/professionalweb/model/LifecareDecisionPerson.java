package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A person a decision concerns. */
public class LifecareDecisionPerson extends LifecareObject {

	private String personId;

	private String name;

	private Boolean coApplicant;

	private Boolean included;

	private String personIdFormatted;

	private String personIdAndName;

	private Boolean receivedDateIsInvalid;

	private Boolean isValid;

	public String getPersonId() {
		return personId;
	}

	public void setPersonId(final String personId) {
		this.personId = personId;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public Boolean getCoApplicant() {
		return coApplicant;
	}

	public void setCoApplicant(final Boolean coApplicant) {
		this.coApplicant = coApplicant;
	}

	public Boolean getIncluded() {
		return included;
	}

	public void setIncluded(final Boolean included) {
		this.included = included;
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

	public Boolean getReceivedDateIsInvalid() {
		return receivedDateIsInvalid;
	}

	public void setReceivedDateIsInvalid(final Boolean receivedDateIsInvalid) {
		this.receivedDateIsInvalid = receivedDateIsInvalid;
	}

	public Boolean getIsValid() {
		return isValid;
	}

	public void setIsValid(final Boolean isValid) {
		this.isValid = isValid;
	}
}
