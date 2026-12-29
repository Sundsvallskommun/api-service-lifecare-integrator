package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.noContent;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.http.ResponseEntity.status;

@RestController
@Validated
@RequestMapping("/{municipalityId}/professional-web")
@Tag(name = "ProfessionalWeb payments", description = "Lifecare ProfessionalWeb payments (utbetalningar), payees and households, with Lifecare's JSON passed through untouched")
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
	description = "Lifecare could not be reached, would not give a session, answered with an error or named no person for the service",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class ProfessionalWebPaymentResource {

	private final ProfessionalWebService service;

	ProfessionalWebPaymentResource(final ProfessionalWebService service) {
		this.service = service;
	}

	@GetMapping(path = "/services/{serviceId}/payments/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's underlag for a new payment on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/payments/options and POST /{municipalityId}/family-care/services/{serviceId}/payments instead. Lifecare's api2/Payment/GetPaymentForCreate",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getPaymentProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getPaymentProposal(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/payments/latest", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get the latest payments on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/payments instead. Lifecare's api2/Payment/GetLatestPayments",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "array"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getLatestPayments(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getLatestPayments(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/household", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Ask whether the person of a service has a household on a date",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/payments, which checks the household, instead. Lifecare's api2/Household/HasHouseholdThisDate/, for the person Lifecare's api2/Payment/GetPaymentForCreate names for the service. Lifecare answers true or false",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "boolean"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> hasHousehold(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId,
		@Parameter(name = "date", description = "The date", example = "2026-11-01") @RequestParam @DateTimeFormat(iso = DATE) final LocalDate date) {

		return ok(service.hasHousehold(municipalityId, serviceId, date));
	}

	@PostMapping(path = "/services/{serviceId}/payments", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Register a payment on a service",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/payments instead. Lifecare's api2/Payment/Create. The body is sent to Lifecare as it is, and not sent again unless Lifecare refuses it for a missing session",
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
	ResponseEntity<byte[]> createPayment(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId,
		@RequestBody final byte[] body) {

		return service.createPayment(municipalityId, serviceId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PostMapping(path = "/payees", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Create a payee",
		description = "Deprecated: no client uses it, and it goes in a coming release. Lifecare's api2/Payee/Create. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> createPayee(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return service.createPayee(municipalityId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}
}
