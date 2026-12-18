package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Objects;

@Schema(description = "The actualisation created in Lifecare FamilyCare, with what the service linked and found")
public class ActualisationIntakeResponse {

	@Schema(description = "The id of the created actualisation", examples = "98765")
	private Integer actualisationId;

	@Schema(description = "The id of the service the actualisation is linked to, when one was linked", examples = "12345")
	private Integer serviceId;

	@Schema(description = "The id of the investigation the actualisation is linked to, when one was linked", examples = "12345")
	private Integer investigationId;

	@Schema(description = "The caseworker of the person's open service, set on the actualisation. Absent when none was found")
	private Caseworker caseworker;

	public static ActualisationIntakeResponse create() {
		return new ActualisationIntakeResponse();
	}

	public Integer getActualisationId() {
		return actualisationId;
	}

	public void setActualisationId(final Integer actualisationId) {
		this.actualisationId = actualisationId;
	}

	public ActualisationIntakeResponse withActualisationId(final Integer actualisationId) {
		this.actualisationId = actualisationId;
		return this;
	}

	public Integer getServiceId() {
		return serviceId;
	}

	public void setServiceId(final Integer serviceId) {
		this.serviceId = serviceId;
	}

	public ActualisationIntakeResponse withServiceId(final Integer serviceId) {
		this.serviceId = serviceId;
		return this;
	}

	public Integer getInvestigationId() {
		return investigationId;
	}

	public void setInvestigationId(final Integer investigationId) {
		this.investigationId = investigationId;
	}

	public ActualisationIntakeResponse withInvestigationId(final Integer investigationId) {
		this.investigationId = investigationId;
		return this;
	}

	public Caseworker getCaseworker() {
		return caseworker;
	}

	public void setCaseworker(final Caseworker caseworker) {
		this.caseworker = caseworker;
	}

	public ActualisationIntakeResponse withCaseworker(final Caseworker caseworker) {
		this.caseworker = caseworker;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ActualisationIntakeResponse that = (ActualisationIntakeResponse) o;
		return Objects.equals(actualisationId, that.actualisationId) && Objects.equals(serviceId, that.serviceId)
			&& Objects.equals(investigationId, that.investigationId) && Objects.equals(caseworker, that.caseworker);
	}

	@Override
	public int hashCode() {
		return Objects.hash(actualisationId, serviceId, investigationId, caseworker);
	}

	@Override
	public String toString() {
		return "ActualisationIntakeResponse{" +
			"actualisationId=" + actualisationId +
			", serviceId=" + serviceId +
			", investigationId=" + investigationId +
			", caseworker=" + caseworker +
			'}';
	}
}
