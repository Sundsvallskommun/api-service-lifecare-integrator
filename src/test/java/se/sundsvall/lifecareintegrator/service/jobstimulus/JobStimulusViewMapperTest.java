package se.sundsvall.lifecareintegrator.service.jobstimulus;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriod;
import se.sundsvall.lifecareintegrator.integration.professionalweb.model.LifecareJobStimulus;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.CURRENT;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.jobStimulus;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusViewMapper.toJobStimulusPeriods;

class JobStimulusViewMapperTest {

	private static JobStimulusPeriod period(final int id, final String role, final String fromDate, final String toDate) {
		final var period = JobStimulusPeriod.create().withId(id).withRole(role).withFromDate(LocalDate.parse(fromDate));
		if (toDate != null) {
			period.setToDate(LocalDate.parse(toDate));
		}
		return period;
	}

	@Test
	void readsThePeriodsPerPersonWithoutThePersonnummer() {
		final var jobStimulus = jobStimulus(CURRENT, json -> json.set("coApplicant", JSON.readTree("""
			{ "periods": [
			    { "jobStimulusId": 201, "personId": "19900101T001", "fromDate": "2026-03-01", "toDate": "", "markedForRemoval": false },
			    { "jobStimulusId": 202, "personId": "19900101T001", "fromDate": "2025-01-01", "toDate": "2025-06-30", "markedForRemoval": true }
			  ], "personId": "19900101T001", "name": "Testsson, Medsökande" }
			""")));

		assertThat(toJobStimulusPeriods(jobStimulus)).containsExactly(
			period(101, "APPLICANT", "2021-01-01", "2021-12-31"),
			period(102, "APPLICANT", "2022-07-08", "2023-07-07"),
			period(103, "APPLICANT", "2026-01-01", "2027-12-31"),
			period(201, "CO_APPLICANT", "2026-03-01", null));
	}

	@Test
	void hasNoPeriodsForAHouseholdWithoutAny() {
		assertThat(toJobStimulusPeriods(new LifecareJobStimulus(null, null, null))).isEmpty();
		assertThat(toJobStimulusPeriods(JSON.readValue("{\"applicant\":{\"periods\":null}}", LifecareJobStimulus.class))).isEmpty();
	}
}
