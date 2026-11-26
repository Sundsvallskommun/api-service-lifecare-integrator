# Cleanup

Code and documentation that work but should be simpler or more accurate.

## Code

- Remove `POST /{municipalityId}/professional-web/exchange`, which passes any api2 or RenderPdf call through. Every
  api2 operation caremanagement uses has its own resource, and caremanagement's `main` no longer calls exchange
  (checked 2026-11-26). Remove the `legacy` packages under `integration/professionalweb/`, `api/` and
  `api/model/professionalweb/`, their tests and the OpenAPI part. `ProfessionalWebSessionRetryer` then holds the only
  session renewal. Done when no environment receives exchange calls and the code is gone.
- The eight `Paged*Response` classes become records, from about 580 lines to 70. Code: `api/model/*/Paged*Response.java`.
- `ElderlyCareDecisionMapper.toBaseDecision` copies an LSS decision into a SoL object that is thrown away straight
  after. Map the shared fields directly.
- `ElderlyCareClient` reads a single decision with `dismiss404` and a `null` answer. An `Optional` would say "maybe
  missing" in the type.
- `DecisionService`: `SourceResult` could carry its status directly, and `overlapsWindow` has a branch that cannot be
  reached.
- Block lambdas: the three `.map(decision -> { … })` in `DecisionService.findDecision` and
  `findFamilyCareDecision`. Use named methods.
- `FamilyCareService.createCalculation` still maps persons with `.map(persons -> persons.stream()…).orElse(List.of())`
  instead of `Optional.ofNullable(list).orElse(emptyList()).stream()`.

## Tests

- The tests added for the encoded keys are named without the `test…` prefix the rest of their files use.

