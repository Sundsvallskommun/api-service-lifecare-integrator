package se.sundsvall.lifecareintegrator.service.payment;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.Payee;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentBalance;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentConcernMonth;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentMethod;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentPosting;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentProposal;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareLatestPayment;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecarePaymentForCreate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.proposal;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.read;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentFixtures.toJson;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentViewMapper.toMonth;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentViewMapper.toPaymentOptions;
import static se.sundsvall.lifecareintegrator.service.payment.PaymentViewMapper.toRegisteredPayments;

class PaymentViewMapperTest {

	/** The service's payments: the latest standing one went to Konto A, a newer one to Konto B is cancelled. */
	private static final String REGISTERED = """
		[
		  { "paymentId": 4, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "paymentMethodText": "Bankgiro via Plusgiro",
		    "name": "Kontoinnehavare A", "accountNumber": "11111111", "statusText": "Utbetald", "cancellationDate": "" },
		  { "paymentId": 5, "amount": 2.0, "payDate": "2026-09-22", "concernedMonth": "202609", "accountNumber": "22222222", "cancellationDate": "2026-09-22" },
		  { "paymentId": 3, "amount": 3.0, "payDate": "2026-08-21", "concernedMonth": "202608", "accountNumber": "11111111", "cancellationDate": "" }
		]
		""";

	private static List<LifecareLatestPayment> registered(final String json) {
		return read(json, new TypeReference<List<LifecareLatestPayment>>() {});
	}

	@Test
	void listsThePaymentMethodsInUseAndTheActivePayeesWithoutThePersonnummer() {
		final var options = toPaymentOptions(proposal(), registered(REGISTERED));

		assertThat(options.getPaymentMethods()).containsExactly(PaymentMethod.create().withCode(14).withName("Bankgiro via Plusgiro").withLocalNumberEnabled(false).withLocalNumberMandatory(false));
		assertThat(options.getPayees()).extracting(Payee::getId).containsExactly(2147483646, 2);
		assertThat(options.getPayees().getFirst().getPaymentMethod()).isEmpty();
		assertThat(options.getPayees().get(1)).isEqualTo(Payee.create().withId(2).withLabel("Konto A").withName("Kontoinnehavare A").withPaymentMethodCode(14)
			.withPaymentMethod("Bankgiro via Plusgiro").withClearing("").withAccountNumber("11111111").withStreetAddress("").withCareOfAddress("").withPostalCode("")
			.withPostalAddress("Sundsvall"));
		assertThat(options.getPostings()).containsExactly(PaymentPosting.create().withPurpose(1).withText("Försörjningsstöd exklusive tillfälligt boende"));
		assertThat(options.getBalances()).containsExactly(PaymentBalance.create().withName("Ek. Bistånd 3,00").withApprovedAmount(new BigDecimal("4.0"))
			.withBookedAmount(new BigDecimal("1.0")).withBalanceAmount(new BigDecimal("3.0")));
		assertThat(options.getConcernMonths()).containsExactly(PaymentConcernMonth.create().withMonth("2026-09").withLabel("September 2026"));
		assertThat(toJson(options)).doesNotContain("19800101T001").doesNotContain("800101-T001");
	}

	@Test
	void proposesTheNextPaymentFromLifecareAlone() {
		final var options = toPaymentOptions(proposal(), registered(REGISTERED));

		// The cancelled payment to Konto B is newer but no longer stands, so Konto A is proposed
		assertThat(options.getProposal()).isEqualTo(PaymentProposal.create().withPaymentDate("2026-09-21").withAmount(new BigDecimal("3.0")).withPayeeId(2));
	}

	@Test
	void proposesNothingLifecareDoesNotHave() {
		final var bare = read("""
			{ "payment": { "payDate": null }, "payees": [], "paymentMethods": [], "balances": [ { "balanceAmount": 0 } ] }
			""", LifecarePaymentForCreate.class);

		final var options = toPaymentOptions(bare, List.of());

		assertThat(options.getProposal()).isEqualTo(PaymentProposal.create());
		assertThat(options.getPostings()).isEmpty();
		assertThat(options.getConcernMonths()).isEmpty();
		assertThat(toPaymentOptions(new LifecarePaymentForCreate(null, null, null, null, null), List.of()).getProposal()).isEqualTo(PaymentProposal.create());
	}

	@Test
	void proposesNoPayeeWhenTheLatestAccountIsNoLongerAnActivePayeeOrIsNone() {
		final var otherAccount = registered("""
			[ { "paymentId": 4, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "99999999", "cancellationDate": "" } ]
			""");
		final var noAccount = registered("""
			[ { "paymentId": 4, "amount": 1.0, "payDate": "2026-09-21", "concernedMonth": "202609", "accountNumber": "", "cancellationDate": "" } ]
			""");

		assertThat(toPaymentOptions(proposal(), otherAccount).getProposal().getPayeeId()).isNull();
		assertThat(toPaymentOptions(proposal(), noAccount).getProposal().getPayeeId()).isNull();
	}

	@Test
	void offersTheAddressPayeeWhetherActiveOrNot() {
		final var proposal = read("""
			{ "payees": [ { "payeeId": 2147483646, "isActive": false }, { "payeeId": 8, "isActive": false } ] }
			""", LifecarePaymentForCreate.class);

		assertThat(toPaymentOptions(proposal, List.of()).getPayees()).extracting(Payee::getId).containsExactly(2147483646);
	}

	@Test
	void namesThePaymentMethodFromTheListWhenThePayeeHasNoText() {
		final var proposal = read("""
			{ "paymentMethods": [ { "paymentCode": 14, "payment": "Bankgiro via Plusgiro", "inUse": false } ],
			  "payees": [
			    { "payeeId": 7, "payeeName": null, "name": "Kontoinnehavare C", "paymentMethod": 14, "paymentMethodText": null, "isActive": true },
			    { "payeeId": 8, "isActive": true } ] }
			""", LifecarePaymentForCreate.class);

		final var payees = toPaymentOptions(proposal, List.of()).getPayees();

		assertThat(payees.getFirst().getPaymentMethod()).isEqualTo("Bankgiro via Plusgiro");
		assertThat(payees.getFirst().getLabel()).isEqualTo("Kontoinnehavare C");
		assertThat(payees.getFirst().getAccountNumber()).isEmpty();
		assertThat(payees.get(1).getLabel()).isEmpty();
		assertThat(payees.get(1).getPaymentMethod()).isEmpty();
	}

	@Test
	void listsTheRegisteredPaymentsNewestFirstWithoutTheAccount() {
		final var payments = toRegisteredPayments(registered(REGISTERED));

		assertThat(payments).containsExactly(
			RegisteredPayment.create().withId(5).withPayDate("2026-09-22").withConcernedMonth("2026-09").withAmount(new BigDecimal("2.0")).withPaymentMethod("")
				.withRecipient("").withStatus("").withCancelled(true),
			RegisteredPayment.create().withId(4).withPayDate("2026-09-21").withConcernedMonth("2026-09").withAmount(new BigDecimal("1.0"))
				.withPaymentMethod("Bankgiro via Plusgiro").withRecipient("Kontoinnehavare A").withStatus("Utbetald").withCancelled(false),
			RegisteredPayment.create().withId(3).withPayDate("2026-08-21").withConcernedMonth("2026-08").withAmount(new BigDecimal("3.0")).withPaymentMethod("")
				.withRecipient("").withStatus("").withCancelled(false));
		assertThat(toJson(payments)).doesNotContain("11111111");
		assertThat(toRegisteredPayments(List.of())).isEmpty();
	}

	@Test
	void labelsAPostingWithoutTextByItsPurpose() {
		final var proposal = proposal(json -> ((ObjectNode) json.get("payment").get("postings").get(0)).putNull("purposeText"));

		assertThat(toPaymentOptions(proposal, List.of()).getPostings()).containsExactly(PaymentPosting.create().withPurpose(1).withText("1"));
	}

	@Test
	void writesLifecaresMonthWithADash() {
		assertThat(toMonth("202609")).isEqualTo("2026-09");
		assertThat(toMonth("2026-09")).isEqualTo("2026-09");
		assertThat(toMonth(null)).isEmpty();
	}
}
