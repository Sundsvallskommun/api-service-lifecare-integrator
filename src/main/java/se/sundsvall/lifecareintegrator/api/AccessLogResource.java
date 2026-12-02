package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.OneOf;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.lifecareintegrator.api.model.accesslog.AccessLogPagingParameters;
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
	@ApiResponse(responseCode = "500", description = "Internal server error", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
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
		@Parameter(name = "source", description = "The care area the object was given out by", example = "FAMILY_CARE") @OneOf({
			"FAMILY_CARE", "ELDERLY_CARE_SOL", "ELDERLY_CARE_LSS"
		}) @NotBlank @RequestParam final String source,
		@Parameter(name = "type", description = "The kind of object", example = "DECISION") @OneOf({
			"ACTUALISATION", "CALCULATION", "CONTACT", "DECISION", "DOCUMENT", "EXECUTION", "INVESTIGATION", "JOB_STIMULUS", "PAYEE", "PAYMENT", "PERSON", "REMINDER", "RESOURCE_ALLOCATION", "SERVICE"
		}) @NotBlank @RequestParam final String type,
		@Parameter(name = "id", description = "The object's id in Lifecare, or the partyId for a person", example = "12345") @NotBlank @RequestParam final String id,
		@Valid final AccessLogPagingParameters paging) {

		return ok(accessLogService.getByObject(municipalityId, source, type, id, paging.getPage(), paging.getLimit()));
	}

	@GetMapping(path = "/references", produces = APPLICATION_JSON_VALUE)
	@Operation(description = "Get the accesses a calling system made under one reference, newest first, whichever system sent it")
	ResponseEntity<PagedAccessLogResponse> getByReference(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@Parameter(name = "reference", description = "The reference the calling system sent in X-Reference", example = "ERRAND-42") @NotBlank @RequestParam final String reference,
		@Valid final AccessLogPagingParameters paging) {

		return ok(accessLogService.getByReference(municipalityId, reference, paging.getPage(), paging.getLimit()));
	}

	@GetMapping(path = "/users", produces = APPLICATION_JSON_VALUE)
	@Operation(description = "Get what one user has accessed in every calling system, newest first. The user is matched regardless of case and type")
	ResponseEntity<PagedAccessLogResponse> getByUser(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@Parameter(name = "user", description = "The user as sent in X-Sent-By, without the type", example = "joe01doe") @NotBlank @RequestParam final String user,
		@Valid final AccessLogPagingParameters paging) {

		return ok(accessLogService.getByUser(municipalityId, user, paging.getPage(), paging.getLimit()));
	}
}
