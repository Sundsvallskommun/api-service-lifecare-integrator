# 0010 The service offers Lifecare operations, not only Lifecare calls

**Status:** proposed, 2026-12-17

## Context

The service mirrors Lifecare almost call for call. Each of the 44 ProfessionalWeb resources is one api2 call
([0003](0003-professionalweb-resource-per-area.md)), and the bodies pass through as the client sent them. A client that
wants to get something done in Lifecare has to know the order in which Lifecare's own web app makes its calls, which
fields to carry from one answer to the next request, and which fields to blank. Today two clients do this.

api-service-caremanagement runs these sequences for the caseworker's work in Draken:

|                     Operation                      |                Calls to this service                 | Distinct endpoints |
|----------------------------------------------------|------------------------------------------------------|--------------------|
| Save a new normberäkning as final                  | 12, plus one `amount` per member with deviating days | 9 to 12            |
| Change one row of a saved normberäkning            | 5, or 7 and more when days or the norm row change    | 5 to 7             |
| Register a payment                                 | 4                                                    | 4                  |
| Save a decision                                    | 3                                                    | 3                  |
| Create an actualisation, with the application PDFs | 6, 7 when an earlier attempt is looked for           | 5 to 6             |

The final normberäkning shows the problem best. Lifecare only sets "final" on a saved calculation, so the client
creates it and then reads it back, places the persons, marks job stimulus and saves it again.

pw-drakel creates the actualisation in the same way as caremanagement. Its mapper is a port of caremanagement's, with
the same five catalogue names in its own configuration. The two differ on details: what happens when a name is
missing, which time zone gives the intake date, and how a retried create is kept from making a second actualisation.
FamilyCare cannot delete an actualisation, so a duplicate stays.

What this costs:

- Lifecare's api2 is undocumented and unversioned. caremanagement reads its JSON by field name (`calculationId`,
  `susPersonId`, `isFinalized`, `documentType_Name` and more). A Lifecare release that renames a field fails in
  caremanagement in production, not in this service's tests.
- The same Lifecare knowledge is written twice, and the copies drift.
- Each client keeps a retried create from making a second actualisation in its own way, and pw-drakel's way leaves a
  gap.
- A recalculation travels client → gateway → this service → Lifecare up to twelve times.

## Decision

The service is the only way from our services into Lifecare. Several parts of the municipality use Lifecare, and
several apps will work against different namespaces in it. None of them knows a Lifecare id before the object exists.

The service offers operations: one call that gets one thing done in Lifecare. The split is:

|                               This service owns                               |                          The client owns                           |
|-------------------------------------------------------------------------------|--------------------------------------------------------------------|
| The order of the Lifecare calls and what each one carries over                | Whether and when the operation runs                                |
| Lifecare's quirks: placeholders, fields to blank, save-then-finalize          | Values from its own domain: amounts, dates, persons, texts         |
| Turning catalogue names into Lifecare ids, and refusing a name Lifecare lacks | Which catalogue names to use                                       |
| Checks that only Lifecare's answer can make: saldo, household, finalized      | Rules of the client's own process: thresholds, errand state, roles |
| Recognising a retry of the same operation under the same `X-Reference`        | Sending the same `X-Reference` on a retry                          |

Rules for every operation:

1. Typed request and response models in `api/model`. No `JsonNode` reaches a client.
2. A refusal is 422 with a detail of the service's own that the OpenAPI contract describes, as
   [0009](0009-own-detail-for-a-missing-person.md) does for a missing person. Lifecare's wording never becomes the
   contract.
3. A create records its intent in the service's database before the first Lifecare write, keyed by municipality,
   `X-Reference` and operation. A retry with the same key adopts what the first attempt created, or answers 409 when
   it cannot tell. The access log cannot do this alone, since it writes a row only after Lifecare has answered with
   an id.
4. No guard against two writes running at the same time for the same object, such as two payments on one service.
   That protection belongs in Lifecare. The service does not add a lock or a duplicate check of its own.
5. The access log records each object as the 1:1 resources do now.
6. The 1:1 resources stay until no client calls them. Each one a client stops using goes into `docs/todo/` for
   removal.

The first operations, in this order:

1. **Create an actualisation**, `POST /{municipalityId}/actualisations/intake`. Input is the partyId, the date, the
   catalogue names, whether to link an existing case, and whether to resolve the caseworker. The service reads the
   open services, the users and the proposal, then creates or adopts. Output is the actualisation id, `CREATED` or
   `ADOPTED`, the linked service id and the caseworker. The PDFs stay on the attachments resource, since an upload can
   take 40 seconds and is never retried. This is first because it removes the copy in pw-drakel.
2. **Save a normberäkning**, as one create and one change operation under `/professional-web`. The input is the
   client's draft or row changes and a `finalize` flag. The service runs place-persons, amount, shared-cost and
   job-stimuli and saves, twice when the calculation is new and final.
3. **Register a payment**. The service validates against the payment proposal, checks the household, then creates.
4. **Save a decision**, create or update with the proposal's values filled in.

Not part of this: the prepare run in caremanagement reads the same two FamilyCare resources 17 times in one run. That
is fixed in caremanagement by reading once.

## Consequences

- caremanagement and pw-drakel lose most of their Lifecare code. A Lifecare change that breaks an operation fails this
  service's tests.
- One implementation of the actualisation, and one place that keeps a retry from creating a second one.
- The service gets state of its own besides the access log: an intent table for creates. It needs a Flyway migration
  and tests for the retry paths.
- caremanagement's duplicate check on payments has no counterpart here. Two registrations at once on one service give
  two payments unless Lifecare refuses the second.
- An operation makes up to a dozen Lifecare calls in one request, each with the 90-second read timeout. A client's
  timeout must be longer than the slowest operation, or the client retries an operation that is still running.
- The operations are shaped by financial assistance today. Keeping the catalogue names and amounts as input, and no
  financial assistance rule inside the service, is what lets elderly care use them later.
- Until the clients have moved, both the 1:1 resources and the operations exist and need to be kept in step.
- Which calling account may use which namespace and catalogue is not decided here. Access by WSO2 account is later
  work.

