package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A payee of the service's person")
public class Payee {

	@Schema(description = "The payee's id in Lifecare. 2147483646 is Lifecare's payee that pays to an address", examples = "2")
	private Integer id;

	@Schema(description = "The payee's label", examples = "Konto A")
	private String label;

	@Schema(description = "The account holder's name", examples = "Anna Andersson")
	private String name;

	@Schema(description = "The code of the payee's payment method", examples = "14")
	private Integer paymentMethodCode;

	@Schema(description = "The name of the payee's payment method", examples = "Bankgiro via Plusgiro")
	private String paymentMethod;

	@Schema(description = "The clearing number", examples = "8420")
	private String clearing;

	@Schema(description = "The account number", examples = "11111111")
	private String accountNumber;

	@Schema(description = "The street address", examples = "Storgatan 1")
	private String streetAddress;

	@Schema(description = "The care-of address", examples = "c/o Andersson")
	private String careOfAddress;

	@Schema(description = "The postal code", examples = "85230")
	private String postalCode;

	@Schema(description = "The postal town", examples = "Sundsvall")
	private String postalAddress;

	public static Payee create() {
		return new Payee();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public Payee withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getLabel() {
		return label;
	}

	public void setLabel(final String label) {
		this.label = label;
	}

	public Payee withLabel(final String label) {
		this.label = label;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public Payee withName(final String name) {
		this.name = name;
		return this;
	}

	public Integer getPaymentMethodCode() {
		return paymentMethodCode;
	}

	public void setPaymentMethodCode(final Integer paymentMethodCode) {
		this.paymentMethodCode = paymentMethodCode;
	}

	public Payee withPaymentMethodCode(final Integer paymentMethodCode) {
		this.paymentMethodCode = paymentMethodCode;
		return this;
	}

	public String getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(final String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public Payee withPaymentMethod(final String paymentMethod) {
		this.paymentMethod = paymentMethod;
		return this;
	}

	public String getClearing() {
		return clearing;
	}

	public void setClearing(final String clearing) {
		this.clearing = clearing;
	}

	public Payee withClearing(final String clearing) {
		this.clearing = clearing;
		return this;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public void setAccountNumber(final String accountNumber) {
		this.accountNumber = accountNumber;
	}

	public Payee withAccountNumber(final String accountNumber) {
		this.accountNumber = accountNumber;
		return this;
	}

	public String getStreetAddress() {
		return streetAddress;
	}

	public void setStreetAddress(final String streetAddress) {
		this.streetAddress = streetAddress;
	}

	public Payee withStreetAddress(final String streetAddress) {
		this.streetAddress = streetAddress;
		return this;
	}

	public String getCareOfAddress() {
		return careOfAddress;
	}

	public void setCareOfAddress(final String careOfAddress) {
		this.careOfAddress = careOfAddress;
	}

	public Payee withCareOfAddress(final String careOfAddress) {
		this.careOfAddress = careOfAddress;
		return this;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(final String postalCode) {
		this.postalCode = postalCode;
	}

	public Payee withPostalCode(final String postalCode) {
		this.postalCode = postalCode;
		return this;
	}

	public String getPostalAddress() {
		return postalAddress;
	}

	public void setPostalAddress(final String postalAddress) {
		this.postalAddress = postalAddress;
	}

	public Payee withPostalAddress(final String postalAddress) {
		this.postalAddress = postalAddress;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final Payee that = (Payee) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(label, that.label)
			&& Objects.equals(name, that.name)
			&& Objects.equals(paymentMethodCode, that.paymentMethodCode)
			&& Objects.equals(paymentMethod, that.paymentMethod)
			&& Objects.equals(clearing, that.clearing)
			&& Objects.equals(accountNumber, that.accountNumber)
			&& Objects.equals(streetAddress, that.streetAddress)
			&& Objects.equals(careOfAddress, that.careOfAddress)
			&& Objects.equals(postalCode, that.postalCode)
			&& Objects.equals(postalAddress, that.postalAddress);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, label, name, paymentMethodCode, paymentMethod, clearing, accountNumber, streetAddress, careOfAddress, postalCode, postalAddress);
	}

	@Override
	public String toString() {
		return "Payee{" +
			"id=" + id +
			", label='" + label + '\'' +
			", name='" + name + '\'' +
			", paymentMethodCode=" + paymentMethodCode +
			", paymentMethod='" + paymentMethod + '\'' +
			", clearing='" + clearing + '\'' +
			", accountNumber='" + accountNumber + '\'' +
			", streetAddress='" + streetAddress + '\'' +
			", careOfAddress='" + careOfAddress + '\'' +
			", postalCode='" + postalCode + '\'' +
			", postalAddress='" + postalAddress + '\'' +
			'}';
	}
}
