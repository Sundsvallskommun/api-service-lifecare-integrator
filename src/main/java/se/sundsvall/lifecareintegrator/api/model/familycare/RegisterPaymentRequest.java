package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Schema(description = "A payment to register on a service in Lifecare")
public class RegisterPaymentRequest {

	@Schema(description = "The amount, above 0 with at most two decimals", examples = "3000")
	@NotNull
	@Positive
	@Digits(integer = 10, fraction = 2)
	private BigDecimal amount;

	@Schema(description = "The month the payment concerns, yyyy-MM. Lifecare must take payments for it", examples = "2026-09")
	@NotNull
	@Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "must be a month as yyyy-MM")
	private String applicationMonth;

	@Schema(description = "The payment date. Left out, Lifecare's proposed date", examples = "2026-09-21")
	private LocalDate paymentDate;

	@Schema(description = "The code of a payment method in use on the service", examples = "14")
	@NotNull
	private Integer paymentMethodCode;

	@Schema(description = "The id of an active payee of the service's person, with the same payment method, or 2147483646 to pay to the recipient's address", examples = "2")
	@NotNull
	private Integer payeeId;

	@Schema(description = "Who the payment is paid to, each field given in place of the payee's own. Its name is required with payee 2147483646")
	private PaymentRecipient recipient;

	@Schema(description = "The purpose of the posting row the amount is booked on. Required when the service has more than one posting row", examples = "1")
	private Integer purpose;

	@Schema(description = "The local payment number", examples = "4711")
	private String localPaymentNumber;

	@Schema(description = "The invoice number", examples = "123")
	private String invoiceNumber;

	@ArraySchema(schema = @Schema(description = "A message line", examples = "Ekonomiskt bistånd september"))
	@Size(max = 7)
	private List<String> messageLines;

	public static RegisterPaymentRequest create() {
		return new RegisterPaymentRequest();
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public RegisterPaymentRequest withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	public String getApplicationMonth() {
		return applicationMonth;
	}

	public void setApplicationMonth(final String applicationMonth) {
		this.applicationMonth = applicationMonth;
	}

	public RegisterPaymentRequest withApplicationMonth(final String applicationMonth) {
		this.applicationMonth = applicationMonth;
		return this;
	}

	public LocalDate getPaymentDate() {
		return paymentDate;
	}

	public void setPaymentDate(final LocalDate paymentDate) {
		this.paymentDate = paymentDate;
	}

	public RegisterPaymentRequest withPaymentDate(final LocalDate paymentDate) {
		this.paymentDate = paymentDate;
		return this;
	}

	public Integer getPaymentMethodCode() {
		return paymentMethodCode;
	}

	public void setPaymentMethodCode(final Integer paymentMethodCode) {
		this.paymentMethodCode = paymentMethodCode;
	}

	public RegisterPaymentRequest withPaymentMethodCode(final Integer paymentMethodCode) {
		this.paymentMethodCode = paymentMethodCode;
		return this;
	}

	public Integer getPayeeId() {
		return payeeId;
	}

	public void setPayeeId(final Integer payeeId) {
		this.payeeId = payeeId;
	}

	public RegisterPaymentRequest withPayeeId(final Integer payeeId) {
		this.payeeId = payeeId;
		return this;
	}

	public PaymentRecipient getRecipient() {
		return recipient;
	}

	public void setRecipient(final PaymentRecipient recipient) {
		this.recipient = recipient;
	}

	public RegisterPaymentRequest withRecipient(final PaymentRecipient recipient) {
		this.recipient = recipient;
		return this;
	}

	public Integer getPurpose() {
		return purpose;
	}

	public void setPurpose(final Integer purpose) {
		this.purpose = purpose;
	}

	public RegisterPaymentRequest withPurpose(final Integer purpose) {
		this.purpose = purpose;
		return this;
	}

	public String getLocalPaymentNumber() {
		return localPaymentNumber;
	}

	public void setLocalPaymentNumber(final String localPaymentNumber) {
		this.localPaymentNumber = localPaymentNumber;
	}

	public RegisterPaymentRequest withLocalPaymentNumber(final String localPaymentNumber) {
		this.localPaymentNumber = localPaymentNumber;
		return this;
	}

	public String getInvoiceNumber() {
		return invoiceNumber;
	}

	public void setInvoiceNumber(final String invoiceNumber) {
		this.invoiceNumber = invoiceNumber;
	}

	public RegisterPaymentRequest withInvoiceNumber(final String invoiceNumber) {
		this.invoiceNumber = invoiceNumber;
		return this;
	}

	public List<String> getMessageLines() {
		return messageLines;
	}

	public void setMessageLines(final List<String> messageLines) {
		this.messageLines = messageLines;
	}

	public RegisterPaymentRequest withMessageLines(final List<String> messageLines) {
		this.messageLines = messageLines;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final RegisterPaymentRequest that = (RegisterPaymentRequest) o;
		return Objects.equals(amount, that.amount)
			&& Objects.equals(applicationMonth, that.applicationMonth)
			&& Objects.equals(paymentDate, that.paymentDate)
			&& Objects.equals(paymentMethodCode, that.paymentMethodCode)
			&& Objects.equals(payeeId, that.payeeId)
			&& Objects.equals(recipient, that.recipient)
			&& Objects.equals(purpose, that.purpose)
			&& Objects.equals(localPaymentNumber, that.localPaymentNumber)
			&& Objects.equals(invoiceNumber, that.invoiceNumber)
			&& Objects.equals(messageLines, that.messageLines);
	}

	@Override
	public int hashCode() {
		return Objects.hash(amount, applicationMonth, paymentDate, paymentMethodCode, payeeId, recipient, purpose, localPaymentNumber, invoiceNumber, messageLines);
	}

	@Override
	public String toString() {
		return "RegisterPaymentRequest{" +
			"amount=" + amount +
			", applicationMonth='" + applicationMonth + '\'' +
			", paymentDate=" + paymentDate +
			", paymentMethodCode=" + paymentMethodCode +
			", payeeId=" + payeeId +
			", recipient=" + recipient +
			", purpose=" + purpose +
			", localPaymentNumber='" + localPaymentNumber + '\'' +
			", invoiceNumber='" + invoiceNumber + '\'' +
			", messageLines=" + messageLines +
			'}';
	}
}
