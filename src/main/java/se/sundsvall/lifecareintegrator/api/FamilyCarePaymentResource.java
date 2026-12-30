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
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.PaymentOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisterPaymentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.RegisteredPaymentsResponse;
import se.sundsvall.lifecareintegrator.service.payment.FamilyCarePaymentService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.created;
import static org.springframework.http.ResponseEntity.ok;
import static org.springframework.web.util.UriComponentsBuilder.fromPath;

@RestController
@Validated
@RequestMapping("/{municipalityId}/family-care")
@Tag(name = "Family care", description = "Lifecare family care operations: the service makes the Lifecare calls an operation takes and answers in its own models")
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class FamilyCarePaymentResource {

	private final FamilyCarePaymentService paymentService;

	FamilyCarePaymentResource(final FamilyCarePaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@GetMapping(path = "/services/{serviceId}/payments/options", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get what a payment on a service can be registered with",
		description = "The payment methods in use, the active payees and the address payee, the posting rows, the balances and the months Lifecare takes payments for, with values to start a new payment from",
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
	ResponseEntity<PaymentOptions> getPaymentOptions(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(paymentService.getPaymentOptions(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/payments", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the payments registered on a service",
		description = "The payments Lifecare lists as the service's latest, the latest payment date first",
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
				description = "Lifecare could not be reached, would not give a session or answered with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RegisteredPaymentsResponse> getRegisteredPayments(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(paymentService.getRegisteredPayments(municipalityId, serviceId));
	}

	@PostMapping(path = "/services/{serviceId}/payments", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Register a payment on a service",
		description = "Fills Lifecare's proposal for a new payment from the request and the payee's details, checks that the service's person has a household on the payment date and that Lifecare has no standing payment like it, and registers it. A create is never retried: a 502 means the payment may have been registered",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
				Problem.class, ConstraintViolationProblem.class
			}))),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "409",
				description = "Lifecare already has a standing payment with the same amount, month, payment date and account. The detail names its id. Nothing is registered",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the payment, or it cannot be registered with what Lifecare offers on the service: the payment method, month, purpose, payee or balance, the maximum amount, or no household on the payment date. Nothing is registered",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error. When Lifecare's proposal names no person or payment date, the detail says so. When the create was sent but not confirmed, or answered without an id, the detail says to check the service's payments in Lifecare before registering again",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open. Nothing is sent",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<CreateResponse> registerPayment(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final RegisterPaymentRequest request) {

		final var response = paymentService.registerPayment(municipalityId, serviceId, request);
		return created(fromPath("/{municipalityId}/family-care/services/{serviceId}/payments").buildAndExpand(municipalityId, serviceId).toUri())
			.body(response);
	}
}
