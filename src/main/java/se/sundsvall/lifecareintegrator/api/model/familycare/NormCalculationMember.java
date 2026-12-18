package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Objects;

@Schema(description = "A member of a normberäkning")
public class NormCalculationMember {

	@Schema(description = "The member's party id, absent when the person has none", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	private String partyId;

	@Schema(description = "Whether the member is included", examples = "true")
	private Boolean included;

	@Schema(description = "The member's days in the household, absent for the whole period", examples = "15")
	private Integer days;

	@Schema(description = "The norm row the member is on", examples = "Ensamstående")
	private String normRowName;

	@Schema(description = "The member's amount on the norm", examples = "3940")
	private BigDecimal amount;

	public static NormCalculationMember create() {
		return new NormCalculationMember();
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public NormCalculationMember withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public Boolean getIncluded() {
		return included;
	}

	public void setIncluded(final Boolean included) {
		this.included = included;
	}

	public NormCalculationMember withIncluded(final Boolean included) {
		this.included = included;
		return this;
	}

	public Integer getDays() {
		return days;
	}

	public void setDays(final Integer days) {
		this.days = days;
	}

	public NormCalculationMember withDays(final Integer days) {
		this.days = days;
		return this;
	}

	public String getNormRowName() {
		return normRowName;
	}

	public void setNormRowName(final String normRowName) {
		this.normRowName = normRowName;
	}

	public NormCalculationMember withNormRowName(final String normRowName) {
		this.normRowName = normRowName;
		return this;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(final BigDecimal amount) {
		this.amount = amount;
	}

	public NormCalculationMember withAmount(final BigDecimal amount) {
		this.amount = amount;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationMember that = (NormCalculationMember) o;
		return Objects.equals(partyId, that.partyId)
			&& Objects.equals(included, that.included)
			&& Objects.equals(days, that.days)
			&& Objects.equals(normRowName, that.normRowName)
			&& Objects.equals(amount, that.amount);
	}

	@Override
	public int hashCode() {
		return Objects.hash(partyId, included, days, normRowName, amount);
	}

	@Override
	public String toString() {
		return "NormCalculationMember{" +
			"partyId='" + partyId + '\'' +
			", included=" + included +
			", days=" + days +
			", normRowName='" + normRowName + '\'' +
			", amount=" + amount +
			'}';
	}
}
