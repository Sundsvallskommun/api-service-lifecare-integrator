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
@Tag(name = "ProfessionalWeb reminders", description = "Lifecare ProfessionalWeb reminders, with Lifecare's JSON passed through untouched")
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
class ProfessionalWebReminderResource {

	private final ProfessionalWebService service;

	ProfessionalWebReminderResource(final ProfessionalWebService service) {
		this.service = service;
	}

	@GetMapping(path = "/services/{serviceId}/reminders", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "List the reminders of a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/reminders instead. Lifecare's api2/Reminders/ListRemindersByServiceIdAndCaseworkerIds/",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> listReminders(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.listReminders(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/reminders/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's proposal for a new reminder on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/reminders/options instead. Lifecare's api2/Reminders/GetProposalForService",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getReminderProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getReminderProposal(municipalityId, serviceId));
	}

	@GetMapping(path = "/reminders/{reminderId}", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a reminder",
		description = "Deprecated: use PUT /{municipalityId}/family-care/services/{serviceId}/reminders/{reminderId}, which reads the reminder, instead. Lifecare's api2/Reminders/GetReminderEditComposite",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "reminderId", description = "The Lifecare reminder id", example = "7") @Positive @PathVariable final Long reminderId) {

		return ok(service.getReminder(municipalityId, reminderId));
	}

	@PostMapping(path = "/reminders", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Create a reminder",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/reminders instead. Lifecare's api2/Reminders/CreateReminder. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> createReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return service.createReminder(municipalityId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PutMapping(path = "/reminders/{reminderId}", consumes = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Update a reminder",
		description = "Deprecated: use PUT /{municipalityId}/family-care/services/{serviceId}/reminders/{reminderId} instead. Lifecare's api2/Reminders/UpdateReminder. The body is sent to Lifecare as it is, and its reminderId must be the one in the path",
		requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
		responses = {
			@ApiResponse(responseCode = "204", description = "Updated"),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> updateReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "reminderId", description = "The Lifecare reminder id", example = "7") @Positive @PathVariable final Long reminderId,
		@RequestBody final byte[] body) {

		service.updateReminder(municipalityId, reminderId, body);
		return noContent().build();
	}

	@DeleteMapping(path = "/reminders/{reminderId}")
	@Operation(deprecated = true,
		summary = "Remove a reminder",
		description = "Deprecated: use DELETE /{municipalityId}/family-care/services/{serviceId}/reminders/{reminderId} instead. Lifecare's api2/Reminders/RemoveReminder",
		responses = {
			@ApiResponse(responseCode = "204", description = "Removed"),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> removeReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "reminderId", description = "The Lifecare reminder id", example = "7") @Positive @PathVariable final Long reminderId) {

		service.removeReminder(municipalityId, reminderId);
		return noContent().build();
	}
}
