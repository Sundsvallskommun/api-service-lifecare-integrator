# 0011 Resources and paths follow the Lifecare business, not the Lifecare API

**Status:** accepted, 2026-12-18

## Context

The resources are cut by Lifecare API today. There are seven `ProfessionalWeb*Resource` classes under
`/professional-web` ([0003](0003-professionalweb-resource-per-area.md)), and family care's other resources sit under
paths of their own (`/actualisations`, `/calculations` and more). A client does not care which Lifecare API serves a
call. It cares whether the work is family care or elderly care. ProfessionalWeb is Lifecare's family care web app, so
its calls are family care work too.

The operations from [0010](0010-composite-operations-for-lifecare-work.md) need a home, and the first one that uses
ProfessionalWeb would otherwise add to `/professional-web`.

## Decision

Resources and paths follow the Lifecare business:

- `FamilyCareResource` under `/{municipalityId}/family-care` holds family care work, whichever Lifecare API serves it,
  ProfessionalWeb included.
- `ElderlyCareResource` under `/{municipalityId}/elderly-care` will hold elderly care work.

New operations go there. The existing resources keep their paths until they are moved, which is a separate change
listed in `docs/todo/refactoring.md`.

## Consequences

- The first operation is `POST /{municipalityId}/family-care/services/{serviceId}/norm-calculations`.
- Until the move, family care is reached under two kinds of path, and a client has to know which one a call uses.
- Moving the existing resources changes their paths, so every client has to move with them. That needs planning with
  caremanagement and pw-drakel.

