# Refactoring

Code that works but is organised the old way.

## Family care and elderly care resources

Resources are cut by Lifecare API instead of by Lifecare business, see
[0011](../adr/0011-resources-by-lifecare-business.md). Family care is spread over the seven `ProfessionalWeb*Resource`
classes under `/professional-web` and resources under paths of their own, such as `/actualisations` and
`/calculations`. Elderly care decisions are read through `/decisions` together with family care's.

Done when family care work, ProfessionalWeb included, is in the `FamilyCare*Resource` classes under `/family-care`,
elderly care work is in an `ElderlyCareResource` under `/elderly-care`, and caremanagement and pw-drakel call the new
paths.

Code: the resources in `src/main/java/se/sundsvall/lifecareintegrator/api/` other than `FamilyCareResource`,
`FamilyCarePaymentResource`, `FamilyCareDecisionResource`, `FamilyCarePrintResource` and `AccessLogResource`.

## Deprecated endpoints

Endpoints marked deprecated in OpenAPI wait to be removed:

- Nine ProfessionalWeb payment and decision pass-throughs: the payment proposal, latest payments, household, payment
  create, decision proposal, decision reasons, decision get, create and update. The `/family-care/` payment and
  decision operations replace them. caremanagement calls them.
- Ten ProfessionalWeb calculation pass-throughs: the calculation proposal, latest, get, edit, place-persons, amount,
  shared-cost, job-stimuli, create and update. The `/family-care/` norm-calculation operations replace them.
  caremanagement's own normberäkning and its section status call them.
- Three ProfessionalWeb job stimulus pass-throughs: the periods get, the end date and the save. The `/family-care/`
  job stimulus operations replace them. caremanagement calls them.
- Six ProfessionalWeb reminder pass-throughs: the list, the proposal, the get, create, update and remove. The
  `/family-care/` reminder operations replace them. caremanagement calls them.
- Eleven ProfessionalWeb document pass-throughs: the list, the journal note and document reads to show and to edit,
  the two proposals, and the two creates and updates. The `/family-care/` record operations replace them.
  caremanagement calls them.
- The ProfessionalWeb calculation delete and the three prints. The `/family-care/` delete and prints replace them.
  caremanagement calls them.
- `POST /actualisations`, replaced by `POST /actualisations/intake`. caremanagement's older actualisation create calls
  it, reached only from an older api-service-operaton worker.
- No client: `GET /executions`, `GET /investigations`, `GET /resource-allocations`, `GET /contacts`,
  `GET /decisions/{decisionId}`, `POST /professional-web/payees` and `GET /users`.

caremanagement's version on `lifecare-family-care-switch` calls none of the ProfessionalWeb pass-throughs. It
needs an integrator with the `/family-care/` operations deployed first.

Done when every client calls the replacements in production and the deprecated endpoints are removed, with the
service, integration and client methods nothing else uses.

Code: the operations with `deprecated = true` in `src/main/java/se/sundsvall/lifecareintegrator/api/`.
