# Unverified

What the code assumes about Lifecare but has only been checked against hand-written test answers.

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
