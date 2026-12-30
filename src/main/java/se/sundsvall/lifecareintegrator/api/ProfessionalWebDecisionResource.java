package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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
import se.sundsvall.lifecareintegrator.service.ProfessionalWebService;

import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.noContent;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.http.ResponseEntity.status;

@RestController
@Validated
@RequestMapping("/{municipalityId}/professional-web")
@Tag(name = "ProfessionalWeb decisions", description = "Lifecare ProfessionalWeb decisions (beslut), with Lifecare's JSON passed through untouched")
@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
	Problem.class, ConstraintViolationProblem.class
})))
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "404",
	description = "Lifecare found nothing there",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "422",
	description = "Lifecare refused the request, with Lifecare's text",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "502",
	description = "Lifecare could not be reached, would not give a session or answered with an error",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class ProfessionalWebDecisionResource {

	private final ProfessionalWebService service;

	ProfessionalWebDecisionResource(final ProfessionalWebService service) {
		this.service = service;
	}

	@GetMapping(path = "/services/{serviceId}/decisions/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's underlag for a new decision on a service, made from a calculation or without one",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/decision-types, POST /{municipalityId}/family-care/services/{serviceId}/decisions and PUT /{municipalityId}/family-care/decisions/{decisionId} instead. Lifecare's api2/Decision/GetProposalForService. Without amountType and calculationId Lifecare is asked with an empty amountType and calculationId 0, for a decision made without a calculation",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDecisionProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId,
		@Parameter(name = "amountType", description = "Which of the calculation's amounts the decision takes, empty without a calculation", example = "TotalSum") @RequestParam(defaultValue = "") final String amountType,
		@Parameter(name = "calculationId", description = "The Lifecare calculation (beräkning) id, 0 without a calculation", example = "7") @PositiveOrZero @RequestParam(defaultValue = "0") final Long calculationId) {

		return ok(service.getDecisionProposal(municipalityId, serviceId, amountType, calculationId));
	}

	@GetMapping(path = "/decision-codes/{decisionCode}/reasons", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's reasons for a decision type",
		description = "Deprecated: use GET /{municipalityId}/family-care/decision-types/{code}/reasons instead. Lifecare's api2/Decision/GetMappedDecisionReasons",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "array"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDecisionReasons(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "decisionCode", description = "The Lifecare decision type (beslutstyp) code", example = "5") @Positive @PathVariable final Long decisionCode) {

		return ok(service.getDecisionReasons(decisionCode));
	}

	@GetMapping(path = "/decisions/{decisionId}", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a decision",
		description = "Deprecated: use GET /{municipalityId}/family-care/decisions/{decisionId} instead. Lifecare's api2/Decision/GetDecision",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "decisionId", description = "The Lifecare decision id", example = "9") @Positive @PathVariable final Long decisionId) {

		return ok(service.getDecision(municipalityId, decisionId));
	}

	@PostMapping(path = "/services/{serviceId}/decisions", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Register a decision on a service",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/decisions instead. Lifecare's api2/Decision/Create. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "201",
				description = "Created, with Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "204", description = "Created, without an answer from Lifecare"),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> createDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId,
		@RequestBody final byte[] body) {

		return service.createDecision(municipalityId, serviceId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PutMapping(path = "/decisions/{decisionId}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Update a decision",
		description = "Deprecated: use PUT /{municipalityId}/family-care/decisions/{decisionId} instead. Lifecare's api2/Decision/Update. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Updated, with Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "204", description = "Updated, without an answer from Lifecare"),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> updateDecision(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "decisionId", description = "The Lifecare decision id", example = "9") @Positive @PathVariable final Long decisionId,
		@RequestBody final byte[] body) {

		return service.updateDecision(municipalityId, decisionId, body)
			.map(ResponseEntity::ok)
			.orElseGet(() -> noContent().build());
	}
}
