package se.sundsvall.lifecareintegrator.api.model.familycare;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Objects;

@Schema(description = "A job stimulus (jobbstimulans) period on a service in Lifecare")
public class JobStimulusPeriod {

	@Schema(description = "The period's id in Lifecare. Lifecare gives every period a new id each time the periods are saved", examples = "101")
	private Integer id;

	@Schema(description = "Whose period it is", allowableValues = {
		"APPLICANT", "CO_APPLICANT"
	}, examples = "APPLICANT")
	private String role;

	@Schema(description = "The first day of the period", examples = "2026-01-01")
	private LocalDate fromDate;

	@Schema(description = "The last day of the period. Left out for a period without an end", examples = "2027-12-31")
	private LocalDate toDate;

	public static JobStimulusPeriod create() {
		return new JobStimulusPeriod();
	}

	public Integer getId() {
		return id;
	}

	public void setId(final Integer id) {
		this.id = id;
	}

	public JobStimulusPeriod withId(final Integer id) {
		this.id = id;
		return this;
	}

	public String getRole() {
		return role;
	}

	public void setRole(final String role) {
		this.role = role;
	}

	public JobStimulusPeriod withRole(final String role) {
		this.role = role;
		return this;
	}

	public LocalDate getFromDate() {
		return fromDate;
	}

	public void setFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
	}

	public JobStimulusPeriod withFromDate(final LocalDate fromDate) {
		this.fromDate = fromDate;
		return this;
	}

	public LocalDate getToDate() {
		return toDate;
	}

	public void setToDate(final LocalDate toDate) {
		this.toDate = toDate;
	}

	public JobStimulusPeriod withToDate(final LocalDate toDate) {
		this.toDate = toDate;
		return this;
	}

	@Override
	public boolean equals(final Object o) {
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final JobStimulusPeriod that = (JobStimulusPeriod) o;
		return Objects.equals(id, that.id)
			&& Objects.equals(role, that.role)
			&& Objects.equals(fromDate, that.fromDate)
			&& Objects.equals(toDate, that.toDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, role, fromDate, toDate);
	}

	@Override
	public String toString() {
		return "JobStimulusPeriod{" +
			"id=" + id +
			", role='" + role + '\'' +
			", fromDate=" + fromDate +
			", toDate=" + toDate +
			'}';
	}
}
