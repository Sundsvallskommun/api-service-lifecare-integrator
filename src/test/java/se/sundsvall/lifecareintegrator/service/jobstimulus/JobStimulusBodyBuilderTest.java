package se.sundsvall.lifecareintegrator.service.jobstimulus;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusBodyBuilder.buildPeriodAdded;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.CURRENT;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.CURRENT_SAVED;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.JSON;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.WITH_CO_APPLICANT;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.WITH_CO_APPLICANT_SAVED;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.jobStimulus;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.toTree;
import static se.sundsvall.lifecareintegrator.service.jobstimulus.JobStimulusFixtures.tree;

class JobStimulusBodyBuilderTest {

	@Test
	void turnsTheReadPeriodsAndANewOneIntoExactlyTheCapturedSaveBody() {
		final var body = buildPeriodAdded(jobStimulus(CURRENT), "2028-01-15", "2030-01-14");

		assertThat(toTree(body)).isEqualTo(tree(CURRENT_SAVED));
	}

	@Test
	void addsTheFirstPeriodOfSomeoneWhoHasNone() {
		final var none = jobStimulus(CURRENT, json -> ((ObjectNode) json.get("applicant")).putArray("periods"));

		final var body = toTree(buildPeriodAdded(none, "2026-10-01", "2028-09-30"));

		assertThat(body.get("applicant").get("periods")).isEqualTo(JSON.readTree("""
			[{"personId":"19880209T050","personIdFormatted":"880209-T050","fromDate":"2026-10-01","toDate":"2028-09-30","markedForRemoval":false}]"""));
	}

	@Test
	void givesMinDateZeroAfterAPeriodWithoutEnd() {
		final var openEnded = jobStimulus(CURRENT, json -> ((ObjectNode) json.get("applicant").get("periods").get(0)).putNull("toDate"));

		final var body = toTree(buildPeriodAdded(openEnded, "2028-01-15", "2030-01-14"));

		assertThat(body.get("applicant").get("periods").get(1).get("minDate").asInt()).isZero();
	}

	@Test
	void sendsTheApplicantsAndTheCoApplicantsSetsBackLikeTheCapturedSaveBody() {
		final var body = toTree(buildPeriodAdded(jobStimulus(WITH_CO_APPLICANT), "2030-01-01", "2031-12-31"));

		final var captured = tree(WITH_CO_APPLICANT_SAVED);
		final var applicant = (ObjectNode) body.get("applicant").deepCopy();
		((ArrayNode) applicant.get("periods")).remove(2);
		assertThat(applicant).isEqualTo(captured.get("applicant"));
		final var coApplicant = (ObjectNode) captured.get("coApplicant").deepCopy();
		coApplicant.putArray("periods");
		assertThat(body.get("coApplicant")).isEqualTo(coApplicant);
	}

	@Test
	void keepsTheCoApplicantsPeriodsWhenTheApplicantGetsOne() {
		final var current = jobStimulus(WITH_CO_APPLICANT, json -> ((ObjectNode) json.get("coApplicant")).set("periods", JSON.readTree("""
			[{ "jobStimulusId": 115, "personId": "20120505T020", "fromDate": "2026-09-01", "toDate": "2028-08-31", "markedForRemoval": false },
			 { "jobStimulusId": 116, "personId": "20120505T020", "fromDate": "2028-09-01", "toDate": "2030-08-31", "markedForRemoval": false }]""")));

		final var body = toTree(buildPeriodAdded(current, "2030-01-01", "2031-12-31"));

		assertThat(body.get("applicant").get("periods").values()).extracting(period -> period.get("fromDate").asString()).containsExactly("2026-01-01", "2028-01-01", "2030-01-01");
		final var coApplicantPeriods = body.get("coApplicant").get("periods");
		assertThat(coApplicantPeriods.values()).extracting(period -> period.get("jobStimulusId").asInt()).containsExactly(115, 116);
		// minDate is counted per person.
		assertThat(coApplicantPeriods.get(0).get("minDate").asInt()).isZero();
		assertThat(coApplicantPeriods.get(1).get("minDate").asString()).isEqualTo("2028-08-31");
		assertThat(body.get("coApplicant").get("name").asString()).isEqualTo("Jeppson, Medsökande");
	}
}
