package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogObjectParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogReferenceParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogUserParameters;
import se.sundsvall.lifecareintegrator.api.model.accesslog.PagedAccessLogResponse;
import se.sundsvall.lifecareintegrator.service.AccessLogService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.ok;

@RestController
@Validated
@RequestMapping("/{municipalityId}/access-log")
@Tag(name = "Access log", description = "Who accessed which Lifecare object, read one key at a time within a municipality")
@ApiResponses(value = {
	@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
	@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
		Problem.class, ConstraintViolationProblem.class
	}))),
	@ApiResponse(responseCode = "500", description = "Internal server error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
	@ApiResponse(responseCode = "503", description = "The access log is refused at once while its circuit breaker is open", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
})
class AccessLogResource {

	private final AccessLogService accessLogService;

	AccessLogResource(final AccessLogService accessLogService) {
		this.accessLogService = accessLogService;
	}

	@GetMapping(path = "/objects", produces = APPLICATION_JSON_VALUE)
	@Operation(description = "Get the accesses to one Lifecare object, newest first. The answer leaves out the references")
	ResponseEntity<PagedAccessLogResponse> getByObject(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Valid final AccessLogObjectParameters parameters) {

		return ok(accessLogService.getByObject(municipalityId, parameters));
	}

	@GetMapping(path = "/references", produces = APPLICATION_JSON_VALUE)
	@Operation(description = "Get the accesses a calling system made under one reference, newest first, whichever system sent it")
	ResponseEntity<PagedAccessLogResponse> getByReference(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Valid final AccessLogReferenceParameters parameters) {

		return ok(accessLogService.getByReference(municipalityId, parameters));
	}

	@GetMapping(path = "/users", produces = APPLICATION_JSON_VALUE)
	@Operation(description = "Get what one user has accessed in every calling system, newest first. The user is matched regardless of case and type")
	ResponseEntity<PagedAccessLogResponse> getByUser(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Valid final AccessLogUserParameters parameters) {

		return ok(accessLogService.getByUser(municipalityId, parameters));
	}
}
