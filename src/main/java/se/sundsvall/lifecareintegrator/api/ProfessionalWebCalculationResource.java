package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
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
@Tag(name = "ProfessionalWeb calculations", description = "Lifecare ProfessionalWeb calculations (beräkningar), with Lifecare's JSON passed through untouched")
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
class ProfessionalWebCalculationResource {

	private final ProfessionalWebService service;

	ProfessionalWebCalculationResource(final ProfessionalWebService service) {
		this.service = service;
	}

	@GetMapping(path = "/services/{serviceId}/calculations/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's underlag for a new calculation on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/norm-calculations/catalogue and POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations instead. Lifecare's api2/Calculation/GetProposalService",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculationProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getCalculationProposal(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/calculations/latest", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get the latest calculation on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/norm-calculations instead. Lifecare's api2/Calculation/ListCalculations, only the latest",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "array"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getLatestCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getLatestCalculation(municipalityId, serviceId));
	}

	@GetMapping(path = "/calculations/{calculationId}", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a calculation to show",
		description = "Deprecated: use GET /{municipalityId}/family-care/norm-calculations/{calculationId} or GET /{municipalityId}/family-care/persons/{partyId}/calculations/previous instead. Lifecare's api2/Calculation/GetCalculation",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The Lifecare calculation (beräkning) id", example = "7") @Positive @PathVariable final Long calculationId) {

		return ok(service.getCalculation(municipalityId, calculationId));
	}

	@GetMapping(path = "/calculations/{calculationId}/edit", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a calculation to edit",
		description = "Deprecated: use GET /{municipalityId}/family-care/norm-calculations/{calculationId} and PATCH /{municipalityId}/family-care/norm-calculations/{calculationId} instead. Lifecare's api2/Calculation/GetCalculationForEdit, the object an update takes back",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculationForEdit(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The Lifecare calculation (beräkning) id", example = "7") @Positive @PathVariable final Long calculationId) {

		return ok(service.getCalculationForEdit(municipalityId, calculationId));
	}

	@PostMapping(path = "/calculations/place-persons", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Let Lifecare place the household's members on a norm's rows",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations and PATCH /{municipalityId}/family-care/norm-calculations/{calculationId}, which count, instead. Lifecare's api2/Calculation/PlacePersons. Changes nothing in Lifecare. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> placePersons(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return ok(service.placePersons(body));
	}

	@PostMapping(path = "/calculations/amount", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Let Lifecare count a member's amount for a period",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations and PATCH /{municipalityId}/family-care/norm-calculations/{calculationId}, which count, instead. Lifecare's api2/Calculation/GetAmount. Changes nothing in Lifecare. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculationAmount(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return ok(service.getCalculationAmount(body));
	}

	@PostMapping(path = "/calculations/shared-cost", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Let Lifecare count a household's shared costs for a period",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations and PATCH /{municipalityId}/family-care/norm-calculations/{calculationId}, which count, instead. Lifecare's api2/Calculation/GetSharedCost. Changes nothing in Lifecare. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "number"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculationSharedCost(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return ok(service.getCalculationSharedCost(body));
	}

	@PostMapping(path = "/calculations/job-stimuli", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Let Lifecare mark which members of a calculation have job stimulus",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations and PATCH /{municipalityId}/family-care/norm-calculations/{calculationId}, which count, instead. Lifecare's api2/Calculation/GetJobStimuliForCalculation. Changes nothing in Lifecare. The body is sent to Lifecare as it is",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getCalculationJobStimuli(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return ok(service.getCalculationJobStimuli(body));
	}

	@PostMapping(path = "/services/{serviceId}/calculations", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Create a calculation on a service",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations instead. Lifecare's api2/Calculation/Create. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> createCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId,
		@RequestBody final byte[] body) {

		return service.createCalculation(municipalityId, serviceId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PutMapping(path = "/calculations/{calculationId}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Update a calculation",
		description = "Deprecated: use PATCH /{municipalityId}/family-care/norm-calculations/{calculationId} instead. Lifecare's api2/Calculation/Update. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> updateCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The Lifecare calculation (beräkning) id", example = "7") @Positive @PathVariable final Long calculationId,
		@RequestBody final byte[] body) {

		return service.updateCalculation(municipalityId, calculationId, body)
			.map(ResponseEntity::ok)
			.orElseGet(() -> noContent().build());
	}

	@DeleteMapping(path = "/calculations/{calculationId}")
	@Operation(deprecated = true,
		summary = "Remove a calculation",
		description = "Deprecated: use DELETE /{municipalityId}/family-care/norm-calculations/{calculationId} instead. Lifecare's api2/Calculation/Delete",
		responses = {
			@ApiResponse(responseCode = "204", description = "Removed"),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> deleteCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The Lifecare calculation (beräkning) id", example = "7") @Positive @PathVariable final Long calculationId) {

		service.deleteCalculation(municipalityId, calculationId);
		return noContent().build();
	}
}
