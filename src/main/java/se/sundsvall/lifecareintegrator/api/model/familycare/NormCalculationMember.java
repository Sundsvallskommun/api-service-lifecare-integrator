package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "A member of a normberäkning")
public class NormCalculationMember {

	@Schema(description = "The row id a change names: the member's key in Lifecare", examples = "1201")
	private String rowId;

	@Schema(description = "The member's party id, absent when the person has none", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	private String partyId;

	@Schema(description = "The member's name", examples = "Anna Andersson")
	private String name;

	@Schema(description = "The member's role: applicant, coApplicant, visitationChild or child; absent for another adult", examples = "applicant")
	private String role;

	@Schema(description = "Whether the member is included", examples = "true")
	private Boolean included;

	@Schema(description = "The member's days in the household, absent for the whole period", examples = "15")
	private Integer days;

	@Schema(description = "The id of the norm row the member is on", examples = "12")
	private Integer normRowId;

	@Schema(description = "The norm row the member is on", examples = "Ensamstående")
	private String normRowName;

	@Schema(description = "The member's amount on the norm", examples = "3940")
	private BigDecimal amount;

	@Schema(description = "The first day of a period of its own, when the member has one", examples = "2026-05-10")
	@DateTimeFormat(iso = DATE)
	private LocalDate deviationFromDate;

	@Schema(description = "The last day of a period of its own, when the member has one", examples = "2026-05-31")
	@DateTimeFormat(iso = DATE)
	private LocalDate deviationToDate;

	public static NormCalculationMember create() {
		return new NormCalculationMember();
	}

	public String getRowId() {
		return rowId;
	}

	public void setRowId(final String rowId) {
		this.rowId = rowId;
	}

	public NormCalculationMember withRowId(final String rowId) {
		this.rowId = rowId;
		return this;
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

	public String getName() {
		return name;
	}

	public void setName(final String name) {
		this.name = name;
	}

	public NormCalculationMember withName(final String name) {
		this.name = name;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public NormCalculationMember withRole(final String role) {
		this.role = role;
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

	public Integer getNormRowId() {
		return normRowId;
	}

	public void setNormRowId(final Integer normRowId) {
		this.normRowId = normRowId;
	}

	public NormCalculationMember withNormRowId(final Integer normRowId) {
		this.normRowId = normRowId;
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

	public LocalDate getDeviationFromDate() {
		return deviationFromDate;
	}

	public void setDeviationFromDate(final LocalDate deviationFromDate) {
		this.deviationFromDate = deviationFromDate;
	}

	public NormCalculationMember withDeviationFromDate(final LocalDate deviationFromDate) {
		this.deviationFromDate = deviationFromDate;
		return this;
	}

	public LocalDate getDeviationToDate() {
		return deviationToDate;
	}

	public void setDeviationToDate(final LocalDate deviationToDate) {
		this.deviationToDate = deviationToDate;
	}

	public NormCalculationMember withDeviationToDate(final LocalDate deviationToDate) {
		this.deviationToDate = deviationToDate;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationMember that = (NormCalculationMember) o;
		return Objects.equals(rowId, that.rowId)
			&& Objects.equals(partyId, that.partyId)
			&& Objects.equals(name, that.name)
			&& Objects.equals(role, that.role)
			&& Objects.equals(included, that.included)
			&& Objects.equals(days, that.days)
			&& Objects.equals(normRowId, that.normRowId)
			&& Objects.equals(normRowName, that.normRowName)
			&& Objects.equals(amount, that.amount)
			&& Objects.equals(deviationFromDate, that.deviationFromDate)
			&& Objects.equals(deviationToDate, that.deviationToDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(rowId, partyId, name, role, included, days, normRowId, normRowName, amount, deviationFromDate, deviationToDate);
	}

	@Override
	public String toString() {
		return "NormCalculationMember{" +
			"rowId='" + rowId + '\'' +
			", partyId='" + partyId + '\'' +
			", name='" + name + '\'' +
			", role='" + role + '\'' +
			", included=" + included +
			", days=" + days +
			", normRowId=" + normRowId +
			", normRowName='" + normRowName + '\'' +
			", amount=" + amount +
			", deviationFromDate=" + deviationFromDate +
			", deviationToDate=" + deviationToDate +
			'}';
	}
}
