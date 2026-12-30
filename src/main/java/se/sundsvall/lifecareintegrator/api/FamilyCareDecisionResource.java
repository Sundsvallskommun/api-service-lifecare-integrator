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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionReasonsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DecisionTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.SavedDecision;
import se.sundsvall.lifecareintegrator.service.decision.FamilyCareDecisionService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.created;
import static org.springframework.http.ResponseEntity.noContent;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.web.util.UriComponentsBuilder.fromPath;

@RestController
@Validated
@RequestMapping("/{municipalityId}/family-care")
@Tag(name = "Family care", description = "Lifecare family care operations: the service makes the Lifecare calls an operation takes and answers in its own models")
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class FamilyCareDecisionResource {

	private final FamilyCareDecisionService decisionService;

	FamilyCareDecisionResource(final FamilyCareDecisionService decisionService) {
		this.decisionService = decisionService;
	}

	@GetMapping(path = "/services/{serviceId}/decision-types", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the decision types a decision on a service can be saved with",
		description = "The decision types active on the service, in Lifecare's order, each with Lifecare's category",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no proposal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<DecisionTypesResponse> getDecisionTypes(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(decisionService.getDecisionTypes(municipalityId, serviceId));
	}

	@GetMapping(path = "/decision-types/{code}/reasons", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the reasons a decision of a decision type can give",
		description = "The reasons in Lifecare's list for the decision type, in its order, each with the heading it sits under",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such decision type",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<DecisionReasonsResponse> getDecisionTypeReasons(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "code", description = "The decision type's code in Lifecare", example = "153") @Positive @PathVariable final Long code) {

		return ok(decisionService.getDecisionReasons(code));
	}

	@PostMapping(path = "/services/{serviceId}/decisions", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Save a new decision on a service",
		description = "Fills Lifecare's proposal for a new decision from the request, with the caller's user as the decision maker, and saves it. With a calculationId the proposal is read with that normberäkning, as Lifecare's calculation view reads it. A create is never retried: a 502 means the decision may have been saved",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the decision, or it cannot be saved with what Lifecare offers on the service: the decision type, the period it requires, the decision maker, the co-applicant's reason, or write protection without a message. Nothing is saved",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no proposal. When the create was sent but not confirmed, or answered without an id, the detail says to check the service's decisions in Lifecare before saving again",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open. The decision is not saved",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<CreateResponse> registerDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Parameter(name = "calculationId", description = "The normberäkning the decision is made from", example = "25") @Positive @RequestParam(required = false) final Long calculationId,
		@Valid @NotNull @RequestBody final DecisionRequest request) {

		final var response = decisionService.createDecision(municipalityId, serviceId, calculationId, request);
		return created(fromPath("/{municipalityId}/family-care/decisions/{id}").buildAndExpand(municipalityId, response.getId()).toUri())
			.body(response);
	}

	@GetMapping(path = "/decisions/{decisionId}", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get a saved decision",
		description = "The decision as Lifecare has it saved, without the persons it concerns",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such decision",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no decision",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<SavedDecision> getSavedDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "decisionId", description = "The decision's id in Lifecare", example = "98") @Positive @PathVariable final Long decisionId) {

		return ok(decisionService.getDecision(municipalityId, decisionId));
	}

	@PutMapping(path = "/decisions/{decisionId}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Change a saved decision",
		description = "Fills the saved decision from the request, with the caller's user as the decision maker, and saves it. Its decision type cannot change, and a decision whose message Lifecare has write-protected cannot be changed at all",
		responses = {
			@ApiResponse(responseCode = "204", description = "No content"),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such decision",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the change, or it cannot be saved: the decision is write-protected, the decision type changes, or what the service offers does not allow it, as for a new decision. Nothing is saved",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error, answered no decision or no proposal, or did not confirm the change. A change can be saved again",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open. The decision is not saved",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> changeDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "decisionId", description = "The decision's id in Lifecare", example = "98") @Positive @PathVariable final Long decisionId,
		@Valid @NotNull @RequestBody final DecisionRequest request) {

		decisionService.updateDecision(municipalityId, decisionId, request);
		return noContent().build();
	}
}
