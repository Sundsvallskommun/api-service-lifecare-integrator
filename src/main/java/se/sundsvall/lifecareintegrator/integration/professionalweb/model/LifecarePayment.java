package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * A payment as Lifecare proposes it and as Payment/Create takes it.
 *
 * @param other Lifecare's fields this model does not type, sent back unchanged because Lifecare's Create and Update
 *              overwrite the whole object
 */
public record LifecarePayment(
	BigDecimal amount,
	Integer paymentMethod,
	String payDate,
	String concernedMonth,
	String clearing,
	String accountNumber,
	String name,
	String streetAddress,
	String careOfAddress,
	String postalCode,
	String postalAddress,
	String billingNumber,
	String localNumber,
	Boolean ocrCheck,
	String susPersonId,
	BigDecimal maxAmountForPayment,
	Boolean notificationOnlyOfMaxAmountForPaymentActivated,
	String messageRow1,
	String messageRow2,
	String messageRow3,
	String messageRow4,
	String messageRow5,
	String messageRow6,
	String messageRow7,
	LifecareBalance balance,
	List<LifecarePaymentPerson> paymentPersons,
	List<LifecarePosting> postings,
	Integer balanceId,
	String creditAccount,
	String simpleAccount,
	@JsonAnySetter @JsonAnyGetter Map<String, Object> other) {
}
