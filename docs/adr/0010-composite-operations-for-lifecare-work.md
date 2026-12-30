# 0010 The service offers Lifecare operations, not only Lifecare calls

**Status:** accepted, 2026-12-18, amended 2026-12-28 for the payment's duplicate check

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
missing, and which time zone gives the intake date.

What this costs:

- Lifecare's api2 is undocumented and unversioned. caremanagement reads its JSON by field name (`calculationId`,
  `susPersonId`, `isFinalized`, `documentType_Name` and more). A Lifecare release that renames a field fails in
  caremanagement in production, not in this service's tests.
- The same Lifecare knowledge is written twice, and the copies drift.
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

Rules for every operation:

1. Typed request and response models in `api/model`. No `JsonNode` reaches a client.
2. A refusal is 422 with a detail of the service's own that the OpenAPI contract describes, as
   [0009](0009-own-detail-for-a-missing-person.md) does for a missing person. Lifecare's wording never becomes the
   contract.
3. No guards against unlikely cases, such as two payments on one service at the same time, or a create Lifecare saved
   whose answer was lost and which the client then retries. Such protection belongs in Lifecare. The service adds no
   lock or retry detection, does not look in Lifecare afterwards whether a create it could not confirm went through,
   and handles a case like this if it turns up in practice. The one exception is the payment's duplicate check below,
   since a payment registered twice pays twice.
4. The access log records each object as the 1:1 resources do now.
5. The 1:1 resources stay until no client calls them. Each one a client stops using goes into `docs/todo/` for
   removal.

The first operations, in this order:

1. **Create an actualisation**, `POST /{municipalityId}/actualisations/intake`. Input is the partyId, the date, the
   catalogue names and whether to link an existing case. The service reads the proposal, then the open services and
   the users for the caseworker, then creates. Output is the actualisation id, the linked service or investigation id,
   and the caseworker. The PDFs stay on the attachments resource, since an upload can
   take 40 seconds and is never retried. This is first because it removes the copy in pw-drakel.
2. **Save a normberäkning**, as a create operation under `/family-care`
   ([0011](0011-resources-by-lifecare-business.md)). The input is the client's draft and a `finalize` flag. The
   service runs place-persons, amount and job-stimuli and saves, twice when the calculation is final. A saved
   calculation is read with what a change may name and changed one row at a time, since the Drakel web app's
   normberäkning tab works that way.
3. **Register a payment**, `POST /{municipalityId}/family-care/services/{serviceId}/payments`. The client sends
   Lifecare's own ids for the payee and the payment method. The service validates against the payment proposal,
   checks the household, refuses a standing payment with the same amount, month, payment date and account with 409,
   then creates. What the payment form offers and the service's payments are read as operations too, and Lifecare's
   JSON for all three is read and written through typed models.
4. **Save a decision**, `POST /{municipalityId}/family-care/services/{serviceId}/decisions` and
   `PUT /{municipalityId}/family-care/decisions/{decisionId}`. The client sends the decision type's code and the
   caseworker's choices, and for a new decision the normberäkning it is made from, if any. The service fills in
   Lifecare's proposal or the saved decision, names the caller's user as decision maker, and creates or updates. The
   decision types, a type's reasons and a saved decision are read as operations too, through typed models. Which
   categories a client may save, and what outcome each stands for, stay with the client.

Not part of this: the prepare run in caremanagement reads the same two FamilyCare resources 17 times in one run. That
is fixed in caremanagement by reading once.

## Consequences

- caremanagement and pw-drakel lose most of their Lifecare code. A Lifecare change that breaks an operation fails this
  service's tests.
- One implementation of the actualisation instead of two.
- The service gets no state of its own besides the access log, and no migration.
- caremanagement's duplicate check on payments moves here. Its adoption of an earlier actualisation attempt has no
  counterpart here and is left to Lifecare.
- An operation makes up to a dozen Lifecare calls in one request, each with its own read timeout (30 seconds by
  default). A client's timeout must be longer than the slowest operation.
- The operations are shaped by financial assistance today. Keeping the catalogue names and amounts as input, and no
  financial assistance rule inside the service, is what lets elderly care use them later.
- Until the clients have moved, both the 1:1 resources and the operations exist and need to be kept in step.
- Which calling account may use which namespace and catalogue is not decided here. Access by WSO2 account is later
  work.

