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
import java.time.YearMonth;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.familycare.Calculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateNormCalculationRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.LatestNormCalculationsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculation;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationCatalogue;
import se.sundsvall.lifecareintegrator.api.model.familycare.NormCalculationChange;
import se.sundsvall.lifecareintegrator.service.FamilyCareService;
import se.sundsvall.lifecareintegrator.service.normcalculation.NormCalculationService;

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
@ApiResponse(responseCode = "502",
	description = "Lifecare could not be reached, would not give a session or answered with an error",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "503",
	description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class FamilyCareResource {

	private final NormCalculationService normCalculationService;
	private final FamilyCareService familyCareService;

	FamilyCareResource(final NormCalculationService normCalculationService, final FamilyCareService familyCareService) {
		this.normCalculationService = normCalculationService;
		this.familyCareService = familyCareService;
	}

	@GetMapping(path = "/persons/{partyId}/calculations/previous", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get a person's previous normberäkning",
		description = "The person's calculation with the latest period before the given month, read from the 13 months before it. A calculation's period is the month of its to-date, or of its from-date when it has none. Of calculations with the same period, a final one goes before one in progress, then the highest id",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "204", description = "The person has no calculation before the month", content = @Content),
			@ApiResponse(responseCode = "404",
				description = "Lifecare or Party has no such object",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Calculation> getPreviousCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "before", description = "The month the calculation's period lies before, yyyy-MM", example = "2026-05") @NotNull @DateTimeFormat(pattern = "yyyy-MM") @RequestParam final YearMonth before) {

		return familyCareService.getPreviousCalculation(municipalityId, partyId, before)
			.map(ResponseEntity::ok)
			.orElseGet(() -> noContent().build());
	}

	@PostMapping(path = "/services/{serviceId}/norm-calculations", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Create a normberäkning on a service",
		description = "Fills Lifecare's proposal from the request, carries the members' days over from the service's previous calculation, has Lifecare place the members and count the amounts, and saves it. With finalize it is saved again as final. A create is never retried: a 502 that says so means the calculation may exist, and a 502 with an id means it was saved under that id",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare or Party has no such object",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the calculation, the catalogue has no entry with a name the request gives, Lifecare's household has no member the request names, no member is included, or an own household size is asked for without a size. Nothing is created",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<NormCalculation> createNormCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final CreateNormCalculationRequest request) {

		final var calculation = normCalculationService.createCalculation(municipalityId, serviceId, request);
		return created(fromPath("/{municipalityId}/family-care/norm-calculations/{calculationId}").buildAndExpand(municipalityId, calculation.getCalculationId()).toUri())
			.body(calculation);
	}

	@GetMapping(path = "/services/{serviceId}/norm-calculations", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the latest normberäkningar on a service",
		description = "The calculations Lifecare lists as the latest on the service, each with whether it is saved as final",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<LatestNormCalculationsResponse> getLatestNormCalculations(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(normCalculationService.getLatestCalculations(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/norm-calculations/catalogue", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get what a new normberäkning on a service may name",
		description = "The norms and the income, expense and special expense types Lifecare offers for a new calculation on the service. Norm rows come with a calculation, so they are empty here",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<NormCalculationCatalogue> getNormCalculationCatalogue(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(normCalculationService.getCatalogue(municipalityId, serviceId));
	}

	@GetMapping(path = "/norm-calculations/{calculationId}", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get a normberäkning with what a change may name",
		description = "The calculation as Lifecare holds it, with the row ids a change names and the norms, norm rows and types Lifecare offers for it",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare or Party has no such object",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the request",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<NormCalculation> getNormCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The calculation's id in Lifecare", example = "54321") @Positive @PathVariable final Long calculationId) {

		return ok(normCalculationService.getCalculation(municipalityId, calculationId));
	}

	@PatchMapping(path = "/norm-calculations/{calculationId}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Change a normberäkning",
		description = "Makes at most one change, has Lifecare place the members and count the amounts, shared costs and jobbstimulans again, and saves it. Without a change the calculation is counted and saved again. With finalize it is saved as final, after which Lifecare allows no change. A removed row goes to 0, which Lifecare drops",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare or Party has no such object",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the change, the calculation is saved as final, the catalogue has no active type, norm or norm row the change names, the income type is already on the calculation, or an own household size is asked for without a size",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<NormCalculation> changeNormCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The calculation's id in Lifecare", example = "54321") @Positive @PathVariable final Long calculationId,
		@Valid @NotNull @RequestBody final NormCalculationChange change) {

		return ok(normCalculationService.changeCalculation(municipalityId, calculationId, change));
	}

	@DeleteMapping(path = "/norm-calculations/{calculationId}")
	@Operation(summary = "Remove a normberäkning",
		description = "Lifecare's api2/Calculation/Delete",
		responses = {
			@ApiResponse(responseCode = "204", description = "Removed"),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such calculation",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the removal, with Lifecare's text",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<Void> deleteNormCalculation(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "calculationId", description = "The calculation's id in Lifecare", example = "54321") @Positive @PathVariable final Long calculationId) {

		normCalculationService.deleteCalculation(municipalityId, calculationId);
		return noContent().build();
	}
}
