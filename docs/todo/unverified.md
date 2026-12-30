# Unverified

What the code assumes about Lifecare but has only been checked against hand-written test answers.

## One document id for FamilyCare and ProfessionalWeb

`GET /documents/{documentId}/content` (FamilyCare, an id written as text) and the ProfessionalWeb document and journal
note resources and the FamilyCare record operations (`documentId`, a number) log under the same `FAMILY_CARE DOCUMENT` key, on the assumption that both
name the same Lifecare document. If they do not, reads of two different documents end up under one key.

On Lifecare test, FamilyCare `Documents` answers no documents for a person whom ProfessionalWeb lists with eight
documents and ten journal notes, from 2020 to 2027, so no id could be compared there. FamilyCare answers the same
person's actualisations, calculations and decisions. A file attached to an actualisation through FamilyCare
(`POST /actualisations/{actualisationId}/attachments`) is listed by ProfessionalWeb as a `Pdf` row and is not
listed by FamilyCare `Documents` either. ProfessionalWeb's own ids are not one series
either: its `Pdf` rows are numbered 18 to 39, its `Regular` and `JournalNote` rows 148 to 584, so a `Pdf` row and
a `Regular` row may share an id. The file of a `Pdf` row is logged as `ATTACHMENT`, but opening the row itself
through `GET /family-care/persons/{partyId}/documents/{id}` still logs it as `DOCUMENT`.

Code: `AccessedObjectMapper.toDocumentObject`, `ProfessionalWebService`, `FamilyCareRecordService`. Done when a document has been looked up
through both and the ids compared.

## The service in a ProfessionalWeb calculation update

`PUT /professional-web/calculations/{calculationId}` logs the `serviceId` at the top of the body. The edit answer it
is built from nests the calculation under `calculation`, so a real body may do the same, and the update is then logged
without a service. The body seen is hand-written.

Code: `ProfessionalWebService.updateCalculation`. Done when a real body has been read and the log takes the service
from where it is.

## The open months and the balance of a payment

`POST /family-care/services/{serviceId}/payments` refuses a month that is not in `GetPaymentForCreate`'s
`paymentConcernMonths`, and sends the balance back with its `ownerId` as `id` and as `balanceId`. The one real
answer read came from a test service with no open months and no household on the day it was read, and its balance had
no `id` and its `payment.balanceId` was 0. Whether a service open for payment lists its months there, and which
balance id Lifecare wants, is not known.

Code: `PaymentBodyBuilder`. Done when a payment saved from Lifecare's web app has been recorded, shows the months
offered and the balance it sends, and the builder sends the same.

## The call that lists a service's reminders in production

The reminders are listed with `Reminders/ListRemindersByServiceIdAndCaseworkerIds/`, the call Lifecare's web app
makes in the test environment. A recording of the web app in production in August 2026 showed
`Reminders/ListRemindersByServiceId?id=` instead, which the test environment answers 404. Whether production has the
new call is not known.

Code: `ProfessionalWebClient.readRemindersByServiceId`. Done when the call has been seen to answer in production.

## The prints in production

The prints call `api/RenderPdf/`, and a decision print names the decision by `businessType=4&businessId=`, as
Lifecare's web app does in the test environment in December 2026. The test environment answers 404 for `RenderPdf/`
without `api/` and 500 for a decision print by `decisionId=`. Whether production takes the same path and parameters is
not known.

Code: `ProfessionalWebClient.renderPrint`, `ProfessionalWebIntegration.getDecisionPdf`. Done when a print has been seen
to answer in production.
