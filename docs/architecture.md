# Architecture

Lifecare Integrator exposes Lifecare (TietoEvry's care management system) to the Sundsvall microservice landscape. It
reads from and writes to two Lifecare APIs, elderly care (EC) and family care (FC), and passes calls through to
Lifecare's internal ProfessionalWeb surface.

TODO: list the services that call this one. The only one known is api-service-caremanagement, which calls the
dedicated ProfessionalWeb resources.

## Layers

|    Layer    |    Package    |                                                                                                                                                                        Role                                                                                                                                                                         |
|-------------|---------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| API         | `api`         | REST resources and the public model. Everything is scoped by `{municipalityId}`                                                                                                                                                                                                                                                                     |
| Service     | `service`     | `DecisionService` merges decisions across sources. `FamilyCareService` handles all other FC operations. `ProfessionalWebService` backs every ProfessionalWeb resource. It checks bodies and ids before it calls Lifecare through `ProfessionalWebIntegration`. `AccessLogService` writes and reads the access log. Mappers live in `service/mapper` |
| Integration | `integration` | One package per external system, see [integrations/](integrations/). `integration/db` holds the access log table, created by Flyway in the service's own MariaDB                                                                                                                                                                                    |

## Cross-cutting rules

- **Every call names the calling system and the user.** `CallerInterceptor` refuses a call to the service's own
  resources with 401 unless `Authorization` holds a JWT with a `sub`, and with 400 unless `X-Sent-By` holds
  `<value>; type=<type>`, before Lifecare is called. The gateway signs the JWT, so its signature is not checked.
  Actuator and the API documentation need neither, see [adr/0008](adr/0008-access-log-for-lifecare-objects.md).
  `X-Reference`, when sent, is the client's own reference for the call, at most 255 characters.
- **Lifecare accesses are logged.** After Lifecare has answered, `AccessLogService` writes one row per object the
  answer gives out or the call changes, with the calling system, the user and the reference, see
  [adr/0008](adr/0008-access-log-for-lifecare-objects.md).
  - `AccessedObjectMapper` decides what each FamilyCare and ElderlyCare answer logs. `ProfessionalWebObjectMapper`
    reads the ids out of Lifecare's JSON for the ProfessionalWeb resources.
  - An object given out twice in one answer is logged once. A person embedded in an answer is logged only when the
    answer names them by partyId. An object Lifecare gives no id is not logged, and the gap goes to the application
    log.
  - A read whose rows cannot be written answers 503 and gives nothing out. A write whose row cannot be written
    stands, and the failure goes to the application log.
  - `GET /documents`, `GET /professional-web/persons/{partyId}/documents` (summaries), `GET /users`, the job
    stimulus end date, the decision code reasons and the calculation helpers log nothing.
  - The log is read through `/access-log`, which is not logged itself.
- **Persons are identified by partyId.** A person named in our path or query is named by partyId, and the service resolves partyId → personnummer through
  [Party](integrations/party.md) before it calls Lifecare. Outside ProfessionalWeb, the personnummer never appears in
  the public API.
- **One failing source does not fail the decision list.** The other sources' decisions are returned, and the failing
  source is reported as `UNAVAILABLE`. See `DecisionService`.
- **A decision belonging to another person is reported as not found**, never as forbidden, since a forbidden answer
  would confirm that the id exists. See `DecisionService`.
- **Lifecare's error messages are kept.** Lifecare answers in ASP.NET's `{"Message": "…"}`, not RFC 9457.
  `LifecareErrorDecoder` carries the message on as the problem's `detail`, and `ProfessionalWebErrorDecoder` does the
  same for ProfessionalWeb, see [adr/0007](adr/0007-aspectj-for-the-circuit-breakers.md).
- **A list in a mapped response is never null.** A missing list from Lifecare becomes `[]`, see
  [adr/0001](adr/0001-empty-lists-instead-of-null.md). ProfessionalWeb answers are not mapped and keep Lifecare's
  `null`.
- **The ProfessionalWeb resources pass JSON through untouched in both directions.** Lifecare's answer is returned as
  it came, and a client's body is sent to Lifecare as it came, personnummer included. They map Lifecare's refusals to
  problems, see [ProfessionalWeb](integrations/lifecare-professionalweb.md).
- **ProfessionalWeb traffic is never written to the HTTP log.** It carries personnummer and free text in both directions, so its paths
  are excluded from logbook in `application.yml`.

## Endpoints and their sources

All paths are under `/{municipalityId}`.

|                                   Endpoint                                   |                                                                                      Lifecare call                                                                                       |
|------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `GET /decisions`                                                             | EC `sol_decisions` and `lss_decisions`, FC `Decisions`, merged. Caseworker names from [Employee](integrations/employee.md)                                                               |
| `GET /decisions/{decisionId}`                                                | One source, named by the caller. FC has no by-id read, so the person's decisions are listed and filtered                                                                                 |
| `GET /person`, `GET /contacts`                                               | FC `Persons`, `Contacts`                                                                                                                                                                 |
| `GET /actualisations`, `GET /actualisations/proposal`                        | FC `Actualisations`, `Actualisations/Proposals`                                                                                                                                          |
| `POST /actualisations`, `POST /actualisations/{actualisationId}/attachments` | FC `Actualisations`, `Actualisations/{id}/Attachments`                                                                                                                                   |
| `GET /calculations`, `GET /calculations/proposal`, `POST /calculations`      | FC `Calculations`, `Calculations/Proposals`                                                                                                                                              |
| `GET /documents`, `GET /documents/{documentId}/content`                      | FC `Documents`, `DocumentContent`                                                                                                                                                        |
| `GET /executions`                                                            | FC `Executions`                                                                                                                                                                          |
| `GET /investigations`                                                        | FC `Investigations`                                                                                                                                                                      |
| `GET /payments`                                                              | FC `Payments`                                                                                                                                                                            |
| `GET /resource-allocations`                                                  | FC `ResourceAllocations`                                                                                                                                                                 |
| `GET /services`                                                              | FC `Services`                                                                                                                                                                            |
| `GET /users`                                                                 | FC `Users/GetUsers`                                                                                                                                                                      |
| `GET /access-log/objects`, `/references`, `/users`                           | The service's own `access_log` table, one key at a time, newest first. By object leaves out the references                                                                               |
| `GET /professional-web/services/{serviceId}/reminders`                       | ProfessionalWeb `api2/Reminders/ListRemindersByServiceId`                                                                                                                                |
| `GET /professional-web/services/{serviceId}/reminders/proposal`              | ProfessionalWeb `api2/Reminders/GetProposalForService`                                                                                                                                   |
| `GET /professional-web/reminders/{reminderId}`                               | ProfessionalWeb `api2/Reminders/GetReminderEditComposite`                                                                                                                                |
| `POST /professional-web/reminders`                                           | ProfessionalWeb `api2/Reminders/CreateReminder/`. The body's `serviceId`, when given, is one whole number in one spelling                                                                |
| `PUT /professional-web/reminders/{reminderId}`                               | ProfessionalWeb `api2/Reminders/UpdateReminder/`. The body's `reminderId` must match the path, and its `serviceId`, when given, is one whole number in one spelling                      |
| `DELETE /professional-web/reminders/{reminderId}`                            | ProfessionalWeb `api2/Reminders/RemoveReminder/`                                                                                                                                         |
| `GET /professional-web/services/{serviceId}/job-stimulus`                    | ProfessionalWeb `api2/Calculation/GetJobStimulusForService`                                                                                                                              |
| `GET /professional-web/job-stimulus/end-date`                                | ProfessionalWeb `api2/Calculation/GetJobStimulusToDate`                                                                                                                                  |
| `POST /professional-web/job-stimulus`                                        | ProfessionalWeb `api2/Calculation/SaveJobStimulus`, which replaces all of the person's periods. The body's `serviceId`, when given, is one whole number in one spelling                  |
| `GET /professional-web/services/{serviceId}/payments/proposal`               | ProfessionalWeb `api2/Payment/GetPaymentForCreate`                                                                                                                                       |
| `GET /professional-web/services/{serviceId}/payments/latest`                 | ProfessionalWeb `api2/Payment/GetLatestPayments`                                                                                                                                         |
| `GET /professional-web/services/{serviceId}/household`                       | ProfessionalWeb `api2/Household/HasHouseholdThisDate/`, for the `payment.susPersonId` of `GetPaymentForCreate`                                                                           |
| `POST /professional-web/services/{serviceId}/payments`                       | ProfessionalWeb `api2/Payment/Create`, not sent again unless Lifecare refuses it for a missing session                                                                                   |
| `POST /professional-web/payees`                                              | ProfessionalWeb `api2/Payee/Create`                                                                                                                                                      |
| `GET /professional-web/services/{serviceId}/decisions/proposal`              | ProfessionalWeb `api2/Decision/GetProposalForService`, `amountType=&calculationId=0` without a calculation                                                                               |
| `GET /professional-web/decision-codes/{decisionCode}/reasons`                | ProfessionalWeb `api2/Decision/GetMappedDecisionReasons`                                                                                                                                 |
| `GET /professional-web/decisions/{decisionId}`                               | ProfessionalWeb `api2/Decision/GetDecision`                                                                                                                                              |
| `POST /professional-web/services/{serviceId}/decisions`                      | ProfessionalWeb `api2/Decision/Create`                                                                                                                                                   |
| `PUT /professional-web/decisions/{decisionId}`                               | ProfessionalWeb `api2/Decision/Update`                                                                                                                                                   |
| `GET /professional-web/persons/{partyId}/documents`                          | ProfessionalWeb `api2/Document/GetDocumentsListForClient/`, with the personnummer from Party                                                                                             |
| `GET /professional-web/journal-notes/{id}`, `GET …/journal-notes/{id}/edit`  | ProfessionalWeb `api2/Document/GetJournalNoteWithContent/`, to show or to edit                                                                                                           |
| `GET /professional-web/documents/{id}`, `GET …/documents/{id}/edit`          | ProfessionalWeb `api2/Document/GetDocumentWithContent/`, to show or to edit                                                                                                              |
| `GET /professional-web/services/{serviceId}/journal-notes/proposal`          | ProfessionalWeb `api2/Document/GetNoteProposalForService`                                                                                                                                |
| `GET /professional-web/services/{serviceId}/documents/proposal`              | ProfessionalWeb `api2/Document/GetDocumentProposalForService`                                                                                                                            |
| `POST /professional-web/journal-notes`, `POST /professional-web/documents`   | ProfessionalWeb `api2/Document/CreateJournalNote/`, `api2/Document/CreateDocument/`. The body's `serviceId`, when given, is one whole number in one spelling                             |
| `PUT /professional-web/journal-notes/{id}`, `PUT …/documents/{id}`           | ProfessionalWeb `api2/Document/UpdateJournalNote/`, `UpdateDocument/`. The body's `documentId` must match the path, and its `serviceId`, when given, is one whole number in one spelling |
| `GET /professional-web/services/{serviceId}/calculations/proposal`           | ProfessionalWeb `api2/Calculation/GetProposalService`                                                                                                                                    |
| `GET /professional-web/services/{serviceId}/calculations/latest`             | ProfessionalWeb `api2/Calculation/ListCalculations`, only the latest                                                                                                                     |
| `GET /professional-web/calculations/{calculationId}`                         | ProfessionalWeb `api2/Calculation/GetCalculation`                                                                                                                                        |
| `GET /professional-web/calculations/{calculationId}/edit`                    | ProfessionalWeb `api2/Calculation/GetCalculationForEdit`                                                                                                                                 |
| `POST /professional-web/calculations/place-persons`                          | ProfessionalWeb `api2/Calculation/PlacePersons`, changes nothing in Lifecare                                                                                                             |
| `POST /professional-web/calculations/amount`                                 | ProfessionalWeb `api2/Calculation/GetAmount`, changes nothing in Lifecare                                                                                                                |
| `POST /professional-web/calculations/shared-cost`                            | ProfessionalWeb `api2/Calculation/GetSharedCost`, changes nothing in Lifecare                                                                                                            |
| `POST /professional-web/calculations/job-stimuli`                            | ProfessionalWeb `api2/Calculation/GetJobStimuliForCalculation`, changes nothing in Lifecare                                                                                              |
| `POST /professional-web/services/{serviceId}/calculations`                   | ProfessionalWeb `api2/Calculation/Create`                                                                                                                                                |
| `PUT /professional-web/calculations/{calculationId}`                         | ProfessionalWeb `api2/Calculation/Update`. The body's `serviceId`, when given, is one whole number in one spelling                                                                       |
| `DELETE /professional-web/calculations/{calculationId}`                      | ProfessionalWeb `api2/Calculation/Delete`                                                                                                                                                |
| `GET /professional-web/calculations/{calculationId}/pdf`                     | ProfessionalWeb `RenderPdf/PrintContainer`, Lifecare's PDF                                                                                                                               |
| `GET /professional-web/decisions/{decisionId}/pdf`                           | ProfessionalWeb `RenderPdf/PrintDecision`, Lifecare's PDF                                                                                                                                |
| `GET /professional-web/documents/{id}/pdf`                                   | ProfessionalWeb `RenderPdf/PrintDocument`, Lifecare's PDF                                                                                                                                |

The three `pdf` endpoints need `Accept: application/pdf`. They answer 406 to any other `Accept`, `*/*` included.
