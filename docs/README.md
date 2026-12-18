# Documentation

Getting started and configuration are in the [root README](../README.md). The API contract is
[openapi.yaml](../src/main/resources/openapi.yaml). Changes are listed in the [changelog](../CHANGELOG.md).

|                                                       Document                                                       |                                     Covers                                      |
|----------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------|
| [architecture.md](architecture.md)                                                                                   | Components, cross-cutting rules, and which endpoint reads which source          |
| [integrations/elderlycare.md](integrations/elderlycare.md)                                                           | Lifecare elderly care: SoL and LSS decisions                                    |
| [integrations/familycare.md](integrations/familycare.md)                                                             | Lifecare family care: persons, case data, decisions, payments, documents, users |
| [integrations/lifecare-professionalweb.md](integrations/lifecare-professionalweb.md)                                 | Pass-through to Lifecare's internal api2 surface                                |
| [integrations/party.md](integrations/party.md)                                                                       | partyId ↔ personnummer                                                          |
| [integrations/employee.md](integrations/employee.md)                                                                 | Display names for Lifecare caseworkers                                          |
| [adr/0001-empty-lists-instead-of-null.md](adr/0001-empty-lists-instead-of-null.md)                                   | A list in a response is `[]`, never `null`                                      |
| [adr/0002-lifecare-keys-configured-encoded.md](adr/0002-lifecare-keys-configured-encoded.md)                         | Lifecare keys are configured percent-encoded and passed on as they are          |
| [adr/0003-professionalweb-resource-per-area.md](adr/0003-professionalweb-resource-per-area.md)                       | One ProfessionalWeb resource per area, one integration test class               |
| [adr/0004-professionalweb-body-id-must-match-path.md](adr/0004-professionalweb-body-id-must-match-path.md)           | A ProfessionalWeb update checks that the body's id matches the path             |
| [adr/0005-professionalweb-keep-alive-without-shedlock.md](adr/0005-professionalweb-keep-alive-without-shedlock.md)   | The ProfessionalWeb keep-alive uses plain Spring scheduling                     |
| [adr/0006-professionalweb-totp-computed-by-the-service.md](adr/0006-professionalweb-totp-computed-by-the-service.md) | The service computes the integration account's one-time code                    |
| [adr/0007-aspectj-for-the-circuit-breakers.md](adr/0007-aspectj-for-the-circuit-breakers.md)                         | AspectJ is a direct dependency, so the circuit breakers take effect             |
| [adr/0008-access-log-for-lifecare-objects.md](adr/0008-access-log-for-lifecare-objects.md)                           | The service logs who accessed which Lifecare object                             |
| [adr/0009-own-detail-for-a-missing-person.md](adr/0009-own-detail-for-a-missing-person.md)                           | A missing person is answered with the service's own detail                      |
| [adr/0010-composite-operations-for-lifecare-work.md](adr/0010-composite-operations-for-lifecare-work.md)             | The service offers Lifecare operations, not only Lifecare calls                 |
| [adr/0011-resources-by-lifecare-business.md](adr/0011-resources-by-lifecare-business.md)                             | Resources and paths follow the Lifecare business, not the Lifecare API          |
| [todo/deploy.md](todo/deploy.md)                                                                                     | Configuration every environment needs before the next deploy                    |
| [todo/bugs.md](todo/bugs.md)                                                                                         | Known bugs                                                                      |
| [todo/decisions-needed.md](todo/decisions-needed.md)                                                                 | Behaviour that needs a decision before it changes                               |
| [todo/refactoring.md](todo/refactoring.md)                                                                           | Code that works but is organised the old way                                    |
| [todo/unverified.md](todo/unverified.md)                                                                             | What the code assumes about Lifecare that is not yet checked against it         |

Ownership, environments and contacts: Confluence. TODO: link to the service page.
