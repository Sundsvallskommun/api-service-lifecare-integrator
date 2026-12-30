package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.Objects;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;

@Schema(description = "A household member of a normberäkning to create")
public class NormCalculationMemberRequest {

	@Schema(description = "The member's party id", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	@NotNull
	@ValidUuid
	private String partyId;

	@Schema(description = "Whether the member is the applicant, who stands for Lifecare's first member when no person matches it", examples = "true")
	private Boolean applicant;

	@Schema(description = "Whether the member is included in the calculation. Left out, included", examples = "true")
	private Boolean included;

	@Schema(description = "The member's days in the household when fewer than the whole period. Left out, the days of the previous calculation are kept when they fit the period", examples = "15")
	@Positive
	private Integer days;

	public static NormCalculationMemberRequest create() {
		return new NormCalculationMemberRequest();
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public NormCalculationMemberRequest withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public Boolean getApplicant() {
		return applicant;
	}

	public void setApplicant(final Boolean applicant) {
		this.applicant = applicant;
	}

	public NormCalculationMemberRequest withApplicant(final Boolean applicant) {
		this.applicant = applicant;
		return this;
	}

	public Boolean getIncluded() {
		return included;
	}

	public void setIncluded(final Boolean included) {
		this.included = included;
	}

	public NormCalculationMemberRequest withIncluded(final Boolean included) {
		this.included = included;
		return this;
	}

	public Integer getDays() {
		return days;
	}

	public void setDays(final Integer days) {
		this.days = days;
	}

	public NormCalculationMemberRequest withDays(final Integer days) {
		this.days = days;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final NormCalculationMemberRequest that = (NormCalculationMemberRequest) o;
		return Objects.equals(partyId, that.partyId)
			&& Objects.equals(applicant, that.applicant)
			&& Objects.equals(included, that.included)
			&& Objects.equals(days, that.days);
	}

	@Override
	public int hashCode() {
		return Objects.hash(partyId, applicant, included, days);
	}

	@Override
	public String toString() {
		return "NormCalculationMemberRequest{" +
			"partyId='" + partyId + '\'' +
			", applicant=" + applicant +
			", included=" + included +
			", days=" + days +
			'}';
	}
}
