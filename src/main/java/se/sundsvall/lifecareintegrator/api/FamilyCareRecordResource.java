package se.sundsvall.lifecareintegrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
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
import se.sundsvall.dept44.common.validators.annotation.ValidUuid;
import se.sundsvall.dept44.problem.Problem;
import se.sundsvall.dept44.problem.violations.ConstraintViolationProblem;
import se.sundsvall.dept44.support.Identifier;
import se.sundsvall.lifecareintegrator.api.model.common.CreateResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.ChangeRecordRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateDocumentRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.CreateJournalNoteRequest;
import se.sundsvall.lifecareintegrator.api.model.familycare.DocumentTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.JournalNoteTypesResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContent;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordContentsResponse;
import se.sundsvall.lifecareintegrator.api.model.familycare.RecordsResponse;
import se.sundsvall.lifecareintegrator.service.record.FamilyCareRecordService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static org.springframework.http.MediaType.APPLICATION_PDF_VALUE;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON_VALUE;
import static org.springframework.http.ResponseEntity.created;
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
class FamilyCareRecordResource {

	private static final String PERSON_PATH = "/persons/{partyId}";
	private static final String SERVICE_PATH = "/services/{serviceId}";

	private final FamilyCareRecordService recordService;

	FamilyCareRecordResource(final FamilyCareRecordService recordService) {
		this.recordService = recordService;
	}

	@GetMapping(path = PERSON_PATH + "/records", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get a person's journal notes and documents",
		description = "The person's journal notes and documents written under one of the areas, as the person's list in Lifecare shows them, without the content",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordsResponse> getRecords(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok(recordService.getRecords(municipalityId, partyId, areas));
	}

	@GetMapping(path = PERSON_PATH + "/journal-notes/contents", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the contents of a person's journal notes",
		description = "The content of each of the person's journal notes written under one of the areas, each read on its own to show, not to edit. A content Lifecare will not give is left out of its entry",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered the list with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContentsResponse> getJournalNoteContents(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok(recordService.getJournalNoteContents(municipalityId, partyId, areas));
	}

	@GetMapping(path = PERSON_PATH + "/journal-notes/{id}", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get one of a person's journal notes",
		description = "The journal note with its content, as Lifecare opens it to edit. It must be one of the person's journal notes written under one of the areas",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId, or the journal note is not one of the person's in the areas",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered without the record",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContent> getJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "id", description = "The Lifecare id of the journal note", example = "27") @Positive @PathVariable final Long id,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok(recordService.getJournalNote(municipalityId, partyId, id, areas));
	}

	@PutMapping(path = PERSON_PATH + "/journal-notes/{id}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Change one of a person's journal notes",
		description = "Changes the journal note's content, and its date, time or write protection when given, keeping everything else as Lifecare has it. It must be one of the person's journal notes written under one of the areas, and not write-protected or locked",
		responses = {
			@ApiResponse(responseCode = "200", description = "Changed, with the journal note as it was saved", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId, or the journal note is not one of the person's in the areas",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "409",
				description = "The journal note is write-protected or locked in Lifecare. Nothing is changed",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the change",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered without the record",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContent> changeJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "id", description = "The Lifecare id of the journal note", example = "27") @Positive @PathVariable final Long id,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas,
		@Valid @NotNull @RequestBody final ChangeRecordRequest request) {

		return ok(recordService.changeJournalNote(municipalityId, partyId, id, areas, request));
	}

	@GetMapping(path = PERSON_PATH + "/documents/contents", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the contents of a person's documents",
		description = "The content of each of the person's documents written under one of the areas, forms and PDF files left out, each read on its own to show, not to edit. A content Lifecare will not give is left out of its entry",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session or answered the list with an error",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContentsResponse> getDocumentContents(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok(recordService.getDocumentContents(municipalityId, partyId, areas));
	}

	@GetMapping(path = PERSON_PATH + "/documents/{id}", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get one of a person's documents",
		description = "The document with its content, as Lifecare opens it to edit. It must be one of the person's documents written under one of the areas",
		responses = {
			@ApiResponse(responseCode = "200", description = "Successful operation", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId, or the document is not one of the person's in the areas",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered without the record",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContent> getDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "id", description = "The Lifecare id of the document", example = "27") @Positive @PathVariable final Long id,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok(recordService.getDocument(municipalityId, partyId, id, areas));
	}

	@GetMapping(path = PERSON_PATH + "/documents/{id}/file", produces = APPLICATION_PDF_VALUE)
	@Operation(summary = "Get the file of one of a person's attached documents",
		description = "The PDF Lifecare stores for a document of kind Pdf, such as an application's attached file. It must be one of the person's Pdf documents written under one of the areas",
		responses = {
			@ApiResponse(responseCode = "200",
				description = "Lifecare's PDF",
				content = @Content(mediaType = APPLICATION_PDF_VALUE, schema = @Schema(type = "string", format = "binary"))),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId, or the document is not one of the person's Pdf documents in the areas",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or with something that is not a PDF",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare or Party is refused at once while its circuit breaker is open, or the access could not be logged",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<byte[]> getAttachedFile(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "id", description = "The Lifecare id of the document", example = "39") @Positive @PathVariable final Long id,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas) {

		return ok().contentType(APPLICATION_PDF).body(recordService.getAttachedFile(municipalityId, partyId, id, areas));
	}

	@PutMapping(path = PERSON_PATH + "/documents/{id}", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Change one of a person's documents",
		description = "Changes the document's content, and its date, time or write protection when given, keeping everything else as Lifecare has it. It must be one of the person's documents written under one of the areas, and not write-protected or locked",
		responses = {
			@ApiResponse(responseCode = "200", description = "Changed, with the document as it was saved", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Party has no person with the partyId, or the document is not one of the person's in the areas",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "409",
				description = "The document is write-protected or locked in Lifecare. Nothing is changed",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the change",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered without the record",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<RecordContent> changeDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "partyId", description = "Party id of the person", example = "81471222-5798-11e9-ae24-57fa13b361e1") @ValidUuid @PathVariable final String partyId,
		@Parameter(name = "id", description = "The Lifecare id of the document", example = "27") @Positive @PathVariable final Long id,
		@Parameter(name = "areas", description = "The areas whose records are kept: the first word of the name of what a record is written under, such as EK for ekonomiskt bistånd", example = "EK") @NotEmpty @RequestParam final List<String> areas,
		@Valid @NotNull @RequestBody final ChangeRecordRequest request) {

		return ok(recordService.changeDocument(municipalityId, partyId, id, areas, request));
	}

	@GetMapping(path = SERVICE_PATH + "/journal-note-types", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the types a new journal note on a service can have",
		description = "The active note types of Lifecare's proposal for a new journal note on the service, in Lifecare's order",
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
	ResponseEntity<JournalNoteTypesResponse> getJournalNoteTypes(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(recordService.getJournalNoteTypes(municipalityId, serviceId));
	}

	@GetMapping(path = SERVICE_PATH + "/document-types", produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Get the types a new document on a service can have",
		description = "The active document types of Lifecare's proposal for a new document on the service, forms left out, in Lifecare's order",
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
	ResponseEntity<DocumentTypesResponse> getDocumentTypes(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId) {

		return ok(recordService.getDocumentTypes(municipalityId, serviceId));
	}

	@PostMapping(path = SERVICE_PATH + "/journal-notes", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Create a journal note on a service",
		description = "Creates a journal note on the service from Lifecare's proposal. A second call creates a second journal note",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created, with the journal note's id when Lifecare answers it", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the journal note, or the note type is not an active one on the service. Nothing is created",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no proposal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<CreateResponse> createJournalNote(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final CreateJournalNoteRequest request) {

		final var location = fromPath("/{municipalityId}/family-care" + SERVICE_PATH + "/journal-notes").buildAndExpand(municipalityId, serviceId).toUri();
		return recordService.createJournalNote(municipalityId, serviceId, request)
			.map(response -> created(location).body(response))
			.orElseGet(() -> created(location).build());
	}

	@PostMapping(path = SERVICE_PATH + "/documents", consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
	@Operation(summary = "Create a document on a service",
		description = "Creates a document on the service from Lifecare's proposal. A second call creates a second document",
		responses = {
			@ApiResponse(responseCode = "201", description = "Created, with the document's id when Lifecare answers it", useReturnTypeSchema = true),
			@ApiResponse(responseCode = "404",
				description = "Lifecare has no such service",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "422",
				description = "Lifecare refused the document, or the document type is not an active one or is a form on the service. Nothing is created",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "502",
				description = "Lifecare could not be reached, would not give a session, answered with an error or answered no proposal",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class))),
			@ApiResponse(responseCode = "503",
				description = "Lifecare is refused at once while its circuit breaker is open",
				content = @Content(mediaType = APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = Problem.class)))
		})
	ResponseEntity<CreateResponse> createDocument(
		@Parameter(name = "municipalityId", description = "Municipality id", example = "2281") @ValidMunicipalityId @PathVariable final String municipalityId,
		@RequestHeader(Identifier.HEADER_NAME) final String sentBy,
		@Parameter(name = "serviceId", description = "The Lifecare service (insats) id", example = "24") @Positive @PathVariable final Long serviceId,
		@Valid @NotNull @RequestBody final CreateDocumentRequest request) {

		final var location = fromPath("/{municipalityId}/family-care" + SERVICE_PATH + "/documents").buildAndExpand(municipalityId, serviceId).toUri();
		return recordService.createDocument(municipalityId, serviceId, request)
			.map(response -> created(location).body(response))
			.orElseGet(() -> created(location).build());
	}
}
