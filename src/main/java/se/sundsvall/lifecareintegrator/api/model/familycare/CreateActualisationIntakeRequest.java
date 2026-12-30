package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@Schema(description = "Request to create an actualisation in Lifecare FamilyCare from catalogue names. The service looks up the ids and the caseworker.")
public class CreateActualisationIntakeRequest {

	@Schema(description = "The party id of the person the actualisation concerns", examples = "81471222-5798-11e9-ae24-57fa13b361e1")
	@NotNull
	@ValidUuid
	private String partyId;

	@Schema(description = "The date of the actualisation", examples = "2026-05-01")
	@NotNull
	@DateTimeFormat(iso = DATE)
	private LocalDate date;

	@Schema(description = "The name of the actualisation type in Lifecare's catalogue, compared trimmed and ignoring case", examples = "EK Nyansökan Digital Ekonomiskt bistånd")
	@NotBlank
	private String typeName;

	@Schema(description = "The name of the reason, among the type's reasons, compared trimmed and ignoring case", examples = "Ekonomiskt bistånd")
	@NotBlank
	private String reasonName;

	@Schema(description = "The name of the from-who value, among the type's values, compared trimmed and ignoring case", examples = "Den enskilde")
	@NotBlank
	private String fromWhoName;

	@Schema(description = "The name of the organization, compared trimmed and ignoring case", examples = "Ekonomiskt bistånd")
	@NotBlank
	private String organisationName;

	@Schema(description = "Whether to link the person's first service, or else investigation, of a type the actualisation type accepts. Absent means false", examples = "true")
	private Boolean linkExistingCases;

	public static CreateActualisationIntakeRequest create() {
		return new CreateActualisationIntakeRequest();
	}

	public String getPartyId() {
		return partyId;
	}

	public void setPartyId(final String partyId) {
		this.partyId = partyId;
	}

	public CreateActualisationIntakeRequest withPartyId(final String partyId) {
		this.partyId = partyId;
		return this;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(final LocalDate date) {
		this.date = date;
	}

	public CreateActualisationIntakeRequest withDate(final LocalDate date) {
		this.date = date;
		return this;
	}

	public String getTypeName() {
		return typeName;
	}

	public void setTypeName(final String typeName) {
		this.typeName = typeName;
	}

	public CreateActualisationIntakeRequest withTypeName(final String typeName) {
		this.typeName = typeName;
		return this;
	}

	public String getReasonName() {
		return reasonName;
	}

	public void setReasonName(final String reasonName) {
		this.reasonName = reasonName;
	}

	public CreateActualisationIntakeRequest withReasonName(final String reasonName) {
		this.reasonName = reasonName;
		return this;
	}

	public String getFromWhoName() {
		return fromWhoName;
	}

	public void setFromWhoName(final String fromWhoName) {
		this.fromWhoName = fromWhoName;
	}

	public CreateActualisationIntakeRequest withFromWhoName(final String fromWhoName) {
		this.fromWhoName = fromWhoName;
		return this;
	}

	public String getOrganisationName() {
		return organisationName;
	}

	public void setOrganisationName(final String organisationName) {
		this.organisationName = organisationName;
	}

	public CreateActualisationIntakeRequest withOrganisationName(final String organisationName) {
		this.organisationName = organisationName;
		return this;
	}

	public Boolean getLinkExistingCases() {
		return linkExistingCases;
	}

	public void setLinkExistingCases(final Boolean linkExistingCases) {
		this.linkExistingCases = linkExistingCases;
	}

	public CreateActualisationIntakeRequest withLinkExistingCases(final Boolean linkExistingCases) {
		this.linkExistingCases = linkExistingCases;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final CreateActualisationIntakeRequest that = (CreateActualisationIntakeRequest) o;
		return Objects.equals(partyId, that.partyId) && Objects.equals(date, that.date) && Objects.equals(typeName, that.typeName)
			&& Objects.equals(reasonName, that.reasonName) && Objects.equals(fromWhoName, that.fromWhoName)
			&& Objects.equals(organisationName, that.organisationName) && Objects.equals(linkExistingCases, that.linkExistingCases);
	}

	@Override
	public int hashCode() {
		return Objects.hash(partyId, date, typeName, reasonName, fromWhoName, organisationName, linkExistingCases);
	}

	@Override
	public String toString() {
		return "CreateActualisationIntakeRequest{" +
			"partyId='" + partyId + '\'' +
			", date=" + date +
			", typeName='" + typeName + '\'' +
			", reasonName='" + reasonName + '\'' +
			", fromWhoName='" + fromWhoName + '\'' +
			", organisationName='" + organisationName + '\'' +
			", linkExistingCases=" + linkExistingCases +
			'}';
	}
}
