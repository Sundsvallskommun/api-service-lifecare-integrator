# Refactoring

Code that works but is organised the old way.

## Family care and elderly care resources

Resources are cut by Lifecare API instead of by Lifecare business, see
[0011](../adr/0011-resources-by-lifecare-business.md). Family care is spread over the seven `ProfessionalWeb*Resource`
classes under `/professional-web` and resources under paths of their own, such as `/actualisations` and
`/calculations`. Elderly care decisions are read through `/decisions` together with family care's.

Done when family care work, ProfessionalWeb included, is in `FamilyCareResource` under `/family-care`, elderly care
work is in an `ElderlyCareResource` under `/elderly-care`, and caremanagement and pw-drakel call the new paths.

Code: the resources in `src/main/java/se/sundsvall/lifecareintegrator/api/` other than `FamilyCareResource` and
`AccessLogResource`.
