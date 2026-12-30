package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The payments registered on a service in Lifecare")
public class RegisteredPaymentsResponse {

	@ArraySchema(schema = @Schema(description = "The payments, the latest payment date first"))
	private List<RegisteredPayment> payments;

	public static RegisteredPaymentsResponse create() {
		return new RegisteredPaymentsResponse();
	}

	public List<RegisteredPayment> getPayments() {
		return payments;
	}

	public void setPayments(final List<RegisteredPayment> payments) {
		this.payments = payments;
	}

	public RegisteredPaymentsResponse withPayments(final List<RegisteredPayment> payments) {
		this.payments = payments;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RegisteredPaymentsResponse that = (RegisteredPaymentsResponse) o;
		return Objects.equals(payments, that.payments);
	}

	@Override
	public int hashCode() {
		return Objects.hash(payments);
	}

	@Override
	public String toString() {
		return "RegisteredPaymentsResponse{" +
			"payments=" + payments +
			'}';
	}
}
