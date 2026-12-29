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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import se.sundsvall.dept44.common.validators.annotation.ValidMunicipalityId;
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;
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
@Tag(name = "ProfessionalWeb documents", description = "Lifecare ProfessionalWeb journal notes and documents, with Lifecare's JSON passed through untouched")
@ApiResponse(responseCode = "400", description = "Bad request", content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(oneOf = {
	Problem.class, ConstraintViolationProblem.class
})))
@ApiResponse(responseCode = "403",
	description = "Lifecare does not let the integration account do this",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "404",
	description = "Lifecare found nothing there, or Party knows no person by the partyId",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "422",
	description = "Lifecare refused the request, with Lifecare's text",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
@ApiResponse(responseCode = "502",
	description = "Lifecare could not be reached, would not give a session or answered with an error",
	content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
class ProfessionalWebDocumentResource {

	private final ProfessionalWebService service;

	ProfessionalWebDocumentResource(final ProfessionalWebService service) {
		this.service = service;
	}

	@GetMapping(path = "/persons/{partyId}/documents", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "List a person's journal notes and documents",
		description = "Deprecated: use GET /{municipalityId}/family-care/persons/{partyId}/records instead. Lifecare's api2/Document/GetDocumentsListForClient/",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDocuments(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId) {

		return ok(service.getDocuments(municipalityId, partyId));
	}

	@GetMapping(path = "/journal-notes/{id}", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a journal note to show",
		description = "Deprecated: use GET /{municipalityId}/family-care/persons/{partyId}/journal-notes/contents instead. Lifecare's api2/Document/GetJournalNoteWithContent/, without revisions",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id of the journal note", example = "1") @Positive @PathVariable final Long id) {

		return ok(service.getJournalNote(municipalityId, id));
	}

	@GetMapping(path = "/journal-notes/{id}/edit", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a journal note to edit",
		description = "Deprecated: use GET /{municipalityId}/family-care/persons/{partyId}/journal-notes/{id} instead. Lifecare's api2/Document/GetJournalNoteWithContent/, with revisions, as the object an update takes back",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getJournalNoteForEdit(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id of the journal note", example = "1") @Positive @PathVariable final Long id) {

		return ok(service.getJournalNoteForEdit(municipalityId, id));
	}

	@GetMapping(path = "/documents/{id}", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a document to show",
		description = "Deprecated: use GET /{municipalityId}/family-care/persons/{partyId}/documents/contents instead. Lifecare's api2/Document/GetDocumentWithContent/, without revisions",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id", example = "1") @Positive @PathVariable final Long id) {

		return ok(service.getDocument(municipalityId, id));
	}

	@GetMapping(path = "/documents/{id}/edit", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get a document to edit",
		description = "Deprecated: use GET /{municipalityId}/family-care/persons/{partyId}/documents/{id} instead. Lifecare's api2/Document/GetDocumentWithContent/, with revisions, as the object an update takes back",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDocumentForEdit(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id", example = "1") @Positive @PathVariable final Long id) {

		return ok(service.getDocumentForEdit(municipalityId, id));
	}

	@GetMapping(path = "/services/{serviceId}/journal-notes/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's proposal for a new journal note on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/journal-note-types instead. Lifecare's api2/Document/GetNoteProposalForService",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getJournalNoteProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getJournalNoteProposal(municipalityId, serviceId));
	}

	@GetMapping(path = "/services/{serviceId}/documents/proposal", produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Get Lifecare's proposal for a new document on a service",
		description = "Deprecated: use GET /{municipalityId}/family-care/services/{serviceId}/document-types instead. Lifecare's api2/Document/GetDocumentProposalForService",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's answer",
				content = @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(type = "object"))),
			@ApiResponse(responseCode = "503",
				description = "An integration is refused at once while its circuit breaker is open, or the access could not be logged so the answer is withheld",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getDocumentProposal(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "42") @Positive @PathVariable final Long serviceId) {

		return ok(service.getDocumentProposal(municipalityId, serviceId));
	}

	@PostMapping(path = "/journal-notes", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Create a journal note",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/journal-notes instead. Lifecare's api2/Document/CreateJournalNote/. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> createJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return service.createJournalNote(municipalityId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PutMapping(path = "/journal-notes/{id}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Update a journal note",
		description = "Deprecated: use PUT /{municipalityId}/family-care/persons/{partyId}/journal-notes/{id} instead. Lifecare's api2/Document/UpdateJournalNote/. The body is sent to Lifecare as it is, and its documentId must be the one in the path",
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
	ResponseEntity<byte[]> updateJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id of the journal note", example = "1") @Positive @PathVariable final Long id,
		@RequestBody final byte[] body) {

		return service.updateJournalNote(municipalityId, id, body)
			.map(ResponseEntity::ok)
			.orElseGet(() -> noContent().build());
	}

	@PostMapping(path = "/documents", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Create a document",
		description = "Deprecated: use POST /{municipalityId}/family-care/services/{serviceId}/documents instead. Lifecare's api2/Document/CreateDocument/. The body is sent to Lifecare as it is",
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
	ResponseEntity<byte[]> createDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@RequestBody final byte[] body) {

		return service.createDocument(municipalityId, body)
			.map(answer -> status(CREATED).body(answer))
			.orElseGet(() -> noContent().build());
	}

	@PutMapping(path = "/documents/{id}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(deprecated = true,
		summary = "Update a document",
		description = "Deprecated: use PUT /{municipalityId}/family-care/persons/{partyId}/documents/{id} instead. Lifecare's api2/Document/UpdateDocument/. The body is sent to Lifecare as it is, and its documentId must be the one in the path",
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
	ResponseEntity<byte[]> updateDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "id", description = "The Lifecare document id", example = "1") @Positive @PathVariable final Long id,
		@RequestBody final byte[] body) {

		return service.updateDocument(municipalityId, id, body)
			.map(ResponseEntity::ok)
			.orElseGet(() -> noContent().build());
	}
}
