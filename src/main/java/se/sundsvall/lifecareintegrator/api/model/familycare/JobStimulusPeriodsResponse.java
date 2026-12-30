package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Objects;

@Schema(description = "The job stimulus (jobbstimulans) periods on a service in Lifecare")
public class JobStimulusPeriodsResponse {

	@ArraySchema(schema = @Schema(description = "The applicant's periods, then the co-applicant's, in Lifecare's order"))
	private List<JobStimulusPeriod> periods;

	public static JobStimulusPeriodsResponse create() {
		return new JobStimulusPeriodsResponse();
	}

	public List<JobStimulusPeriod> getPeriods() {
		return periods;
	}

	public void setPeriods(final List<JobStimulusPeriod> periods) {
		this.periods = periods;
	}

	public JobStimulusPeriodsResponse withPeriods(final List<JobStimulusPeriod> periods) {
		this.periods = periods;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final JobStimulusPeriodsResponse that = (JobStimulusPeriodsResponse) o;
		return Objects.equals(periods, that.periods);
	}

	@Override
	public int hashCode() {
		return Objects.hash(periods);
	}

	@Override
	public String toString() {
		return "JobStimulusPeriodsResponse{" +
			"periods=" + periods +
			'}';
	}
}
