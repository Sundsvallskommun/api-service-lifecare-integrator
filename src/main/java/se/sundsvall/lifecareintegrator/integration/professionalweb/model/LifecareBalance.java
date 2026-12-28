package se.sundsvall.lifecareintegrator.integration.professionalweb.model;

import java.math.BigDecimal;

/** A balance on a service, also sent as the payment's balance. */
public class LifecareBalance extends LifecareObject {

	private Integer id;

	private Integer ownerId;

	private String name;

	private BigDecimal approvedAmount;

	private BigDecimal bookedAmount;

	private BigDecimal balanceAmount;

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public Integer getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(final Integer ownerId) {
		this.ownerId = ownerId;
	}

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public BigDecimal getApprovedAmount() {
		return approvedAmount;
	}

	public void setApprovedAmount(final BigDecimal approvedAmount) {
		this.approvedAmount = approvedAmount;
	}

	public BigDecimal getBookedAmount() {
		return bookedAmount;
	}

	public void setBookedAmount(final BigDecimal bookedAmount) {
		this.bookedAmount = bookedAmount;
	}

	public BigDecimal getBalanceAmount() {
		return balanceAmount;
	}

	public void setBalanceAmount(final BigDecimal balanceAmount) {
		this.balanceAmount = balanceAmount;
	}
}
