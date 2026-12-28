package se.sundsvall.lifecareintegrator.service.payment;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import se.sundsvall.lifecareintegrator.api.model.familycare.Payee;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentBalance;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentConcernMonth;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentMethod;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentPosting;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareBalance;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayee;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentMethod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePosting;

import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.ADDRESS_PAYEE_ID;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.isCancelled;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.isTrue;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.listOf;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.toDigits;

/** Lifecare's payment answers in the service's own models. The personnummer on Lifecare's rows is left behind. */
final class PaymentViewMapper {

	private static final Pattern LIFECARE_MONTH = Pattern.compile("^\\d{6}$");
	private static final Comparator<LifecareLatestPayment> NEWEST_PAY_DATE_FIRST = Comparator
		.comparing((final LifecareLatestPayment payment) -> Objects.toString(payment.payDate(), ""))
		.reversed();

	private PaymentViewMapper() {}

	static PaymentOptions toPaymentOptions(final LifecarePaymentForCreate proposal, final List<LifecareLatestPayment> registered) {
		final var methods = listOf(proposal.paymentMethods());
		return PaymentOptions.create()
			.withPaymentMethods(methods.stream().filter(method -> isTrue(method.inUse())).map(PaymentViewMapper::toPaymentMethod).toList())
			.withPayees(listOf(proposal.payees()).stream().filter(PaymentViewMapper::isOffered).map(payee -> toPayee(payee, methods)).toList())
			.withPostings(listOf(Optional.ofNullable(proposal.payment()).map(LifecarePayment::postings).orElse(null)).stream().map(PaymentViewMapper::toPosting).toList())
			.withBalances(listOf(proposal.balances()).stream().map(PaymentViewMapper::toBalance).toList())
			.withConcernMonths(listOf(proposal.paymentConcernMonths()).stream()
				.map(month -> PaymentConcernMonth.create().withMonth(toMonth(month.concernMonth())).withLabel(month.displayMonth()))
				.toList())
			.withProposal(toProposal(proposal, registered));
	}

	/** The address payee is offered whether active or not. */
	private static boolean isOffered(final LifecarePayee payee) {
		return isTrue(payee.isActive()) || Objects.equals(payee.payeeId(), ADDRESS_PAYEE_ID);
	}

	static List<RegisteredPayment> toRegisteredPayments(final List<LifecareLatestPayment> registered) {
		return registered.stream()
			.sorted(NEWEST_PAY_DATE_FIRST)
			.map(payment -> RegisteredPayment.create()
				.withId(payment.paymentId())
				.withPayDate(payment.payDate())
				.withConcernedMonth(toMonth(payment.concernedMonth()))
				.withAmount(payment.amount())
				.withRecipient(toEmptyWhenNull(payment.name()))
				.withPaymentMethod(toEmptyWhenNull(payment.paymentMethodText()))
				.withCancelled(isCancelled(payment))
				.withStatus(toEmptyWhenNull(payment.statusText())))
			.toList();
	}

	/** Lifecare's yyyyMM as yyyy-MM; anything else is passed on as it came. */
	static String toMonth(final String concernedMonth) {
		if (concernedMonth != null && LIFECARE_MONTH.matcher(concernedMonth).matches()) {
			return concernedMonth.substring(0, 4) + "-" + concernedMonth.substring(4);
		}
		return toEmptyWhenNull(concernedMonth);
	}

	/** Lifecare's payment date, what is left on the balances, and the active payee the latest standing payment went to. */
	private static PaymentProposal toProposal(final LifecarePaymentForCreate proposal, final List<LifecareLatestPayment> registered) {
		final var remaining = listOf(proposal.balances()).stream()
			.map(LifecareBalance::balanceAmount)
			.filter(Objects::nonNull)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		final var latestAccount = registered.stream()
			.filter(payment -> !isCancelled(payment))
			.sorted(NEWEST_PAY_DATE_FIRST)
			.findFirst()
			.map(payment -> toDigits(payment.accountNumber()))
			.filter(account -> !account.isEmpty());
		final var payeeId = latestAccount.flatMap(account -> listOf(proposal.payees()).stream()
			.filter(payee -> isTrue(payee.isActive()) && toDigits(payee.accountNumber()).equals(account))
			.map(LifecarePayee::payeeId)
			.findFirst());
		return PaymentProposal.create()
			.withPaymentDate(Optional.ofNullable(proposal.payment()).map(LifecarePayment::payDate).orElse(null))
			.withAmount(Optional.of(remaining).filter(amount -> amount.signum() > 0).orElse(null))
			.withPayeeId(payeeId.orElse(null));
	}

	/** Lifecare's address payee has no payment method text of its own, so the payment method's name stands in. */
	private static Payee toPayee(final LifecarePayee payee, final List<LifecarePaymentMethod> methods) {
		final var paymentMethod = Optional.ofNullable(payee.paymentMethodText())
			.or(() -> methods.stream()
				.filter(method -> Objects.equals(method.paymentCode(), payee.paymentMethod()))
				.map(LifecarePaymentMethod::payment)
				.filter(Objects::nonNull)
				.findFirst())
			.orElse("");
		return Payee.create()
			.withId(payee.payeeId())
			.withLabel(Optional.ofNullable(payee.payeeName()).or(() -> Optional.ofNullable(payee.name())).orElse(""))
			.withName(toEmptyWhenNull(payee.name()))
			.withPaymentMethodCode(payee.paymentMethod())
			.withPaymentMethod(paymentMethod)
			.withClearing(toEmptyWhenNull(payee.clearing()))
			.withAccountNumber(toEmptyWhenNull(payee.accountNumber()))
			.withStreetAddress(toEmptyWhenNull(payee.streetAddress()))
			.withCareOfAddress(toEmptyWhenNull(payee.careOfAddress()))
			.withPostalCode(toEmptyWhenNull(payee.postalCode()))
			.withPostalAddress(toEmptyWhenNull(payee.postalAddress()));
	}

	private static PaymentMethod toPaymentMethod(final LifecarePaymentMethod method) {
		return PaymentMethod.create()
			.withCode(method.paymentCode())
			.withName(method.payment())
			.withLocalNumberEnabled(isTrue(method.localNumberEnabled()))
			.withLocalNumberMandatory(isTrue(method.localNumberMandatory()));
	}

	/** A posting row without a purpose text is named by its purpose code. */
	private static PaymentPosting toPosting(final LifecarePosting posting) {
		return PaymentPosting.create()
			.withPurpose(posting.purpose())
			.withText(Optional.ofNullable(posting.purposeText()).orElseGet(() -> Objects.toString(posting.purpose(), "")));
	}

	private static PaymentBalance toBalance(final LifecareBalance balance) {
		return PaymentBalance.create()
			.withName(toEmptyWhenNull(balance.name()).trim())
			.withApprovedAmount(balance.approvedAmount())
			.withBookedAmount(balance.bookedAmount())
			.withBalanceAmount(balance.balanceAmount());
	}

	private static String toEmptyWhenNull(final String value) {
		return Objects.toString(value, "");
	}
}
