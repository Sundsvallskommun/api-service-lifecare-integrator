package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "Who the payment is paid to, in place of the payee's own details")
public class PaymentRecipient {

	@Schema(description = "The name", examples = "Anna Andersson")
	private String name;

	@Schema(description = "The care-of address", examples = "c/o Andersson")
	private String careOf;

	@Schema(description = "The street address", examples = "Storgatan 1")
	private String address;

	@Schema(description = "The postal code", examples = "85230")
	private String zipCode;

	@Schema(description = "The postal town", examples = "Sundsvall")
	private String city;

	public static PaymentRecipient create() {
		return new PaymentRecipient();
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public PaymentRecipient withName(final String name) {
		this.name = name;
		return this;
	}

	public String getCareOf() {
		return careOf;
	}

	public void setCareOf(final String careOf) {
		this.careOf = careOf;
	}

	public PaymentRecipient withCareOf(final String careOf) {
		this.careOf = careOf;
		return this;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(final String address) {
		this.address = address;
	}

	public PaymentRecipient withAddress(final String address) {
		this.address = address;
		return this;
	}

	public String getZipCode() {
		return zipCode;
	}

	public void setZipCode(final String zipCode) {
		this.zipCode = zipCode;
	}

	public PaymentRecipient withZipCode(final String zipCode) {
		this.zipCode = zipCode;
		return this;
	}

	public String getCity() {
		return city;
	}

	public void setCity(final String city) {
		this.city = city;
	}

	public PaymentRecipient withCity(final String city) {
		this.city = city;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentRecipient that = (PaymentRecipient) o;
		return Objects.equals(name, that.name)
			&& Objects.equals(careOf, that.careOf)
			&& Objects.equals(address, that.address)
			&& Objects.equals(zipCode, that.zipCode)
			&& Objects.equals(city, that.city);
	}

	@Override
	public int hashCode() {
		return Objects.hash(name, careOf, address, zipCode, city);
	}

	@Override
	public String toString() {
		return "PaymentRecipient{" +
			"name='" + name + '\'' +
			", careOf='" + careOf + '\'' +
			", address='" + address + '\'' +
			", zipCode='" + zipCode + '\'' +
			", city='" + city + '\'' +
			'}';
	}
}
