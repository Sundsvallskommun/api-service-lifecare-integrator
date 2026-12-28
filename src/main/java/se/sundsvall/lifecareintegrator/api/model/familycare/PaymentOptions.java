package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "What a payment on a service can be registered with, from Lifecare's proposal for a new payment")
public class PaymentOptions {

	@ArraySchema(schema = @Schema(description = "The payment methods in use on the service"))
	private List<PaymentMethod> paymentMethods;

	@ArraySchema(schema = @Schema(description = "The active payees of the service's person"))
	private List<Payee> payees;

	@ArraySchema(schema = @Schema(description = "The service's posting rows; a payment is booked on one of their purposes"))
	private List<PaymentPosting> postings;

	@ArraySchema(schema = @Schema(description = "The service's balances"))
	private List<PaymentBalance> balances;

	@ArraySchema(schema = @Schema(description = "The months Lifecare takes payments for"))
	private List<PaymentConcernMonth> concernMonths;

	@Schema(description = "Values to start a new payment from")
	private PaymentProposal proposal;

	public static PaymentOptions create() {
		return new PaymentOptions();
	}

	public List<PaymentMethod> getPaymentMethods() {
		return paymentMethods;
	}

	public void setPaymentMethods(final List<PaymentMethod> paymentMethods) {
		this.paymentMethods = paymentMethods;
	}

	public PaymentOptions withPaymentMethods(final List<PaymentMethod> paymentMethods) {
		this.paymentMethods = paymentMethods;
		return this;
	}

	public List<Payee> getPayees() {
		return payees;
	}

	public void setPayees(final List<Payee> payees) {
		this.payees = payees;
	}

	public PaymentOptions withPayees(final List<Payee> payees) {
		this.payees = payees;
		return this;
	}

	public List<PaymentPosting> getPostings() {
		return postings;
	}

	public void setPostings(final List<PaymentPosting> postings) {
		this.postings = postings;
	}

	public PaymentOptions withPostings(final List<PaymentPosting> postings) {
		this.postings = postings;
		return this;
	}

	public List<PaymentBalance> getBalances() {
		return balances;
	}

	public void setBalances(final List<PaymentBalance> balances) {
		this.balances = balances;
	}

	public PaymentOptions withBalances(final List<PaymentBalance> balances) {
		this.balances = balances;
		return this;
	}

	public List<PaymentConcernMonth> getConcernMonths() {
		return concernMonths;
	}

	public void setConcernMonths(final List<PaymentConcernMonth> concernMonths) {
		this.concernMonths = concernMonths;
	}

	public PaymentOptions withConcernMonths(final List<PaymentConcernMonth> concernMonths) {
		this.concernMonths = concernMonths;
		return this;
	}

	public PaymentProposal getProposal() {
		return proposal;
	}

	public void setProposal(final PaymentProposal proposal) {
		this.proposal = proposal;
	}

	public PaymentOptions withProposal(final PaymentProposal proposal) {
		this.proposal = proposal;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final PaymentOptions that = (PaymentOptions) o;
		return Objects.equals(paymentMethods, that.paymentMethods)
			&& Objects.equals(payees, that.payees)
			&& Objects.equals(postings, that.postings)
			&& Objects.equals(balances, that.balances)
			&& Objects.equals(concernMonths, that.concernMonths)
			&& Objects.equals(proposal, that.proposal);
	}

	@Override
	public int hashCode() {
		return Objects.hash(paymentMethods, payees, postings, balances, concernMonths, proposal);
	}

	@Override
	public String toString() {
		return "PaymentOptions{" +
			"paymentMethods=" + paymentMethods +
			", payees=" + payees +
			", postings=" + postings +
			", balances=" + balances +
			", concernMonths=" + concernMonths +
			", proposal=" + proposal +
			'}';
	}
}
