# 0009 A missing person is answered with the service's own detail

**Status:** accepted, 2026-12-17

## Context

`GET /{municipalityId}/person` answers 404 in two cases that mean different things to a client. Lifecare holds no such
person, which is normal for anyone who has never had a case. Or Party cannot resolve the partyId, which is a fault.
Both are 404, so the `detail` is the only thing that tells them apart.

api-service-caremanagement treats a detail starting `No person found for partyId` as "not in Lifecare" and anything
else as a failure. When the service began passing FamilyCare's 404 on with Lifecare's own message, that text
disappeared. A person Lifecare does not know then became a failure in caremanagement, which holds the errand for
manual review.

## Decision

A person FamilyCare answers 404 on, or answers without a body, is answered 404 with the detail
`No person found for partyId '<partyId>'`. Party's 404 keeps its detail `No person number found for partyId '…'`. Both
texts are described in the OpenAPI contract. Other FamilyCare 404s still pass on Lifecare's message.

## Consequences

- Clients can tell the two cases apart without depending on Lifecare's wording, which can change with any Lifecare
  release.
- The two details are part of the contract. Changing either breaks clients and needs the same coordination as a field
  rename.

