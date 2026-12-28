package se.sundsvall.lifecareintegrator.service.payment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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
		if (listOf(proposal.getPaymentMethods()).stream().noneMatch(method -> isTrue(method.getInUse()) && paymentMethodCode.equals(method.getPaymentCode()))) {
			throw refuse(METHOD_NOT_IN_USE.formatted(paymentMethodCode));
		}
		final var concernedMonth = request.getApplicationMonth().replace("-", "");
		if (listOf(proposal.getPaymentConcernMonths()).stream().noneMatch(month -> concernedMonth.equals(month.getConcernMonth()))) {
			throw refuse(MONTH_NOT_OPEN.formatted(request.getApplicationMonth()));
		}

		final var postings = Optional.ofNullable(proposal.getPayment()).map(LifecarePayment::getPostings).map(PaymentBodyBuilder::listOf).orElse(List.of());
		final var purpose = choosePurpose(postings, request.getPurpose());
		final var balance = pickBalance(listOf(proposal.getBalances()));
		final var balanceAmount = Optional.ofNullable(balance.getBalanceAmount()).orElse(ZERO);
		if (balanceAmount.compareTo(amount) < 0) {
			throw refuse(BALANCE_TOO_LOW.formatted(toPlain(balanceAmount), toPlain(amount)));
		}
		final var payment = proposal.getPayment();
		final var maxAmount = payment.getMaxAmountForPayment();
		if (maxAmount != null && amount.compareTo(maxAmount) > 0 && !isTrue(payment.getNotificationOnlyOfMaxAmountForPaymentActivated())) {
			throw refuse(OVER_MAX_AMOUNT.formatted(toPlain(maxAmount)));
		}
		final var payee = findPayee(listOf(proposal.getPayees()), request);

		fillChoices(payment, request, amount, concernedMonth);
		fillPayee(payment, payee, request.getRecipient());
		fillBooking(payment, balance, postings, purpose, amount);
		return payment;
	}

	/** The standing payment Lifecare already has that the body would register again. */
	static Optional<LifecareLatestPayment> findSamePayment(final List<LifecareLatestPayment> registered, final LifecarePayment body) {
		final var account = toDigits(body.getAccountNumber());
		return registered.stream()
			.filter(payment -> !isCancelled(payment))
			.filter(payment -> payment.getAmount() != null && payment.getAmount().compareTo(body.getAmount()) == 0)
			.filter(payment -> Objects.equals(payment.getConcernedMonth(), body.getConcernedMonth()))
			.filter(payment -> Objects.equals(payment.getPayDate(), body.getPayDate()))
			.filter(payment -> toDigits(payment.getAccountNumber()).equals(account))
			.findFirst();
	}

	/** Lifecare leaves cancellationDate empty until a payment is cancelled. */
	static boolean isCancelled(final LifecareLatestPayment payment) {
		return StringUtils.hasLength(payment.getCancellationDate());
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

	private static void fillChoices(final LifecarePayment payment, final RegisterPaymentRequest request, final BigDecimal amount, final String concernedMonth) {
		payment.setAmount(amount);
		payment.setPaymentMethod(request.getPaymentMethodCode());
		Optional.ofNullable(request.getPaymentDate()).map(LocalDate::toString).ifPresent(payment::setPayDate);
		payment.setConcernedMonth(concernedMonth);
		payment.setBillingNumber(request.getInvoiceNumber());
		payment.setLocalNumber(toEmptyWhenNull(request.getLocalPaymentNumber()));
		payment.setOcrCheck(false);
		final var lines = listOf(request.getMessageLines());
		payment.setMessageRow1(toMessageRow(lines, 0));
		payment.setMessageRow2(toMessageRow(lines, 1));
		payment.setMessageRow3(toMessageRow(lines, 2));
		payment.setMessageRow4(toMessageRow(lines, 3));
		payment.setMessageRow5(toMessageRow(lines, 4));
		payment.setMessageRow6(toMessageRow(lines, 5));
		payment.setMessageRow7(toMessageRow(lines, 6));
		payment.removeOtherField("aktualiseringId");
		payment.setCreditAccount("");
		payment.setSimpleAccount("");
	}

	private static void fillPayee(final LifecarePayment payment, final LifecarePayee payee, final PaymentRecipient recipient) {
		payment.setClearing(toEmptyWhenNull(payee.getClearing()));
		payment.setAccountNumber(toEmptyWhenNull(payee.getAccountNumber()));
		payment.setName(toRecipientField(recipient, PaymentRecipient::getName, payee.getName()));
		payment.setStreetAddress(toRecipientField(recipient, PaymentRecipient::getAddress, payee.getStreetAddress()));
		payment.setCareOfAddress(toRecipientField(recipient, PaymentRecipient::getCareOf, payee.getCareOfAddress()));
		payment.setPostalCode(toRecipientField(recipient, PaymentRecipient::getZipCode, payee.getPostalCode()));
		payment.setPostalAddress(toRecipientField(recipient, PaymentRecipient::getCity, payee.getPostalAddress()));
	}

	/**
	 * The balance goes back with its ownerId as its id, and every posting row with the amount on the chosen purpose only.
	 */
	private static void fillBooking(final LifecarePayment payment, final LifecareBalance balance, final List<LifecarePosting> postings, final Integer purpose,
		final BigDecimal amount) {
		balance.setId(balance.getOwnerId());
		payment.setBalance(balance);
		payment.setBalanceId(balance.getOwnerId());
		listOf(payment.getPaymentPersons())
			.forEach(person -> person.setPersonIdAndName(toEmptyWhenNull(person.getPersonIdFormatted()) + " " + toEmptyWhenNull(person.getName())));
		postings.forEach(posting -> {
			if (Objects.equals(purpose, posting.getPurpose())) {
				posting.setAmount(amount);
			} else {
				posting.setAmount(ZERO);
			}
		});
	}

	private static Integer choosePurpose(final List<LifecarePosting> postings, final Integer purpose) {
		if (postings.isEmpty()) {
			throw refuse(NO_POSTING);
		}
		if (purpose == null) {
			if (postings.size() == 1) {
				return postings.getFirst().getPurpose();
			}
			throw refuse(PURPOSE_REQUIRED);
		}
		return postings.stream()
			.map(LifecarePosting::getPurpose)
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
				.filter(payee -> payeeId.equals(payee.getPayeeId()))
				.findFirst()
				.orElseThrow(() -> refuse(UNKNOWN_PAYEE.formatted(payeeId)));
			if (lacksRecipientName(request.getRecipient())) {
				throw refuse(RECIPIENT_REQUIRED);
			}
			return addressPayee;
		}
		final var payee = payees.stream()
			.filter(candidate -> payeeId.equals(candidate.getPayeeId()) && isTrue(candidate.getIsActive()))
			.findFirst()
			.orElseThrow(() -> refuse(UNKNOWN_PAYEE.formatted(payeeId)));
		if (!request.getPaymentMethodCode().equals(payee.getPaymentMethod())) {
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
