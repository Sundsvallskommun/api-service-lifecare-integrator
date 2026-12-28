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
`FamilyCarePaymentResource`, `FamilyCareDecisionResource` and `AccessLogResource`.

## Normberäkning on Lifecare's JSON trees

The normberäkning reads and builds Lifecare's JSON as `JsonNode` through `LifecareJson`, field name by field name.
The payment and decision operations read and write it through typed models in `integration/professionalweb/model/`, which keep
the fields they do not type. The two ways of reading the same api2 answers sit side by side.

Done when the normberäkning reads and writes Lifecare's calculation JSON through typed models the same way, and
`LifecareJson` is gone.

Code: `src/main/java/se/sundsvall/lifecareintegrator/service/normcalculation/`,
`src/main/java/se/sundsvall/lifecareintegrator/service/LifecareJson.java`.

## Deprecated ProfessionalWeb payment and decision calls

Nine pass-throughs in `ProfessionalWebPaymentResource` and `ProfessionalWebDecisionResource` are deprecated: the
payment proposal, latest payments, household, payment create, decision proposal, decision reasons, decision get, create
and update. The `/family-care/` payment and decision operations replace them. caremanagement is their only caller.

Done when caremanagement calls the `/family-care/` operations in production and the nine endpoints are removed, with
their `ProfessionalWebService` methods and the `byte[]` client and integration methods nothing else uses.

Code: `src/main/java/se/sundsvall/lifecareintegrator/api/ProfessionalWebPaymentResource.java`,
`src/main/java/se/sundsvall/lifecareintegrator/api/ProfessionalWebDecisionResource.java`,
`src/main/java/se/sundsvall/lifecareintegrator/service/ProfessionalWebService.java`.
