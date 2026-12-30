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
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateReminderRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.ReminderOptions;
import se.sundsvall.lifecareintegrator.api.model.familycare.RemindersResponse;
import se.sundsvall.lifecareintegrator.service.reminder.FamilyCareReminderService;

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
@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
	Problem.class, ConstraintViolationProblem.class
})))
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class FamilyCareReminderResource {

	private static final String REMINDERS_PATH = "/services/{serviceId}/reminders";
	private static final String REMINDER_PATH = REMINDERS_PATH + "/{reminderId}";

	private final FamilyCareReminderService reminderService;

	FamilyCareReminderResource(final FamilyCareReminderService reminderService) {
		this.reminderService = reminderService;
	}

	@GetMapping(path = REMINDERS_PATH, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the reminders on a service",
		description = "The reminders (bevakningar) on the service and on what is under it, such as its decisions, soonest first",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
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
	ResponseEntity<RemindersResponse> getReminders(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(reminderService.getReminders(municipalityId, serviceId));
	}

	@GetMapping(path = REMINDERS_PATH + "/options", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get what a reminder on a service can have",
		description = "The active priorities and statuses a reminder (bevakning) can have, and the ones Lifecare proposes for a new one",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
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
	ResponseEntity<ReminderOptions> getReminderOptions(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(reminderService.getReminderOptions(municipalityId, serviceId));
	}

	@PostMapping(path = REMINDERS_PATH, consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Create a reminder on a service",
		description = "Creates a manual reminder (bevakning) on the service for the person, for the service's own caseworker. A second call creates a second reminder",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created, with the new reminder's id when exactly one reminder on the service is new", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service, or Party has no person with the partyId",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the reminder, or it cannot be created with what Lifecare offers on the service: a date in the past, no manual reminder on the service, no caseworker, or a priority or status that is not an active one. Nothing is created",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no proposal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<CreateResponse> createReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final CreateReminderRequest request) {

		final var location = fromPath("/{municipalityId}/family-care" + REMINDERS_PATH).buildAndExpand(municipalityId, serviceId).toUri();
		return reminderService.createReminder(municipalityId, serviceId, request)
			.map(reminder -> created(location).body(reminder))
			.orElseGet(() -> created(location).build());
	}

	@PutMapping(path = REMINDER_PATH, consumes = APPLICATION_JSON_VALUE)
	@Operation(summary = "Change a reminder on a service",
		description = "Changes a reminder's (bevakning's) date, text, priority or status, which is also how one is marked done. A changed date must be today or later; an unchanged one may be in the past",
		responses = {
			@ApiResponse(responseCode = "204", description = "Changed"),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service, or the reminder is not on it",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the change, or the date was moved into the past, or the priority or status is not an active one. Nothing is changed",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error, or answered without the reminder or the proposal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> changeReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Parameter(name = "reminderId", description = "The Lifecare reminder id", example = "40") @Positive @PathVariable final Long reminderId,
		@Valid @NotNull @RequestBody final ChangeReminderRequest request) {

		reminderService.changeReminder(municipalityId, serviceId, reminderId, request);
		return noContent().build();
	}

	@DeleteMapping(path = REMINDER_PATH)
	@Operation(summary = "Remove a reminder from a service",
		responses = {
			@ApiResponse(responseCode = "204", description = "Removed"),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service, or the reminder is not on it",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the removal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> removeReminder(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Parameter(name = "reminderId", description = "The Lifecare reminder id", example = "40") @Positive @PathVariable final Long reminderId) {

		reminderService.removeReminder(municipalityId, serviceId, reminderId);
		return noContent().build();
	}
}
