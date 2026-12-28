package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

/** A payee of the person a service belongs to. */
public class LifecarePayee {

	private Integer payeeId;

	private String payeeName;

	private Integer paymentMethod;

	private String paymentMethodText;

	private String clearing;

	private String accountNumber;

	private String name;

	private String streetAddress;

	private String careOfAddress;

	private String postalCode;

	private String postalAddress;

	private Boolean isActive;

	public Integer getPayeeId() {
		return payeeId;
	}

	public void setPayeeId(final Integer payeeId) {
		this.payeeId = payeeId;
	}

	public String getPayeeName() {
		return payeeName;
	}

	public void setPayeeName(final String payeeName) {
		this.payeeName = payeeName;
	}

	public Integer getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(final Integer paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public String getPaymentMethodText() {
		return paymentMethodText;
	}

	public void setPaymentMethodText(final String paymentMethodText) {
		this.paymentMethodText = paymentMethodText;
	}

	public String getClearing() {
		return clearing;
	}

	public void setClearing(final String clearing) {
		this.clearing = clearing;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public void setAccountNumber(final String accountNumber) {
		this.accountNumber = accountNumber;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getStreetAddress() {
		return streetAddress;
	}

	public void setStreetAddress(final String streetAddress) {
		this.streetAddress = streetAddress;
	}

	public String getCareOfAddress() {
		return careOfAddress;
	}

	public void setCareOfAddress(final String careOfAddress) {
		this.careOfAddress = careOfAddress;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(final String postalCode) {
		this.postalCode = postalCode;
	}

	public String getPostalAddress() {
		return postalAddress;
	}

	public void setPostalAddress(final String postalAddress) {
		this.postalAddress = postalAddress;
	}

	public Boolean getIsActive() {
		return isActive;
	}

	public void setIsActive(final Boolean isActive) {
		this.isActive = isActive;
	}
}
