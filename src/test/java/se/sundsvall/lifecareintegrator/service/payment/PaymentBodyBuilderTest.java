package se.sundsvall.lifecareintegrator.service.payment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.dept44.problem.ThrowableProblem;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentRecipient;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareBalance;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentMethod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePosting;
import tools.jackson.core.type.TypeReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.BALANCE_TOO_LOW;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.METHOD_NOT_IN_USE;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.MONTH_NOT_OPEN;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.NO_BALANCE;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.NO_POSTING;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.OVER_MAX_AMOUNT;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.PAYEE_WITH_OTHER_METHOD;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.PURPOSE_REQUIRED;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.RECIPIENT_REQUIRED;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.SEVERAL_BALANCES;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.UNKNOWN_PAYEE;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.UNKNOWN_PURPOSE;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.build;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentBodyBuilder.findSamePayment;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.capturedCreateBody;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.proposal;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.read;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.request;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.toJson;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.toTree;

class PaymentBodyBuilderTest {

	private static final int ADDRESS_PAYEE_ID = 2147483646;

	private static LifecarePaymentForCreate withTwoPostings() {
		final var proposal = proposal();
		proposal.getPayment().setPostings(read("""
			[
			  { "paymentId": 0, "account": "TEST UTB", "amount": 0, "purpose": 1, "purposeText": "Försörjningsstöd exklusive tillfälligt boende" },
			  { "paymentId": 0, "account": "TEST UTB  TVÅ", "amount": 0, "purpose": 3, "purposeText": "Hälso och sjukvård" }
			]
			""", new TypeReference<List<LifecarePosting>>() {}));
		return proposal;
	}

	private static void assertRefused(final LifecarePaymentForCreate proposal, final RegisterPaymentRequest request, final String detail) {
		assertThatThrownBy(() -> build(proposal, request))
			.isInstanceOfSatisfying(ThrowableProblem.class, problem -> {
				assertThat(problem.getStatus()).isEqualTo(UNPROCESSABLE_CONTENT);
				assertThat(problem.getDetail()).isEqualTo(detail);
			});
	}

	@Test
	void turnsTheProposalIntoExactlyTheCapturedCreateBody() {
		final var body = build(proposal(), request());

		assertThat(toTree(body)).isEqualTo(capturedCreateBody());
		assertThat(toJson(body)).contains("\"amount\":1,", "\"billingNumber\":\"123\"", "\"personIdAndName\":\"800101-T001 Efternamn, Förnamn\"");
	}

	@Test
	void writesAnAmountWithoutTrailingZeros() {
		final var body = build(proposal(), request().withAmount(new BigDecimal("3.00")));

		assertThat(toJson(body)).contains("\"amount\":3,").doesNotContain("3.00");
	}

	@Test
	void fillsTheOptionalFieldsTheRequestGives() {
		final var request = request()
			.withPaymentDate(null)
			.withInvoiceNumber(null)
			.withLocalPaymentNumber("L1")
			.withRecipient(PaymentRecipient.create().withAddress("Storgatan 1").withCareOf("c/o B").withZipCode("85230"))
			.withMessageLines(List.of("Rad 1", "Rad 2"));

		final var body = build(proposal(), request);

		assertThat(body.getPayDate()).isEqualTo("2026-09-21");
		assertThat(body.getName()).isEqualTo("Kontoinnehavare A");
		assertThat(body.getStreetAddress()).isEqualTo("Storgatan 1");
		assertThat(body.getCareOfAddress()).isEqualTo("c/o B");
		assertThat(body.getPostalCode()).isEqualTo("85230");
		assertThat(body.getPostalAddress()).isEqualTo("Sundsvall");
		assertThat(body.getLocalNumber()).isEqualTo("L1");
		assertThat(body.getBillingNumber()).isNull();
		assertThat(toTree(body).get("billingNumber").isNull()).isTrue();
		assertThat(body.getOcrCheck()).isFalse();
		assertThat(body.getMessageRow1()).isEqualTo("Rad 1");
		assertThat(body.getMessageRow2()).isEqualTo("Rad 2");
		assertThat(List.of(body.getMessageRow3(), body.getMessageRow4(), body.getMessageRow5(), body.getMessageRow6(), body.getMessageRow7())).containsOnly("");
	}

	@Test
	void paysTheAddressPayeeToTheRecipientWhetherActiveOrNot() {
		final var proposal = proposal();
		proposal.getPayees().getFirst().setIsActive(false);
		final var request = request().withPayeeId(ADDRESS_PAYEE_ID).withRecipient(PaymentRecipient.create().withName("Mottagare B").withCity("Härnösand"));

		final var body = build(proposal, request);

		assertThat(body.getAccountNumber()).isEmpty();
		assertThat(body.getClearing()).isEmpty();
		assertThat(body.getName()).isEqualTo("Mottagare B");
		assertThat(body.getPostalAddress()).isEqualTo("Härnösand");
		assertThat(body.getStreetAddress()).isEmpty();
	}

	@Test
	void refusesTheAddressPayeeWithoutARecipientName() {
		assertRefused(proposal(), request().withPayeeId(ADDRESS_PAYEE_ID), RECIPIENT_REQUIRED);
		assertRefused(proposal(), request().withPayeeId(ADDRESS_PAYEE_ID).withRecipient(PaymentRecipient.create().withName(" ")), RECIPIENT_REQUIRED);
	}

	@Test
	void refusesTheAddressPayeeLifecareDoesNotOffer() {
		final var proposal = proposal();
		proposal.getPayees().removeFirst();

		assertRefused(proposal, request().withPayeeId(ADDRESS_PAYEE_ID).withRecipient(PaymentRecipient.create().withName("Mottagare B")), UNKNOWN_PAYEE.formatted(ADDRESS_PAYEE_ID));
	}

	@Test
	void refusesAPayeeLifecareDoesNotHaveOrThatIsNotActive() {
		assertRefused(proposal(), request().withPayeeId(99), UNKNOWN_PAYEE.formatted(99));
		assertRefused(proposal(), request().withPayeeId(9), UNKNOWN_PAYEE.formatted(9));
	}

	@Test
	void refusesAPayeeWithAnotherPaymentMethod() {
		final var proposal = proposal();
		proposal.getPaymentMethods().getLast().setInUse(true);

		assertRefused(proposal, request().withPaymentMethodCode(21), PAYEE_WITH_OTHER_METHOD.formatted(2, 21));
	}

	@Test
	void refusesAPaymentMethodOrAMonthLifecareDoesNotOffer() {
		assertRefused(proposal(), request().withPaymentMethodCode(99), METHOD_NOT_IN_USE.formatted(99));
		assertRefused(proposal(), request().withPaymentMethodCode(21), METHOD_NOT_IN_USE.formatted(21));
		assertRefused(proposal(), request().withApplicationMonth("2026-10"), MONTH_NOT_OPEN.formatted("2026-10"));
	}

	@Test
	void refusesAnAmountTheBalanceDoesNotCover() {
		assertRefused(proposal(), request().withAmount(BigDecimal.valueOf(5)), BALANCE_TOO_LOW.formatted("3", "5"));
	}

	@Test
	void refusesAnAmountOverABlockingMaximumButLetsANotifyingOneThrough() {
		final var blocking = proposal();
		blocking.getPayment().setMaxAmountForPayment(new BigDecimal("0.5"));
		blocking.getPayment().setNotificationOnlyOfMaxAmountForPaymentActivated(false);
		final var notifying = proposal();
		notifying.getPayment().setMaxAmountForPayment(new BigDecimal("0.5"));

		assertRefused(blocking, request(), OVER_MAX_AMOUNT.formatted("0.5"));
		assertThat(build(notifying, request()).getAmount()).isEqualTo(BigDecimal.ONE);
	}

	@Test
	void booksTheAmountOnTheChosenPurposeAndSendsEveryPostingTheOthersAtZero() {
		final var body = build(withTwoPostings(), request().withPurpose(1));

		assertThat(toTree(body.getPostings())).isEqualTo(PaymentFixtures.JSON.readTree("""
			[
			  { "paymentId": 0, "account": "TEST UTB", "amount": 1, "purpose": 1, "purposeText": "Försörjningsstöd exklusive tillfälligt boende" },
			  { "paymentId": 0, "account": "TEST UTB  TVÅ", "amount": 0, "purpose": 3, "purposeText": "Hälso och sjukvård" }
			]
			"""));
	}

	@Test
	void refusesSeveralPostingsWithoutAPurposeOrWithOneTheServiceLacks() {
		assertRefused(withTwoPostings(), request(), PURPOSE_REQUIRED);
		assertRefused(withTwoPostings(), request().withPurpose(9), UNKNOWN_PURPOSE.formatted(9));
		assertRefused(proposal(), request().withPurpose(9), UNKNOWN_PURPOSE.formatted(9));
	}

	@Test
	void refusesAServiceWithoutPostingsOrWithOtherThanOneBalance() {
		final var noPostings = proposal();
		noPostings.getPayment().setPostings(List.of());
		final var noPayment = proposal();
		noPayment.setPayment(null);
		final var noBalance = proposal();
		noBalance.setBalances(null);
		final var twoBalances = proposal();
		twoBalances.setBalances(new ArrayList<>(List.of(new LifecareBalance(), new LifecareBalance())));

		assertRefused(noPostings, request(), NO_POSTING);
		assertRefused(noPayment, request(), NO_POSTING);
		assertRefused(noBalance, request(), NO_BALANCE);
		assertRefused(twoBalances, request(), SEVERAL_BALANCES);
	}

	@Test
	void refusesWhenLifecareOffersNothing() {
		final var empty = new LifecarePaymentForCreate();
		final var noMonths = proposal();
		noMonths.setPaymentConcernMonths(null);
		final var noPayees = proposal();
		noPayees.setPayees(null);

		assertRefused(empty, request(), METHOD_NOT_IN_USE.formatted(14));
		assertRefused(noMonths, request(), MONTH_NOT_OPEN.formatted("2026-09"));
		assertRefused(noPayees, request(), UNKNOWN_PAYEE.formatted(2));
	}

	@Test
	void refusesAMethodThatIsNotInUse() {
		final var proposal = proposal();
		final var method = new LifecarePaymentMethod();
		method.setPaymentCode(14);
		proposal.setPaymentMethods(List.of(method));

		assertRefused(proposal, request(), METHOD_NOT_IN_USE.formatted(14));
	}

	@Test
	void findsTheStandingPaymentTheBodyWouldRegisterAgain() {
		final var body = build(proposal(), request());
		final var registered = read("""
			[
			  { "paymentId": 3, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "1111-1111", "cancellationDate": "2026-09-22" },
			  { "paymentId": 5, "amount": 2.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "11111111", "cancellationDate": "" },
			  { "paymentId": 6, "amount": 1.0, "payDate": "2026-09-08", "concernedMonth": "202609", "accountNumber": "11111111", "cancellationDate": "" },
			  { "paymentId": 7, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202608", "accountNumber": "11111111", "cancellationDate": "" },
			  { "paymentId": 8, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "22222222", "cancellationDate": "" },
			  { "paymentId": 9, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "11111111", "cancellationDate": "" },
			  { "paymentId": 4, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "1111-1111", "cancellationDate": "" }
			]
			""", new TypeReference<List<LifecareLatestPayment>>() {});

		assertThat(findSamePayment(registered, body)).map(LifecareLatestPayment::getPaymentId).hasValue(4);
		assertThat(findSamePayment(List.of(), body)).isEmpty();
	}
}
