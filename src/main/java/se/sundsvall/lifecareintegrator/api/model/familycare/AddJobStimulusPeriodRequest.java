package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A job stimulus (jobbstimulans) period to add for the service's applicant in Lifecare")
public class AddJobStimulusPeriodRequest {

	@Schema(description = "The first day of the period", examples = "2028-01-15")
	@NotNull
	private LocalDate fromDate;

	@Schema(description = "The last day of the period. Left out, the end Lifecare gives a period starting on fromDate", examples = "2030-01-14")
	private LocalDate toDate;

	public static AddJobStimulusPeriodRequest create() {
		return new AddJobStimulusPeriodRequest();
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public void setFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
	}

	public AddJobStimulusPeriodRequest withFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
		return this;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public void setToDate(final LocalDate toDate) {
		this.toDate = toDate;
	}

	public AddJobStimulusPeriodRequest withToDate(final LocalDate toDate) {
		this.toDate = toDate;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final AddJobStimulusPeriodRequest that = (AddJobStimulusPeriodRequest) o;
		return Objects.equals(fromDate, that.fromDate)
			&& Objects.equals(toDate, that.toDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(fromDate, toDate);
	}

	@Override
	public String toString() {
		return "AddJobStimulusPeriodRequest{" +
			"fromDate=" + fromDate +
			", toDate=" + toDate +
			'}';
	}
}
