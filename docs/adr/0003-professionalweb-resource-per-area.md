# 0003 One ProfessionalWeb resource per area, one integration test class

**Status:** accepted, 2026-11-25

## Context

The ProfessionalWeb api2 resources have 44 endpoints across seven areas: calculations, decisions, documents, job
stimulus, payments, prints and reminders. Below the API layer there is one client, one integration and one service for
all of them. Each resource class carries the same class-level error responses, and dept44 asks for a `…ResourceTest`
and a `…ResourceFailureTest` per resource. Seven classes mean fourteen unit test classes and, as first written, seven
integration test classes, with the same setup in each.

One resource class would remove that repetition. It would also make a resource of about 700 lines and two test
classes of about 1,000 lines each. The test code would barely shrink, since there is a test per endpoint and per
validation rule either way.

## Decision

Keep one resource class per area, named in the singular, such as `ProfessionalWebPaymentResource` and
`ProfessionalWebJobStimulusResource`, each with its own `@Tag`, as dept44 and the FamilyCare resources here do.
Exchange was not an area and kept its own resource until it was removed on 2026-12-02. Endpoints that are not an area of their own sit with the area they serve: payees
and the household check with payments, journal notes with documents, decision code reasons with decisions.

Keep all the ProfessionalWeb integration tests in one class, `ProfessionalWebIT`, with one test per endpoint. A new
test takes one more than the highest number in use and is named after the resource method it calls, such as
`test44_removeReminder`. Its files sit in
a folder with the test's name, `__files/test44_removeReminder/`, so nothing in a test depends on the class it sits
in.

## Consequences

- The resource and unit test classes stay between about 80 and 240 lines, and Swagger groups the endpoints by area.
- The class-level error responses and the test setup are repeated per area. That is the price of the split.
- A new area adds a resource and two unit test classes, and appends its tests to `ProfessionalWebIT`. A new endpoint
  in an existing area goes into that area's resource and appends its test the same way.

