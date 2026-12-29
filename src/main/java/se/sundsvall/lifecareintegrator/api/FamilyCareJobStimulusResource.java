package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.familycare.AddJobStimulusPeriodRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.JobStimulusPeriodsResponse;
import se.sundsvall.lifecareintegrator.service.jobstimulus.FamilyCareJobStimulusService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.created;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.web.util.UriComponentsBuilder.fromPath;

@RestController
@Validated
@RequestMapping("/{municipalityId}/family-care")
@Tag(name = "Family care", description = "Lifecare family care operations: the service makes the Lifecare calls an operation takes and answers in its own models")
@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
	Problem.class, ConstraintViolationProblem.class
})))
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "404",
	description = "Lifecare has no such service",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class FamilyCareJobStimulusResource {

	private static final String PERIODS_PATH = "/services/{serviceId}/job-stimulus-periods";

	private final FamilyCareJobStimulusService jobStimulusService;

	FamilyCareJobStimulusResource(final FamilyCareJobStimulusService jobStimulusService) {
		this.jobStimulusService = jobStimulusService;
	}

	@GetMapping(path = PERIODS_PATH, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the job stimulus periods on a service",
		description = "The applicant's job stimulus (jobbstimulans) periods, then the co-applicant's, in Lifecare's order. Periods Lifecare has marked for removal are left out",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<JobStimulusPeriodsResponse> getJobStimulusPeriods(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(jobStimulusService.getJobStimulusPeriods(municipalityId, serviceId));
	}

	@PostMapping(path = PERIODS_PATH, consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Add a job stimulus period for the applicant on a service",
		description = "Adds a job stimulus (jobbstimulans) period for the service's applicant, ending where Lifecare says unless toDate is given. Lifecare saves the applicant's and the co-applicant's periods together and gives every period a new id, so the answer holds all the periods after the save with the ids to use from now on",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created, with all the periods after the save", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the period, or the service has no applicant in Lifecare",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error. When Lifecare gives no end date for the period, the detail says so. When the save was answered without the periods, the detail says to read them before adding the period again",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<JobStimulusPeriodsResponse> addJobStimulusPeriod(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final AddJobStimulusPeriodRequest request) {

		final var periods = jobStimulusService.addJobStimulusPeriod(municipalityId, serviceId, request);
		return created(fromPath("/{municipalityId}/family-care" + PERIODS_PATH).buildAndExpand(municipalityId, serviceId).toUri())
			.body(periods);
	}
}
