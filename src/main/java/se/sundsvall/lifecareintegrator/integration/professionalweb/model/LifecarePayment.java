package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;
import java.util.List;

/** A payment as Lifecare proposes it and as Payment/Create takes it. */
public class LifecarePayment extends LifecareObject {

	private BigDecimal amount;

	private Integer paymentMethod;

	private String payDate;

	private String concernedMonth;

	private String clearing;

	private String accountNumber;

	private String name;

	private String streetAddress;

	private String careOfAddress;

	private String postalCode;

	private String postalAddress;

	private String billingNumber;

	private String localNumber;

	private Boolean ocrCheck;

	private String susPersonId;

	private BigDecimal maxAmountForPayment;

	private Boolean notificationOnlyOfMaxAmountForPaymentActivated;

	private String messageRow1;

	private String messageRow2;

	private String messageRow3;

	private String messageRow4;

	private String messageRow5;

	private String messageRow6;

	private String messageRow7;

	private LifecareBalance balance;

	private List<LifecarePaymentPerson> paymentPersons;

	private List<LifecarePosting> postings;

	private Integer balanceId;

	private String creditAccount;

	private String simpleAccount;

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public Integer getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(final Integer paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	public String getPayDate() {
		return payDate;
	}

	public void setPayDate(final String payDate) {
		this.payDate = payDate;
	}

	public String getConcernedMonth() {
		return concernedMonth;
	}

	public void setConcernedMonth(final String concernedMonth) {
		this.concernedMonth = concernedMonth;
	}

	public String getClearing() {
		return clearing;
	}

	public void setClearing(final String clearing) {
		this.clearing = clearing;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public void setAccountNumber(final String accountNumber) {
		this.accountNumber = accountNumber;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public String getStreetAddress() {
		return streetAddress;
	}

	public void setStreetAddress(final String streetAddress) {
		this.streetAddress = streetAddress;
	}

	public String getCareOfAddress() {
		return careOfAddress;
	}

	public void setCareOfAddress(final String careOfAddress) {
		this.careOfAddress = careOfAddress;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(final String postalCode) {
		this.postalCode = postalCode;
	}

	public String getPostalAddress() {
		return postalAddress;
	}

	public void setPostalAddress(final String postalAddress) {
		this.postalAddress = postalAddress;
	}

	public String getBillingNumber() {
		return billingNumber;
	}

	public void setBillingNumber(final String billingNumber) {
		this.billingNumber = billingNumber;
	}

	public String getLocalNumber() {
		return localNumber;
	}

	public void setLocalNumber(final String localNumber) {
		this.localNumber = localNumber;
	}

	public Boolean getOcrCheck() {
		return ocrCheck;
	}

	public void setOcrCheck(final Boolean ocrCheck) {
		this.ocrCheck = ocrCheck;
	}

	public String getSusPersonId() {
		return susPersonId;
	}

	public void setSusPersonId(final String susPersonId) {
		this.susPersonId = susPersonId;
	}

	public BigDecimal getMaxAmountForPayment() {
		return maxAmountForPayment;
	}

	public void setMaxAmountForPayment(final BigDecimal maxAmountForPayment) {
		this.maxAmountForPayment = maxAmountForPayment;
	}

	public Boolean getNotificationOnlyOfMaxAmountForPaymentActivated() {
		return notificationOnlyOfMaxAmountForPaymentActivated;
	}

	public void setNotificationOnlyOfMaxAmountForPaymentActivated(final Boolean notificationOnlyOfMaxAmountForPaymentActivated) {
		this.notificationOnlyOfMaxAmountForPaymentActivated = notificationOnlyOfMaxAmountForPaymentActivated;
	}

	public String getMessageRow1() {
		return messageRow1;
	}

	public void setMessageRow1(final String messageRow1) {
		this.messageRow1 = messageRow1;
	}

	public String getMessageRow2() {
		return messageRow2;
	}

	public void setMessageRow2(final String messageRow2) {
		this.messageRow2 = messageRow2;
	}

	public String getMessageRow3() {
		return messageRow3;
	}

	public void setMessageRow3(final String messageRow3) {
		this.messageRow3 = messageRow3;
	}

	public String getMessageRow4() {
		return messageRow4;
	}

	public void setMessageRow4(final String messageRow4) {
		this.messageRow4 = messageRow4;
	}

	public String getMessageRow5() {
		return messageRow5;
	}

	public void setMessageRow5(final String messageRow5) {
		this.messageRow5 = messageRow5;
	}

	public String getMessageRow6() {
		return messageRow6;
	}

	public void setMessageRow6(final String messageRow6) {
		this.messageRow6 = messageRow6;
	}

	public String getMessageRow7() {
		return messageRow7;
	}

	public void setMessageRow7(final String messageRow7) {
		this.messageRow7 = messageRow7;
	}

	public LifecareBalance getBalance() {
		return balance;
	}

	public void setBalance(final LifecareBalance balance) {
		this.balance = balance;
	}

	public List<LifecarePaymentPerson> getPaymentPersons() {
		return paymentPersons;
	}

	public void setPaymentPersons(final List<LifecarePaymentPerson> paymentPersons) {
		this.paymentPersons = paymentPersons;
	}

	public List<LifecarePosting> getPostings() {
		return postings;
	}

	public void setPostings(final List<LifecarePosting> postings) {
		this.postings = postings;
	}

	public Integer getBalanceId() {
		return balanceId;
	}

	public void setBalanceId(final Integer balanceId) {
		this.balanceId = balanceId;
	}

	public String getCreditAccount() {
		return creditAccount;
	}

	public void setCreditAccount(final String creditAccount) {
		this.creditAccount = creditAccount;
	}

	public String getSimpleAccount() {
		return simpleAccount;
	}

	public void setSimpleAccount(final String simpleAccount) {
		this.simpleAccount = simpleAccount;
	}
}
