package se.sundsvall.lifecareintegrator.service.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentRecipient;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareBalance;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayee;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentPerson;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePosting;

import static java.math.BigDecimal.ZERO;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;

/**
 * Builds the Payment/Create body the way Lifecare's web app does: Lifecare's proposed payment with the request filled
 * in and the payee's details copied flat. Payment/Create moves money, so what cannot be decided safely is refused
 * before anything is sent.
 */
final class PaymentBodyBuilder {

	static final String METHOD_NOT_IN_USE = "The service has no payment method in use with code %s";
	static final String MONTH_NOT_OPEN = "Lifecare takes no payments for %s on the service";
	static final String NO_POSTING = "The service has no posting row in Lifecare";
	static final String PURPOSE_REQUIRED = "The service has more than one posting row, so the purpose must be given";
	static final String UNKNOWN_PURPOSE = "The service has no posting row with purpose %s";
	static final String NO_BALANCE = "The service has no balance in Lifecare. Check that its decision is registered there";
	static final String SEVERAL_BALANCES = "The service has more than one balance in Lifecare, which is not supported";
	static final String BALANCE_TOO_LOW = "The service's balance in Lifecare (%s) does not cover the amount %s. Check that its decision is registered there";
	static final String OVER_MAX_AMOUNT = "The amount is above Lifecare's maximum amount for a payment (%s)";
	static final String UNKNOWN_PAYEE = "The service's person has no active payee with id %s";
	static final String PAYEE_WITH_OTHER_METHOD = "The payee with id %s is paid with another payment method than %s";
	static final String RECIPIENT_REQUIRED = "A payment to the address payee needs the recipient's name";

	/** Lifecare's payee that pays to an address rather than an account. */
	static final int ADDRESS_PAYEE_ID = 2147483646;

	private static final Pattern NON_DIGITS = Pattern.compile("\\D");

	private PaymentBodyBuilder() {}

	static LifecarePayment build(final LifecarePaymentForCreate proposal, final RegisterPaymentRequest request) {
		final var amount = request.getAmount().stripTrailingZeros();
		final var paymentMethodCode = request.getPaymentMethodCode();
		if (listOf(proposal.paymentMethods()).stream().noneMatch(method -> isTrue(method.inUse()) && paymentMethodCode.equals(method.paymentCode()))) {
			throw refuse(METHOD_NOT_IN_USE.formatted(paymentMethodCode));
		}
		final var concernedMonth = request.getApplicationMonth().replace("-", "");
		if (listOf(proposal.paymentConcernMonths()).stream().noneMatch(month -> concernedMonth.equals(month.concernMonth()))) {
			throw refuse(MONTH_NOT_OPEN.formatted(request.getApplicationMonth()));
		}

		final var postings = Optional.ofNullable(proposal.payment()).map(LifecarePayment::postings).map(PaymentBodyBuilder::listOf).orElse(List.of());
		final var purpose = choosePurpose(postings, request.getPurpose());
		final var balance = pickBalance(listOf(proposal.balances()));
		final var balanceAmount = Optional.ofNullable(balance.balanceAmount()).orElse(ZERO);
		if (balanceAmount.compareTo(amount) < 0) {
			throw refuse(BALANCE_TOO_LOW.formatted(toPlain(balanceAmount), toPlain(amount)));
		}
		final var payment = proposal.payment();
		final var maxAmount = payment.maxAmountForPayment();
		if (maxAmount != null && amount.compareTo(maxAmount) > 0 && !isTrue(payment.notificationOnlyOfMaxAmountForPaymentActivated())) {
			throw refuse(OVER_MAX_AMOUNT.formatted(toPlain(maxAmount)));
		}
		final var payee = findPayee(listOf(proposal.payees()), request);
		return toBody(payment, request, amount, concernedMonth, payee, toBookedBalance(balance), toBookedPostings(postings, purpose, amount));
	}

	/** The standing payment Lifecare already has that the body would register again. */
	static Optional<LifecareLatestPayment> findSamePayment(final List<LifecareLatestPayment> registered, final LifecarePayment body) {
		final var account = toDigits(body.accountNumber());
		return registered.stream()
			.filter(payment -> !isCancelled(payment))
			.filter(payment -> payment.amount() != null && payment.amount().compareTo(body.amount()) == 0)
			.filter(payment -> Objects.equals(payment.concernedMonth(), body.concernedMonth()))
			.filter(payment -> Objects.equals(payment.payDate(), body.payDate()))
			.filter(payment -> toDigits(payment.accountNumber()).equals(account))
			.findFirst();
	}

	/** Lifecare leaves cancellationDate empty until a payment is cancelled. */
	static boolean isCancelled(final LifecareLatestPayment payment) {
		return StringUtils.hasLength(payment.cancellationDate());
	}

	/** An account number's digits: Lifecare writes the same account with and without dashes. */
	static String toDigits(final String value) {
		return NON_DIGITS.matcher(Objects.toString(value, "")).replaceAll("");
	}

	static <T> List<T> listOf(final List<T> list) {
		return Optional.ofNullable(list).orElse(List.of());
	}

	static boolean isTrue(final Boolean value) {
		return Boolean.TRUE.equals(value);
	}

	private static LifecarePayment toBody(final LifecarePayment payment, final RegisterPaymentRequest request, final BigDecimal amount, final String concernedMonth,
		final LifecarePayee payee, final LifecareBalance balance, final List<LifecarePosting> postings) {
		final var recipient = request.getRecipient();
		final var lines = listOf(request.getMessageLines());
		final var payDate = Optional.ofNullable(request.getPaymentDate()).map(LocalDate::toString).orElse(payment.payDate());
		final var paymentPersons = Optional.ofNullable(payment.paymentPersons())
			.map(persons -> persons.stream().map(PaymentBodyBuilder::toNamedPerson).toList())
			.orElse(null);
		return new LifecarePayment(amount, request.getPaymentMethodCode(), payDate, concernedMonth,
			toEmptyWhenNull(payee.clearing()),
			toEmptyWhenNull(payee.accountNumber()),
			toRecipientField(recipient, PaymentRecipient::getName, payee.name()),
			toRecipientField(recipient, PaymentRecipient::getAddress, payee.streetAddress()),
			toRecipientField(recipient, PaymentRecipient::getCareOf, payee.careOfAddress()),
			toRecipientField(recipient, PaymentRecipient::getZipCode, payee.postalCode()),
			toRecipientField(recipient, PaymentRecipient::getCity, payee.postalAddress()),
			request.getInvoiceNumber(),
			toEmptyWhenNull(request.getLocalPaymentNumber()),
			false,
			payment.susPersonId(),
			payment.maxAmountForPayment(),
			payment.notificationOnlyOfMaxAmountForPaymentActivated(),
			toMessageRow(lines, 0), toMessageRow(lines, 1), toMessageRow(lines, 2), toMessageRow(lines, 3), toMessageRow(lines, 4), toMessageRow(lines, 5), toMessageRow(lines, 6),
			balance, paymentPersons, postings, balance.id(), "", "",
			toOtherWithout(payment.other(), "aktualiseringId"));
	}

	/** The balance goes back with its ownerId as its id, which is also the payment's balanceId. */
	private static LifecareBalance toBookedBalance(final LifecareBalance balance) {
		return new LifecareBalance(balance.ownerId(), balance.ownerId(), balance.name(), balance.approvedAmount(), balance.bookedAmount(), balance.balanceAmount(), balance.other());
	}

	/** Every posting row goes back, with the amount on the chosen purpose only. */
	private static List<LifecarePosting> toBookedPostings(final List<LifecarePosting> postings, final Integer purpose, final BigDecimal amount) {
		return postings.stream()
			.map(posting -> new LifecarePosting(posting.purpose(), posting.purposeText(), toPostingAmount(posting, purpose, amount), posting.other()))
			.toList();
	}

	private static BigDecimal toPostingAmount(final LifecarePosting posting, final Integer purpose, final BigDecimal amount) {
		if (Objects.equals(purpose, posting.purpose())) {
			return amount;
		}
		return ZERO;
	}

	private static LifecarePaymentPerson toNamedPerson(final LifecarePaymentPerson person) {
		final var personIdAndName = toEmptyWhenNull(person.personIdFormatted()) + " " + toEmptyWhenNull(person.name());
		return new LifecarePaymentPerson(person.name(), person.personIdFormatted(), personIdAndName, person.other());
	}

	private static Map<String, Object> toOtherWithout(final Map<String, Object> other, final String name) {
		final var copy = new LinkedHashMap<>(other);
		copy.remove(name);
		return copy;
	}

	private static Integer choosePurpose(final List<LifecarePosting> postings, final Integer purpose) {
		if (postings.isEmpty()) {
			throw refuse(NO_POSTING);
		}
		if (purpose == null) {
			if (postings.size() == 1) {
				return postings.getFirst().purpose();
			}
			throw refuse(PURPOSE_REQUIRED);
		}
		return postings.stream()
			.map(LifecarePosting::purpose)
			.filter(purpose::equals)
			.findFirst()
			.orElseThrow(() -> refuse(UNKNOWN_PURPOSE.formatted(purpose)));
	}

	/**
	 * Lifecare's capture had one balance, whose row and ownerId were both 1, so more than one is refused until verified.
	 */
	private static LifecareBalance pickBalance(final List<LifecareBalance> balances) {
		if (balances.isEmpty()) {
			throw refuse(NO_BALANCE);
		}
		if (balances.size() > 1) {
			throw refuse(SEVERAL_BALANCES);
		}
		return balances.getFirst();
	}

	/** The address payee is offered whether active or not, and takes the recipient's name and address. */
	private static LifecarePayee findPayee(final List<LifecarePayee> payees, final RegisterPaymentRequest request) {
		final var payeeId = request.getPayeeId();
		if (payeeId == ADDRESS_PAYEE_ID) {
			final var addressPayee = payees.stream()
				.filter(payee -> payeeId.equals(payee.payeeId()))
				.findFirst()
				.orElseThrow(() -> refuse(UNKNOWN_PAYEE.formatted(payeeId)));
			if (lacksRecipientName(request.getRecipient())) {
				throw refuse(RECIPIENT_REQUIRED);
			}
			return addressPayee;
		}
		final var payee = payees.stream()
			.filter(candidate -> payeeId.equals(candidate.payeeId()) && isTrue(candidate.isActive()))
			.findFirst()
			.orElseThrow(() -> refuse(UNKNOWN_PAYEE.formatted(payeeId)));
		if (!request.getPaymentMethodCode().equals(payee.paymentMethod())) {
			throw refuse(PAYEE_WITH_OTHER_METHOD.formatted(payeeId, request.getPaymentMethodCode()));
		}
		return payee;
	}

	private static boolean lacksRecipientName(final PaymentRecipient recipient) {
		return Optional.ofNullable(recipient).map(PaymentRecipient::getName).filter(StringUtils::hasText).isEmpty();
	}

	private static String toRecipientField(final PaymentRecipient recipient, final Function<PaymentRecipient, String> field, final String payeeValue) {
		return Optional.ofNullable(recipient).map(field).orElseGet(() -> toEmptyWhenNull(payeeValue));
	}

	private static String toMessageRow(final List<String> lines, final int index) {
		if (index < lines.size()) {
			return toEmptyWhenNull(lines.get(index));
		}
		return "";
	}

	private static String toEmptyWhenNull(final String value) {
		return Objects.toString(value, "");
	}

	private static String toPlain(final BigDecimal amount) {
		return amount.stripTrailingZeros().toPlainString();
	}

	private static ThrowableProblem refuse(final String detail) {
		return Problem.valueOf(UNPROCESSABLE_CONTENT, detail);
	}
}
