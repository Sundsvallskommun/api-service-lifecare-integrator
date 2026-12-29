# Unverified

What the code assumes about Lifecare but has only been checked against hand-written test answers.

## The service of a ProfessionalWeb decision

`GET /professional-web/decisions/{decisionId}` logs the decision without a service id, since the only answer seen is
a hand-written one without it. Lifecare's real answer may carry the service, as the decision proposal does in
`decision.serviceId`.

Code: `ProfessionalWebService.getDecision`. Done when a real answer has been read and the log takes the service from
it, or the answer is known not to carry one.

## The answer of a reminder create

`POST /family-care/services/{serviceId}/reminders` answers with the `reminderId` of `Reminders/CreateReminder/`'s
answer, and 201 without an id when there is none. The only answer seen is hand-written; Lifecare's real one may be
empty, and then no create answers an id.

Code: `FamilyCareReminderService.createReminder`. Done when a real answer has been read and the operation takes the
id from where it is, or reads it some other way.

## The name FamilyCare gives a person

`POST /family-care/services/{serviceId}/reminders` sends Lifecare the person's name as FamilyCare `Persons` gives
it, on the assumption that it is "Efternamn, Förnamn", as Lifecare's own lists name a person. The answers seen are
hand-written.

Code: `FamilyCareReminderService.createReminder`. Done when a real `Persons` answer has been read and the name is
sent in Lifecare's format.

## One document id for FamilyCare and ProfessionalWeb

`GET /documents/{documentId}/content` (FamilyCare, an id written as text) and the ProfessionalWeb document and journal
note resources and the FamilyCare record operations (`documentId`, a number) log under the same `FAMILY_CARE DOCUMENT` key, on the assumption that both
name the same Lifecare document. If they do not, reads of two different documents end up under one key.

Code: `AccessedObjectMapper.toDocumentObject`, `ProfessionalWebService`, `FamilyCareRecordService`. Done when a document has been looked up
through both and the ids compared.

## The service of a ProfessionalWeb journal note, document or calculation

`GET /professional-web/journal-notes/{id}` and `GET …/documents/{id}`, with their `/edit` variants, and
`GET …/calculations/{calculationId}` log without a service id. The answers seen are hand-written, and only the
proposals are known to carry `serviceId`. The edit answer of a calculation is known not to carry it. The FamilyCare
record reads log without one too, and a record change logs the service only when the record read to edit carries
`serviceId`.

Code: `ProfessionalWebService`, `FamilyCareRecordService`. Done when real answers have been read and the log takes
the service from them, or they are known not to carry one.

## A person's record list and a record read with its content

`Document/GetDocumentsListForClient/`, `GetJournalNoteWithContent/` and `GetDocumentWithContent/` have not been
captured. A row of the list is assumed to look like the captured answer of `CreateJournalNote/`, and a record read
with its content like the proposal's captured blank note, with `time`, `locked`, `lockedSignature` and `lockedDate`
as caremanagement reads them. A row whose owner type does not start with its area is left out of every record
operation.

Code: `LifecareListedRecord`, `LifecareRecord`, `RecordViewMapper`. Done when real answers have been read and the
models match them.

## The service in a ProfessionalWeb calculation update

`PUT /professional-web/calculations/{calculationId}` logs the `serviceId` at the top of the body. The edit answer it
is built from nests the calculation under `calculation`, so a real body may do the same, and the update is then logged
without a service. The body seen is hand-written.

Code: `ProfessionalWebService.updateCalculation`. Done when a real body has been read and the log takes the service
from where it is.

## The category of a new FamilyCare decision

`POST /family-care/services/{serviceId}/decisions` sends the `decisionType` of Lifecare's blank decision proposal (0,
bifall) as the decision's category, not the category of the chosen decision type (`type`, 10 for avslag).
caremanagement does the same. Whether Lifecare takes the category from `decisionCode` instead is not known.

Code: `DecisionBodyBuilder.fill`. Done when an avslag saved from Lifecare's web app has been recorded, shows which
category it sends, and the builder sends the same.
