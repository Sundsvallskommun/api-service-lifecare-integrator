package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "A payment method a service offers")
public class PaymentMethod {

	@Schema(description = "The payment method's code in Lifecare", examples = "14")
	private Integer code;

	@Schema(description = "The payment method's name", examples = "Bankgiro via Plusgiro")
	private String name;

	@Schema(description = "Whether a payment with the method may have a local payment number", examples = "false")
	private Boolean localNumberEnabled;

	@Schema(description = "Whether a payment with the method must have a local payment number", examples = "false")
	private Boolean localNumberMandatory;

	public static PaymentMethod create() {
		return new PaymentMethod();
	}

	public Integer getCode() {
		return code;
	}

	public void setCode(final Integer code) {
		this.code = code;
	}

	public PaymentMethod withCode(final Integer code) {
		this.code = code;
		return this;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public PaymentMethod withName(final String name) {
		this.name = name;
		return this;
	}

	public Boolean getLocalNumberEnabled() {
		return localNumberEnabled;
	}

	public void setLocalNumberEnabled(final Boolean localNumberEnabled) {
		this.localNumberEnabled = localNumberEnabled;
	}

	public PaymentMethod withLocalNumberEnabled(final Boolean localNumberEnabled) {
		this.localNumberEnabled = localNumberEnabled;
		return this;
	}

	public Boolean getLocalNumberMandatory() {
		return localNumberMandatory;
	}

	public void setLocalNumberMandatory(final Boolean localNumberMandatory) {
		this.localNumberMandatory = localNumberMandatory;
	}

	public PaymentMethod withLocalNumberMandatory(final Boolean localNumberMandatory) {
		this.localNumberMandatory = localNumberMandatory;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentMethod that = (PaymentMethod) o;
		return Objects.equals(code, that.code)
			&& Objects.equals(name, that.name)
			&& Objects.equals(localNumberEnabled, that.localNumberEnabled)
			&& Objects.equals(localNumberMandatory, that.localNumberMandatory);
	}

	@Override
	public int hashCode() {
		return Objects.hash(code, name, localNumberEnabled, localNumberMandatory);
	}

	@Override
	public String toString() {
		return "PaymentMethod{" +
			"code=" + code +
			", name='" + name + '\'' +
			", localNumberEnabled=" + localNumberEnabled +
			", localNumberMandatory=" + localNumberMandatory +
			'}';
	}
}
