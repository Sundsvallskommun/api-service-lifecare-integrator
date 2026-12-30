# Lifecare ProfessionalWeb

The internal api2 surface that Lifecare's own web client uses, reached for api-service-caremanagement. The 1:1
resources pass the answers on as Lifecare's JSON, not interpreted. The normberäkning, payment, decision, job stimulus,
reminder and record operations read and write it through typed models. The access log reads the ids it needs out of them, see
[architecture.md](../architecture.md).

## Used by

The api2 resources under `/professional-web/`, and the normberäkning, payment, decision, job stimulus, reminder and record operations under `/family-care/`. See
[architecture.md](../architecture.md).

## Calls

One Feign client, `ProfessionalWebClient`, with one method per api2 operation that has its own resource, and the two
`RenderPdf` calls a print needs. Its configuration is `ProfessionalWebApi2Configuration`: OkHttp pinned to HTTP/1.1,
redirects not followed, the session added by a request interceptor and checked by a response interceptor, and a
retryer that bootstraps, then signs in again, then answers 502. `ProfessionalWebService` calls it through
`ProfessionalWebIntegration`, which holds what api2 expects: the businessType codes, the fixed parameters Lifecare's
web app sends, the print queries, and the person a household is asked for.

There is no spec. The client is written by hand, not generated.

## Authentication

A signed-in session of an integration account, not an API key. `idp-method` picks the way in: `saml` goes through
MobilityGuard, `TSS` through Lifecare's own login page. One session is shared by the
whole process and kept in memory. When two-factor sign-in is enabled, the service answers MobilityGuard's one-time code step with
a code it computes from a configured TOTP secret
([ADR 0006](../adr/0006-professionalweb-totp-computed-by-the-service.md)). See `integration.lifecare-professionalweb`
under Configuration in `README.md`.

## Code and configuration

- Code, under `src/main/java/se/sundsvall/lifecareintegrator/integration/professionalweb/`:
  - the package itself: `ProfessionalWebClient`, `ProfessionalWebIntegration` and the print's parameter form;
  - `model/`: the typed models of Lifecare's JSON the normberäkning, payment, decision, job stimulus, reminder and record operations use, as records;
  - `configuration/`: the client's Feign configuration (encoder, decoder, interceptors, retryer, error decoder) and
    the properties;
  - `session/`: sign-in and its one-time code (`TotpGenerator`), the session and its cookies, keep-alive, the health
    indicator, and the HTTP client sign-in uses, OkHttp pinned to HTTP/1.1 like the Feign client;
- Configuration: `integration.lifecare-professionalweb` in `application.yml`. Leaving `url` unset makes every api2 client
  call answer 502.

A new api2 operation is added in five steps:

1. A method on `ProfessionalWebClient`, with the full path including `/WESE.FC.ProfessionalWeb`, named after the
   operation and its area, such as `getReminderProposalForService`.
2. A method on `ProfessionalWebIntegration` that takes the domain's ids and fills in the api2 parameters, such as the
   businessType.
3. A method on `ProfessionalWebService` with the checks the resource needs, such as a body that must be a JSON object
   or an id in the body that must match the path.
4. A resource that returns Lifecare's bytes, under a REST path named after the domain object rather than api2's name,
   and the OpenAPI baseline.
5. An integration test for the endpoint, appended to `ProfessionalWebIT`.

Prints return Lifecare's own PDF. Rendering with templating stays outside this service.

## Behaviour worth knowing

- Session lifecycle (sign-in, bootstrap, keep-alive, replacement): `session/ProfessionalWebSession`.
- When an answer says a session is needed, the call is retried after a bootstrap, then after a fresh sign-in, and
  otherwise answered with 502, in `ProfessionalWebSessionRetryer`. An HTML answer counts as a lost session only on a read (GET) with a success status, and
  never when it is a print's parameter questions. HTML answers are read into memory for that check, in
  `ProfessionalWebHtmlBufferingClient`.
- A write (POST, PUT, DELETE) is sent again only when Lifecare refuses it for a missing session: 360, 401 or a redirect
  to the identity portal. A successful HTML answer to a write, other than a print's parameter questions, answers 502
  without a retry, in `ProfessionalWebSessionResponseInterceptor`. This matters most for `Payment/Create`, which moves
  money.
- Feign sends a query parameter with an empty value as its bare name. `ProfessionalWebEmptyQueryValueClient` puts the
  `=` back, so Lifecare gets `amountType=` as its web app sends it.
- The prints are under `api/RenderPdf/`, the path Lifecare's web app opens in the test environment, which answers
  404 for `RenderPdf/` without `api/`. A decision print names the decision by `businessType=4&businessId=`; asked
  for by `decisionId=` it answers 500. A document print takes `documentId=` and a calculation print `objectId=`.
- Some print templates ask parameter questions before they render. `ProfessionalWebIntegration` answers them with
  Lifecare's defaults (`ProfessionalWebParameterForm`) and posts the form back to the same path and query. The request
  interceptor sends a form the way a browser does: navigation headers and the print's own address as Referer, also when
  the form is sent again after a session renewal. A form sent again after a new sign-in carries the new
  `X-LEGACY-TOKEN` in its field as well as in the header, since the one read off the page belonged to the lost session.
  Asked again, or answered with something that is not a PDF, the print answers 502.
- The Feign client sends a body of bytes as it is given and answers bytes as they came, with `ProfessionalWebEncoder`
  and `ProfessionalWebDecoder` set in `ProfessionalWebApi2Configuration`. dept44's encoder would post a print's form
  as an empty body. A client method that takes or returns a typed model has it written or read as JSON by the same
  encoder and decoder, with a mapper that ignores fields no model types, keeps a decimal as Lifecare spells it,
  without exponent, and writes a model's typed fields in alphabetical order. An answer without a body, or with JSON `null`, reads as nothing, an empty list or `false`.
- The Feign client turns a refusal into a problem, in `ProfessionalWebErrorDecoder`. Its circuit breaker `lifecare-professionalweb` counts Lifecare's 5xx, a Lifecare
  that cannot be reached, a session it will not give and an answer the decoder cannot read as its typed model, but no 4xx, also not the ones answered with 502:

  |   Lifecare    |                      Answer                      |
  |---------------|--------------------------------------------------|
  | 400           | 400                                              |
  | 403           | 403                                              |
  | 404           | 404                                              |
  | 461           | 422                                              |
  | anything else | 502, with Lifecare's status in front of its text |

  Every answer carries Lifecare's own text as its detail, for 500 including the id Lifecare's support asks for. The
  text comes from `exceptionMessage`, `ExceptionMessage`, `message` or `Message`, in that order. Without one the detail
  is a standard text.

- Creating and changing a normberäkning, in `service/normcalculation/`, sends what Lifecare's web app sends. Lifecare drops what it
  does not recognise without an error, so the details matter:

  - `CalculationBodyBuilder` builds the Create and Update bodies field for field as the web app does: its Knockout
    subscription fields, `deviationDays` as a string, the fields it leaves out, and the PascalCase fields at the end.
  - The models keep every field they do not type in `other`, as for a payment below, since `Calculation/Create` and
    `Update` take the whole object. A field Lifecare leaves out is sent without it, and one it answers as null as
    null. The days, the norm row's name, `isBonusChild` and the notes stay in `other`, since Lifecare answers each
    in more than one shape.
  - `GetJobStimuliForCalculation` gets the service's jobbstimulans periods back as `GetJobStimulusForService`
    answered them.
  - The proposal's own rows are reset to 0, and rows of the same type are added together with their notes joined, each once. A
    type Lifecare no longer offers (`isActive` false) counts as one it lacks. A
    note longer than 80 characters makes Lifecare refuse the calculation, so notes are cut to 80. A change refuses a
    longer note with 400.
  - Members are matched to the proposal's on the last ten letters and digits of the personnummer.
  - A member's days come from the latest earlier calculation on the service when they fit the new period, unless the
    request gives them.
  - On an income type with jobbstimulans, the entered amount is the gross and the counted amount is
    `round(gross × (100 − percent)) / 100`. This applies only when Lifecare marks the applicant, or on the
    co-applicant's amount the co-applicant, as having jobbstimulans in the period.
  - Lifecare sets final only on a saved calculation, so a final one is created and then saved again with
    `isFinalized`, the way a change is saved.
  - A change starts from `GetCalculationForEdit`. The incomes are put back to their gross first, so jobbstimulans is
    counted again from what was entered and not taken twice.
  - Lifecare has no row ids. An income is named by its type id, an expense by `E` or `S`, its type id and its
    occurrence when the type repeats (`E-3-2`), and a member by its `personKey`, or `new-` and its place when it
    has none. A removed row is set to 0, which Lifecare drops on save.
  - A member keeps a norm row it already has. On a new norm every member takes the row `PlacePersons` gives it.
  - `GetAmount` counts a member's amount again only when its days or norm row changed on the same norm.
  - When the norm, the household size or the members counted change, `GetSharedCost` counts the shared costs for
    the size, and the members' share is `round(amount × members / size)`. A norm with no shared row for the size
    leaves them as they were.
  - A change to a household's own size is saved for its coming calculations too (`saveHouseholdSize`).
  - `GetCalculationForEdit` answers `calculationSummary` as null. Its sums stand on the calculation itself (`sumInk`,
    `sumUtg`, `sumSpec`, `commonHouseholdCost`), and the view of a calculation to change carries those.
  - Calculation/Create is never sent again. When Lifecare does not confirm it, the service answers 502 and says to
    check Lifecare first. An open circuit breaker sends nothing, so it answers 503 as for any other call.
- Registering a payment, in `service/payment/`, makes the calls Lifecare's web app makes:
  1. `Payment/GetPaymentForCreate`, a fresh proposal every time, since its balance changes with each payment.
  2. The proposal's `payment` filled from the request in `PaymentBodyBuilder`. What the proposal does not offer
     answers 422 before anything is sent: a payment method not in use, a month Lifecare takes no payments for, no
     posting row, a purpose the posting rows lack, or none given among several, no balance or more than one, a balance
     that does not cover the amount, an amount above `maxAmountForPayment` unless Lifecare only notifies about it, and
     a payee that is not active or is paid with another payment method. The address payee without the recipient's
     name answers 422 too.
  3. `Household/HasHouseholdThisDate/` for the proposal's `payment.susPersonId` on the body's `payDate`. Without a
     household it answers 422. A proposal without the person, or a body without a `payDate`, answers 502 before
     it is asked.
  4. `Payment/GetLatestPayments`. A payment that is not cancelled with the same amount, `concernedMonth`, `payDate`
     and account digits answers 409 with its id.
  5. `Payment/Create`, never sent again. When Lifecare does not confirm it, or answers without a `paymentId`, the
     service answers 502 and says to check the service's payments in Lifecare first. It does not look itself.

  The body is the proposal's `payment` as the web app sends it:

  - The payee's `clearing`, `accountNumber`, `name` and address are copied flat into it. The request's recipient
    takes the place of the name and address fields it gives.
  - Payee `2147483646` is Lifecare's address payee. It pays to an address rather than an account, is offered
    whether active or not, and needs the recipient's name.
  - Every posting row goes back, the amount on the chosen purpose and 0 on the others. The balance goes back as
    `balance` with its `ownerId` as `id` and as `balanceId`.
  - Each payment person gets `personIdAndName`: `personIdFormatted`, one space, then `name`.
  - `billingNumber` stays JSON null without an invoice number; `localNumber` and the seven `messageRow` fields are
    empty strings. `ocrCheck` is false, `aktualiseringId` is taken out, and `creditAccount` and `simpleAccount`
    are added as empty strings.
  - An amount is written plain: `100`, not `1E+2` or `100.00`.
  - The models type only the fields the service reads or sets. The objects sent back keep every other field in
    `other`, with the value Lifecare sent, since `Payment/Create` takes the whole object. The body builders make new
    records rather than change the ones read. Jackson reads the untyped fields of a record last first, so they are
    written back after the typed fields in reverse order.
- Saving a decision, in `service/decision/`, makes the calls Lifecare's web app makes:
  1. `Decision/GetProposalForService` for the service, always with `proposalId=0`: without it Lifecare answers 404.
     A new decision made from a normberäkning asks with
     `amountType=TotalSum` and its `calculationId`, as Lifecare's calculation view does, and otherwise with
     `amountType=` and `calculationId=0`. A change first reads the decision with `Decision/GetDecision`, then asks
     without a normberäkning for the decision's `serviceId`. Only the proposal's decision types and decision makers
     are used then.
  2. The proposal's `decision`, or the saved decision, filled from the request in `DecisionBodyBuilder`. What cannot
     be decided safely answers 422 before anything is sent: a decision type not active on the service, write
     protection without a message with text, a co-applicant without a `personId`, a co-applicant without a reason
     when the decision gives one, a decision maker the proposal's `decisionMakers` lacks, and a period the decision
     type requires (`requiresFromDate`, `requiresToDate`) but the request leaves out. A change also refuses a
     decision with `lockedMessage` set and a new decision type.
  3. `Decision/Create`, never sent again, or `Decision/Update`. When Lifecare does not confirm a create, or answers
     without a `decisionId` above 0, the service answers 502 and says to check the service's decisions in Lifecare
     first. It does not look itself. An update Lifecare does not confirm answers 502 too, and can be sent again.
     Both answer 200 with the saved decision. Lifecare sets the reason's name from `reasonCode`, so the name the
     saved decision carries is sent back unchanged.

  The body is the decision as the web app sends it:

  - The decision maker is the caller's user from `X-Sent-By`, or `test-decision-maker` when that is set, matched
    against the `id` of the proposal's `decisionMakers` whatever its case. It is never the integration account.
    `decisionMaker` and `decisionMakerTitle` come from the match. `decisionMakerName` is written only when the
    decision already has one as text, which a saved decision does and a blank one does not.
  - A saved decision carries its category in the integer `decisionType` and the decision type itself in `type`.
    Lifecare sets the category from `decisionCode` when it saves, so a create sends the blank proposal's
    `decisionType` 0 and an avslag is saved with 10.
    The proposal's `decisionTypes` carry the category in `type`. An update sends `type` back with an empty
    `reasons` list.
  - Each person is marked `included`, gets `receivedDateIsInvalid` false and `isValid` true, and loses
    `notificationType`. Its `personIdAndName` is `personIdFormatted`, a comma and a space, then `name`. The
    payment's separator is one space.
  - `coApplicant` is the co-applicant's `personId`, or `NOONE` without one. A reason code the request leaves out
    is an empty string, and so is `reasonCodeCoApplicant` without a co-applicant.
  - `lockedMessage` is only ever set to true, on write protection. Lifecare's lock is one way. A locked message can
    be revised but never written again, so the service refuses to change such a decision.
  - Without a period `fromDate` and `toDate` are empty strings. `date` keeps the proposal's unless the request
    gives one. The amount is written plain, 0 when the request has none.
  - `aktualiseringId`, `whereDidChildGoType` and `guardianType` are taken out, and `sharedCustody` too on a new
    decision. Every other field goes back as Lifecare sent it, since `Decision/Create` and `Decision/Update` take
    the whole object.
- Adding a job stimulus (jobbstimulans) period, in `service/jobstimulus/`, makes the calls Lifecare's web app makes:
  1. `Calculation/GetJobStimulusForService` for the service. Without an applicant it answers 422.
  2. `Calculation/GetJobStimulusToDate` with the period's start, unless the request gives an end. Lifecare answers a
     bare JSON string. An empty answer is 502.
  3. `Calculation/SaveJobStimulus`, built in `JobStimulusBodyBuilder`. A save answered without the periods answers 502
     and says to read them before adding the period again.

  What Lifecare's save does, and the body the web app sends for it:

  - It replaces both persons' whole sets of periods, so every period Lifecare holds goes back in its order, the
    co-applicant's too. Lifecare has no call that removes a period: the web app saves the set without it.
  - Each period sent back is copied whole with `isValid` true and `minDate`, the end of the person's period before
    it, or the number 0 for the first. The new period goes last among the applicant's with only `personId`,
    `personIdFormatted`, `fromDate`, `toDate` and `markedForRemoval` false.
  - Without a co-applicant the web app sends an empty one: `personId`, `personIdFormatted` and `name` as empty
    strings and no periods.
  - Lifecare gives every saved period a new `jobStimulusId`, so the answer carries the ids to use from now on. A
    period without an end has `toDate` as an empty string.
- Creating and changing a reminder (bevakning), in `service/reminder/`, makes the calls Lifecare's web app makes:
  1. A create reads `Reminders/GetProposalForService`. Its `reminderForAdd` is the blank reminder the web app fills in.
  2. The reminder is put on the service itself. In `reminderTypeObjects` the object type whose `id` is the blank's
     `mainObjectType` must be named `IFO.Insats`, its association whose `key` is the blank's `mainObjectId` must have
     an active reminder type named `Manuell bevakning insats`, and that association's `caseworkerId` is who the
     reminder is for, named as `options.reminderCaseworkers` names them, or by the id when it is not there. Lifecare
     matches these by its Swedish names; when one is missing the create answers 422.
  3. The priority and status must be active codes in the proposal's `options`, or the call answers 422.
  4. Lifecare wants the person's `personId` and `personName` on a new reminder, and the proposal has them empty. The
     personnummer comes from [Party](party.md) by the request's partyId, and the name from FamilyCare `Persons`,
     sent as FamilyCare gives it: "Efternamn, Förnamn", the way Lifecare's own lists name a person.
  5. `Reminders/CreateReminder/`, built in `ReminderBodyBuilder`, takes the blank with the object, person,
     caseworker, date, codes, type and text set and every other field as Lifecare sent it. The new `objectId` is a
     number, as the web app sends it. Lifecare answers 204 without the new reminder's id and without a `Location`, so
     the service's reminders are listed before and after the create, and the one reminder that is new gives the id.
  6. A service's reminders are listed with `Reminders/ListRemindersByServiceIdAndCaseworkerIds/`, a POST of
     `{"Id": <serviceId>, "CaseworkerIds": []}`. The web app sends the service's caseworker; an empty list gives every
     caseworker's reminders. A change or removal first lists the service's reminders and answers 404 for one not among
     them. A change reads
     the reminder with `Reminders/GetReminderEditComposite` and sends it back whole to `Reminders/UpdateReminder/` with
     the date, codes, their texts and the text set. The web app adds `flowable` true, `isRecurring` false,
     `recurringDays` 0 and `coCaseworkerId` empty, each taken from the reminder when it carries it, and
     `isDateDirty`, whether the date changed. Only a changed date has to be today or later, so an overdue reminder
     can still be marked done.
- Reading and writing a person's journal notes and documents, in `service/record/`, makes the calls Lifecare's web app
  makes:
  1. `Document/GetDocumentsListForClient/` for the personnummer from [Party](party.md). It lists every record the
     person has, in every area. A row is kept when its `ownerTypeText`, the name of the type of what it is written
     under, starts with one of the areas the caller names, such as `EK` in "EK Ekonomiskt bistånd", whatever its
     letter case. A row without an owner type is left out, so a mistake hides a row rather than showing another
     area's.
  2. A row whose `documentType_Name` is `JournalNote` is a journal note, and a row of any other kind (`Regular`,
     `Form`, `Pdf`) is a document, whatever its `typeCode`. The `typeCode` is the code of the row's note type or
     document type, and those codes differ between environments: on Lifecare test a service's document types are 1, 2
     and 135, and a document created with code 2 lists with `typeCode` 2.
  3. The contents are read one row at a time with `GetJournalNoteWithContent/` or `GetDocumentWithContent/` and
     `hideRevisions=true&inEdit=false`, to show, so a bulk read does not look like the records were opened for
     editing. `Form` and `Pdf` rows have no written content and are not read. A read that fails goes to the
     application log with only its exception's class, and its content is left out.
  4. Reading or changing one record first finds it among the person's rows of that kind in the areas, then reads it
     with `hideRevisions=false&inEdit=true`, to edit. Its time is `occurenceTime` when it has one: a journal note
     keeps the time it is about there and the time it was written in `time`, a document has only `time`. It can be changed unless `protected` or `locked` is true or
     `lockedSignature` or `lockedDate` has text. The record read carries no `serviceId`, so a read or change, a content
     read and a `Pdf` row's file are logged with the person's partyId and under the service the row is written
     under: `ownerId` when `owner_Name` is `Service`, and none when it is an `Application` or `Investigation`.
  5. A change sends the record back whole to `UpdateJournalNote/` or `UpdateDocument/` with `content`, the
     `occurenceDate` when given, and a time written to both `time` and `occurenceTime`, which Lifecare carries side
     by side. `protected` is only ever set to true, so write protection is never taken off.
  6. A new record starts from `GetNoteProposalForService` or `GetDocumentProposalForService`. Its type must be active
     and, for a document, not a form (`isForm`). The blank `documentJournalNote` or `document` goes to
     `CreateJournalNote/` or `CreateDocument/` with `content`, `title` (the request's, else the type's name),
     `noteTypeCode` or `documentTypeCode`, and `protected` (the request's, else the type's `writeProtectAuto`). A
     note takes the request's `occurenceDate` and `occurenceTime`; a document its `occurenceDate`, and only when its
     type `canChangeOccurenceDate`. Lifecare answers a row of the list, whose `id` is the new record's id.
  7. The models keep the fields they do not type in `other`, since Lifecare's create and update take the whole
     object. `time` and `locked`, which a blank lacks, are sent only when the record carries them.
  8. The file of a `Pdf` row, such as an application's attached file, comes from `api2/Document/GetPdf/{id}`, the
     call Lifecare's web app shows a stored file with. It answers the PDF as stored, without a file name. It answers
     500 for an id that is not a `Pdf` row, a `Regular` row's included, so the id is first found among the
     person's `Pdf` rows in the areas. `Pdf` rows are numbered apart from the other rows, so a `Pdf` row and a
     `Regular` row may share an id, and the file is logged as an `ATTACHMENT`, not a `DOCUMENT`.
- Request and response bodies are never logged.

