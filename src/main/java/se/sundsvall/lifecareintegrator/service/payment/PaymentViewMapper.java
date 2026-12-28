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

import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.isCancelled;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.isTrue;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.listOf;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.toDigits;

/** Lifecare's payment answers in the service's own models. The personnummer on Lifecare's rows is left behind. */
final class PaymentViewMapper {

	private static final Pattern LIFECARE_MONTH = Pattern.compile("^\\d{6}$");
	private static final Comparator<LifecareLatestPayment> NEWEST_PAY_DATE_FIRST = Comparator
		.comparing((final LifecareLatestPayment payment) -> Objects.toString(payment.getPayDate(), ""))
		.reversed();

	private PaymentViewMapper() {}

	static PaymentOptions toPaymentOptions(final LifecarePaymentForCreate proposal, final List<LifecareLatestPayment> registered) {
		final var methods = listOf(proposal.getPaymentMethods());
		return PaymentOptions.create()
			.withPaymentMethods(methods.stream().filter(method -> isTrue(method.getInUse())).map(PaymentViewMapper::toPaymentMethod).toList())
			.withPayees(listOf(proposal.getPayees()).stream().filter(payee -> isTrue(payee.getIsActive())).map(payee -> toPayee(payee, methods)).toList())
			.withPostings(listOf(Optional.ofNullable(proposal.getPayment()).map(LifecarePayment::getPostings).orElse(null)).stream().map(PaymentViewMapper::toPosting).toList())
			.withBalances(listOf(proposal.getBalances()).stream().map(PaymentViewMapper::toBalance).toList())
			.withConcernMonths(listOf(proposal.getPaymentConcernMonths()).stream()
				.map(month -> PaymentConcernMonth.create().withMonth(toMonth(month.getConcernMonth())).withLabel(month.getDisplayMonth()))
				.toList())
			.withProposal(toProposal(proposal, registered));
	}

	static List<RegisteredPayment> toRegisteredPayments(final List<LifecareLatestPayment> registered) {
		return registered.stream()
			.sorted(NEWEST_PAY_DATE_FIRST)
			.map(payment -> RegisteredPayment.create()
				.withId(payment.getPaymentId())
				.withPayDate(payment.getPayDate())
				.withConcernedMonth(toMonth(payment.getConcernedMonth()))
				.withAmount(payment.getAmount())
				.withRecipient(toEmptyWhenNull(payment.getName()))
				.withPaymentMethod(toEmptyWhenNull(payment.getPaymentMethodText()))
				.withCancelled(isCancelled(payment))
				.withStatus(toEmptyWhenNull(payment.getStatusText())))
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
		final var remaining = listOf(proposal.getBalances()).stream()
			.map(LifecareBalance::getBalanceAmount)
			.filter(Objects::nonNull)
			.reduce(BigDecimal.ZERO, BigDecimal::add);
		final var latestAccount = registered.stream()
			.filter(payment -> !isCancelled(payment))
			.sorted(NEWEST_PAY_DATE_FIRST)
			.findFirst()
			.map(payment -> toDigits(payment.getAccountNumber()))
			.filter(account -> !account.isEmpty());
		final var payeeId = latestAccount.flatMap(account -> listOf(proposal.getPayees()).stream()
			.filter(payee -> isTrue(payee.getIsActive()) && toDigits(payee.getAccountNumber()).equals(account))
			.map(LifecarePayee::getPayeeId)
			.findFirst());
		return PaymentProposal.create()
			.withPaymentDate(Optional.ofNullable(proposal.getPayment()).map(LifecarePayment::getPayDate).orElse(null))
			.withAmount(Optional.of(remaining).filter(amount -> amount.signum() > 0).orElse(null))
			.withPayeeId(payeeId.orElse(null));
	}

	/** Lifecare's address payee has no payment method text of its own, so the payment method's name stands in. */
	private static Payee toPayee(final LifecarePayee payee, final List<LifecarePaymentMethod> methods) {
		final var paymentMethod = Optional.ofNullable(payee.getPaymentMethodText())
			.or(() -> methods.stream()
				.filter(method -> Objects.equals(method.getPaymentCode(), payee.getPaymentMethod()))
				.map(LifecarePaymentMethod::getPayment)
				.filter(Objects::nonNull)
				.findFirst())
			.orElse("");
		return Payee.create()
			.withId(payee.getPayeeId())
			.withLabel(Optional.ofNullable(payee.getPayeeName()).or(() -> Optional.ofNullable(payee.getName())).orElse(""))
			.withName(toEmptyWhenNull(payee.getName()))
			.withPaymentMethodCode(payee.getPaymentMethod())
			.withPaymentMethod(paymentMethod)
			.withClearing(toEmptyWhenNull(payee.getClearing()))
			.withAccountNumber(toEmptyWhenNull(payee.getAccountNumber()))
			.withStreetAddress(toEmptyWhenNull(payee.getStreetAddress()))
			.withCareOfAddress(toEmptyWhenNull(payee.getCareOfAddress()))
			.withPostalCode(toEmptyWhenNull(payee.getPostalCode()))
			.withPostalAddress(toEmptyWhenNull(payee.getPostalAddress()));
	}

	private static PaymentMethod toPaymentMethod(final LifecarePaymentMethod method) {
		return PaymentMethod.create()
			.withCode(method.getPaymentCode())
			.withName(method.getPayment())
			.withLocalNumberEnabled(isTrue(method.getLocalNumberEnabled()))
			.withLocalNumberMandatory(isTrue(method.getLocalNumberMandatory()));
	}

	/** A posting row without a purpose text is named by its purpose code. */
	private static PaymentPosting toPosting(final LifecarePosting posting) {
		return PaymentPosting.create()
			.withPurpose(posting.getPurpose())
			.withText(Optional.ofNullable(posting.getPurposeText()).orElseGet(() -> Objects.toString(posting.getPurpose(), "")));
	}

	private static PaymentBalance toBalance(final LifecareBalance balance) {
		return PaymentBalance.create()
			.withName(toEmptyWhenNull(balance.getName()).trim())
			.withApprovedAmount(balance.getApprovedAmount())
			.withBookedAmount(balance.getBookedAmount())
			.withBalanceAmount(balance.getBalanceAmount());
	}

	private static String toEmptyWhenNull(final String value) {
		return Objects.toString(value, "");
	}
}
