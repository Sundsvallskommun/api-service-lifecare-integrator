# Changelog

Every change to the service, newest date first. One short line per change.

## 2026-12-30

- Remove line breaks from the calling system and the client reference when they are written to the application log.
- Rework how logged objects take their ids, so an id from a request is no longer narrowed to a smaller number type.
- Fix the decision, document and norm calculation prints, which called a Lifecare path Lifecare's test environment does not have and named the decision in a way it refuses.
- Log the person's partyId and the record's service on reads and changes of a person's journal notes, documents and attached files, and the person's partyId on a created reminder.
- Show the time a journal note is about in `GET …/family-care/persons/{partyId}/journal-notes/{id}` and its change, not the time it was written.
- Add `GET /{municipalityId}/family-care/persons/{partyId}/documents/{id}/file`, which reads the PDF Lifecare stores for one of the person's attached documents, such as an application's, logged as `ATTACHMENT`.
- Deprecate `GET /{municipalityId}/documents` and `GET /{municipalityId}/documents/{documentId}/content`, which the `/family-care/` records and the attached file replace.
- Show every journal note and document written under the areas in `GET …/family-care/persons/{partyId}/records`, whatever its type code, so a document of any type created through the service is listed.
- Answer a reminder create with the new reminder's id, found among the service's reminders since Lifecare's create answers none.
- Fix the list, change and removal of a service's reminders, which called a Lifecare endpoint Lifecare's test environment does not have.
- Log listed norm calculations, decisions, calculations and changed records under the service Lifecare names for them, and an investigation's calculation under none.
- Add `DELETE /{municipalityId}/family-care/norm-calculations/{calculationId}` and `GET …/family-care/norm-calculations/{calculationId}/pdf`, `…/decisions/{decisionId}/pdf` and `…/documents/{id}/pdf`, which remove a normberäkning and read Lifecare's prints.
- Deprecate `DELETE /{municipalityId}/professional-web/calculations/{calculationId}` and the three `/professional-web` prints, which the `/family-care/` operations replace.

## 2026-12-29

- Read the job stimulus periods for a norm calculation, and send a reminder removal, through typed Lifecare models.
- Let `CallerInterceptor` register itself from `configuration`, replacing `CallerConfiguration`.
- Declare `X-Sent-By` as a required header on every operation, and leave `X-Reference` and the 401 out of the OpenAPI specification.
- Stop refusing a long calling system, user or `X-Reference` with 400; a read whose access cannot be logged answers 503.
- Rename `LogSanitizer` to `Redactor` and its `describe` to `describeRedacted`, and tidy its names and comments.
- Remove `integration.lifecare-professionalweb.session-cookie`: the service always signs in to ProfessionalWeb itself.
- Filter FamilyCare decisions in `GET /{municipalityId}/decisions` on validity overlap with `from`/`to`, as elderly care decisions are, instead of on the decision date.
- Answer the FamilyCare lists with the page the caller asked for, counted from 1.
- Rework the normberäkning to read and write Lifecare's JSON through typed models.
- Answer `POST /{municipalityId}/calculations`, `POST …/actualisations` and `POST …/actualisations/intake` without a `Location`, which pointed at paths that do not exist.
- Fail `GET /{municipalityId}/decisions` when Party fails after Lifecare has answered, instead of reporting the source as unavailable.
- Answer a saved decision without a date with `date` null, like its other missing fields.
- Require the person's `partyId` on `GET /{municipalityId}/documents/{documentId}/content` and `POST …/actualisations/{actualisationId}/attachments`, and answer 404 for a document or actualisation that is not the person's.
- Add `GET /{municipalityId}/family-care/services/{serviceId}/norm-calculations`, which reads the latest normberäkningar on a service and whether each is final.
- Deprecate `GET /{municipalityId}/professional-web/services/{serviceId}/calculations/latest`, which `GET …/family-care/services/{serviceId}/norm-calculations` replaces.
- Add `GET /{municipalityId}/family-care/persons/{partyId}/records`, `GET …/journal-notes/contents` and `…/documents/contents`, `GET` and `PUT …/journal-notes/{id}` and `…/documents/{id}`, `GET …/services/{serviceId}/journal-note-types` and `…/document-types`, and `POST …/services/{serviceId}/journal-notes` and `…/documents`, which read a person's journal notes and documents in the areas asked for, and create and change one from the caseworker's choices.
- Deprecate the ProfessionalWeb document pass-throughs that the `/family-care/` record operations replace.
- Add `GET` and `POST /{municipalityId}/family-care/services/{serviceId}/reminders`, `GET …/reminders/options`, and `PUT` and `DELETE …/reminders/{reminderId}`, which read a service's reminders and what a reminder can have, and create, change and remove one from the caseworker's choices.
- Deprecate the ProfessionalWeb reminder pass-throughs that the `/family-care/` reminder operations replace.
- Add `GET` and `POST /{municipalityId}/family-care/services/{serviceId}/job-stimulus-periods`, which read a service's job stimulus periods and add one for the applicant.
- Deprecate the ProfessionalWeb job stimulus pass-throughs that the `/family-care/` job stimulus operations replace.
- Deprecate `GET /{municipalityId}/users`, which no client uses, and answer it with an object holding the caseworkers.
- Move the building of the create answers out of the resources into the services.

## 2026-12-28

- Add `GET /{municipalityId}/family-care/services/{serviceId}/norm-calculations/catalogue`, which reads the norms and types a new normberäkning on a service may name.
- Deprecate the ProfessionalWeb payment and decision pass-throughs that the `/family-care/` payment and decision operations replace.
- Deprecate the ProfessionalWeb calculation pass-throughs that the `/family-care/` norm-calculation operations replace, all but the latest calculation and delete.
- Deprecate `POST /{municipalityId}/actualisations`, which `POST …/actualisations/intake` replaces.
- Deprecate `GET /{municipalityId}/executions`, `/investigations`, `/resource-allocations`, `/contacts`, `/decisions/{decisionId}` and `POST …/professional-web/payees`, which no client uses.
- Add `GET /{municipalityId}/family-care/services/{serviceId}/decision-types`, `GET …/decision-types/{code}/reasons`, `POST …/services/{serviceId}/decisions`, and `GET` and `PUT …/decisions/{decisionId}`, which read what a decision can be saved with and a saved decision, and save a decision from the caseworker's choices.
- Add `GET /{municipalityId}/family-care/services/{serviceId}/payments/options`, `GET …/payments` and `POST …/payments`, which read what a payment can be registered with and the service's payments, and register a payment from Lifecare's ids.
- Rework the ProfessionalWeb client so that Feign reads and writes typed Lifecare models.
- Add `integration.lifecare-professionalweb.test-decision-maker`, which names the decision maker of decisions saved in a test environment.

## 2026-12-18

- Add `GET` and `PATCH /{municipalityId}/family-care/norm-calculations/{calculationId}`, which read a normberäkning with its catalogues and change it one row at a time with Lifecare's counting.
- Add `GET /{municipalityId}/family-care/persons/{partyId}/calculations/previous`, which answers a person's latest normberäkning before a month.
- Add `POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations`, which creates a normberäkning from business values and does Lifecare's counting.
- Add `POST /{municipalityId}/actualisations/intake`, which creates an actualisation from catalogue names and finds the caseworker.

## 2026-12-17

- Answer 404 with the detail `No person found for partyId '…'` again when Lifecare holds no such person.

## 2026-12-16

- Fix ProfessionalWeb sign-in on Lifecare's own TSS login page, used when `integration.lifecare-professionalweb.idp-method` is `TSS`.

## 2026-12-04

- Read the calling system from the JWT that WSO2 passes on in `X-JWT-Assertion` instead of `Authorization`.

## 2026-12-03

- Log who read or changed ProfessionalWeb reminders, decisions, prints, job stimulus and payments.
- Refuse a ProfessionalWeb reminder or job stimulus write whose `serviceId` is not one whole number in one spelling (400).
- Log who read or changed ProfessionalWeb documents, journal notes and calculations.
- Refuse a ProfessionalWeb journal note or document write, or a calculation update, whose `serviceId` is not one whole number in one spelling (400).
- Refuse calls whose calling system, user or user type is longer than the access log keeps (400).
- Stop logging a read when Lifecare answered with nothing.
- Keep reads of the access log from stopping the Lifecare reads it logs when they fail.
- Make the access log's circuit breaker cover writing rows, which it did not.
- Refuse a document id longer than 255 characters in `GET /documents/{documentId}/content` (400).
- Refuse a ProfessionalWeb `serviceId` larger than a 64-bit whole number (400).

## 2026-12-02

- Refuse calls without a JWT naming the calling system (401) or without the user in `X-Sent-By` (400).
- Describe `X-Sent-By` and the 401 answer on every operation in the OpenAPI.
- Add a MariaDB database for the access log, configured with `spring.datasource.url`, `username` and `password`.
- Log who read a person through `GET /person`, with the client's reference from `X-Reference`, and answer 503 when the access cannot be logged.
- Add `GET /access-log/objects`, `/references` and `/users` to read the access log.
- Log who read or changed family care and elderly care objects, and answer 503 when a read cannot be logged.
- Remove `POST /professional-web/exchange`, which passed any ProfessionalWeb call through.
- Refuse an `X-Reference` longer than 255 characters (400).

## 2026-11-27

- Rework the source statuses and the date window in `DecisionService`.
- Rework how a single elderly care decision is read.
- Rework the paged family care responses as records.
- Fix a ProfessionalWeb print form sent again after a new sign-in carrying the token of the lost session.

## 2026-11-26

- Add two-factor sign-in to ProfessionalWeb with a TOTP code, switched on by `integration.lifecare-professionalweb.two-factor-enabled`.
- Rename the OpenAPI schema `CreatedResource`, answered by `POST /calculations` and `POST /actualisations`, to `CreateResponse`.
- Rework how the ProfessionalWeb write resources build their answers.
- Answer 204 instead of 201 to `POST /professional-web/reminders` when Lifecare gives no answer, as the other ProfessionalWeb writes do.
- Stop counting Party client errors against the Party circuit breaker, as the other integrations do.
- Leave out a FamilyCare decision page whose `Result` is `null` instead of reporting FamilyCare as unavailable in `GET /decisions`.
- Make the circuit breakers on the integrations take effect by adding `spring-boot-starter-aspectj`.
- Rework how `DecisionService` maps a single decision.
- Rework how `FamilyCareService.createCalculation` collects the household members.
- Stop counting a ProfessionalWeb answer of 401, 409 or another client error answered with 502 against its circuit breaker.

## 2026-11-25

- Read everything before `to` or after `from`, or everything when both are left out, instead of a ten-year window ending today.
- Stop masking parts of UUIDs and long numeric ids as personnummer in logs and problem details.
- Refuse a reminder update whose body gives the id as a decimal such as `7.0`, as document updates already do.
- Describe the answer of `GET /professional-web/persons/{partyId}/documents` as an object in the OpenAPI, as Lifecare sends it.
- Answer 400 to a negative `offset` on `GET /users` instead of passing it to FamilyCare.
- Rename the OpenAPI operations `getAmount`, `getSharedCost` and `getJobStimuli` to `getCalculationAmount`, `getCalculationSharedCost` and `getCalculationJobStimuli`.
- Name the helper methods in the integrations with a verb.
- Rework the ProfessionalWeb session code.
- Leave a missing entry out of a page of FamilyCare results instead of returning it as `null`.
- Fail at startup when `integration.party.url` is unset, as the other integrations do.
- Rework the FamilyCare mappers and the decision code.
- Answer 400 with its own message when only `from` lies after 2100-12-31 or only `to` before 1900-01-01.
- Refuse a reminder, journal note or document update whose body repeats the id field in another case.
- Send the configured ProfessionalWeb identity cookies on every call, over any value a pasted session cookie carries.
- Fix a NullPointerException when debug logging a Lifecare error that has no body.

## 2026-11-24

- FamilyCare: pass a 404 for a person or document content through with Lifecare's message.
- Remove null guards in the mappers and the error decoder that never trigger.
- ProfessionalWeb: put the api2 calls behind one client, one integration and one service (HYDRAN-3431).
- Let dept44's PII masking keep UUIDs readable in LogSanitizer instead of doing it by hand.

## 2026-11-23

- Party: drop the `max-party-ids-per-call` and `max-legal-ids-per-call` settings.
- Party: split the lookup into one method per direction.
- ProfessionalWeb: make `amountType` and `calculationId` optional on the decision proposal (HYDRAN-3431).
- ProfessionalWeb: ask for the household by service instead of by partyId (HYDRAN-3431).
- ProfessionalWeb: answer 502 without a retry when Lifecare answers a write with an HTML page (HYDRAN-3431).
- ProfessionalWeb: move a service's job stimulus periods to the job stimulus resource (HYDRAN-3431).
- ProfessionalWeb: fix prints posting the answered parameter questions as an empty form (HYDRAN-3431).
- ProfessionalWeb: fix the Referer of a print form sent again after a session renewal (HYDRAN-3431).

## 2026-11-20

- ProfessionalWeb: add resources for reminders, payments, payees, household, decisions, journal notes, documents,
  calculations, job stimulus and prints (HYDRAN-3431).
- ProfessionalWeb: map api2 refusals to 400, 403, 404, 422 and 502 with Lifecare's text (HYDRAN-3431).
- ProfessionalWeb: send sign-in and exchange over OkHttp pinned to HTTP/1.1 (HYDRAN-3431).
- ProfessionalWeb: lay out the code like the other integrations (HYDRAN-3431).

## 2026-11-19

- Rename the EC and FC integrations to `elderlycare` and `familycare`. Breaks deployments: the keys become
  `integration.elderlycare.*` and `integration.familycare.*` (env `INTEGRATION_ELDERLYCARE_*`,
  `INTEGRATION_FAMILYCARE_*` including `USERKEY`), and the Feign client, circuit breaker and error names follow.
- Require the Lifecare keys percent-encoded and refuse to start on a decoded key. Breaks deployments holding a decoded key.
- Return nested lists in calculations, payments, investigations, services and family care decisions as `[]`, not `null`.
- Split the decision and request mappers and map lists inline.

## 2026-11-18

- Add `docs/`, `AGENTS.md` and this changelog.
- Keep Lifecare's message for statuses without an `HttpStatus` constant.
- Resolve party ids and caseworker names in the services before mapping.

## 2026-10-27

- Bump dept44-service-parent to 8.1.0.

## 2026-10-09

- Bump dept44-service-parent to 8.0.12.

## 2026-09-30

- ProfessionalWeb: pass a browser form through.
- ProfessionalWeb: stop reading Lifecare's parameter page as a lost session.
- Keep a null error body snippet null when capping it.
- Bump dept44-service-parent to 8.0.11.

## 2026-09-28

- ProfessionalWeb: block path traversal in the pass-through.

## 2026-09-25

- Add a pass-through to Lifecare ProfessionalWeb for api-service-caremanagement:
  `POST /{municipalityId}/professional-web/exchange`.
- ProfessionalWeb: run on a handed-in session while MobilityGuard is unreachable.
- ProfessionalWeb: keep the traffic out of payload logging.
- ProfessionalWeb: go through the JVM's proxy, like the FC client.

## 2026-09-24

- Party: cache partyId ↔ personnummer lookups in memory.

## 2026-09-23

- Carry Lifecare's own error message on as the problem `detail`.

## 2026-09-22

- FC: expose a partyId for decision and calculation persons.
- FC: request the first page instead of the second.
- FC: generate the models for the dates FamilyCare actually sends.
- FC: accept every LogonType that GetUsers returns.
- Document how the two FC surfaces refuse the wrong key.

## 2026-09-09

- Add `GET /{municipalityId}/decisions/{decisionId}`.
- FC: send dates as RFC 3339 date-times (HYDRAN-2963).

## 2026-08-31

- Keep partyIds readable under dept44 8.0.10's wider personnummer mask.
- Bump dept44-service-parent to 8.0.10.

## 2026-08-24

- Decisions: correct the payload, name months instead of numbering them, and narrow what reaches the log
  (HYDRAN-2805).
- Employee: the client returns an Optional (HYDRAN-2805).
- EC: read date-times as LocalDateTime (HYDRAN-2612).
- Send the Lifecare API key in the query string only (HYDRAN-2612).

## 2026-08-21

- Recover Lifecare error messages and log the error body verbatim (HYDRAN-2612).
- Pin the Lifecare clients to HTTP/1.1 and keep secrets out of the logs (HYDRAN-2612).

## 2026-08-20

- FC: separate key for the user directory (HYDRAN-2612).
- EC: fix the person filter (HYDRAN-2612).

## 2026-08-17

- Fix the OpenAPI specification.
- Bump dept44-service-parent to 8.0.9.

## 2026-07-13

- Bump dept44-service-parent to 8.0.8.

## 2026-07-06

- Use BigDecimal for monetary fields (HYDRAN-2629).
- Normalise the API models and group them into domain sub-packages (HYDRAN-2629).

## 2026-07-03

- Resolve the default decision window in Europe/Stockholm time (HYDRAN-2629).

## 2026-07-02

- Add the public API and service layer: unified decisions and the full FC surface (HYDRAN-2629).

## 2026-06-30

- Add the Lifecare EC integration: SoL and LSS decisions (HYDRAN-2613).
- Add the Lifecare FC integration (HYDRAN-2613).
- Add the Party integration (HYDRAN-2608).

## 2026-06-29

- Create the service from the dept44 template.

