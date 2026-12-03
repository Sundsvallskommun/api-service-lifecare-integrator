# 0007 AspectJ is a direct dependency, so the circuit breakers take effect

**Status:** accepted, 2026-11-26

## Context

Every Feign client carries resilience4j's `@CircuitBreaker` (`elderlycare`, `familycare`, `employee`, `party`,
`lifecare-professionalweb`). The annotation does nothing on its own. A Spring AOP aspect applies it, and resilience4j
creates that aspect only when AspectJ is on the classpath. Without AspectJ, nothing fails and nothing is logged: the
calls just go out unguarded.

Other dept44 services get AspectJ without asking for it, through `dept44-starter-scheduler`, which needs it for
the aspect behind `@Dept44Scheduled`. This service does not use that starter. Its only scheduled job is the ProfessionalWeb keep-alive, and that
runs on plain `@Scheduled` because every instance must run it for its own session, which a ShedLock lock would prevent
([ADR 0005](0005-professionalweb-keep-alive-without-shedlock.md)). So AspectJ never came along, and no circuit breaker
in the service has ever counted a call. A check on 2026-11-26 showed it: no `circuitBreakerAspect` bean, the Feign
clients were not AOP proxies, and a failed call left the `familycare` breaker at zero calls.

The keep-alive is still worth having. Lifecare drops a session nobody uses for a while, and signing in again is
expensive: several hops through MobilityGuard and, with two-factor sign-in, a one-time code. While a session is held,
`ProfessionalWebKeepAlive` calls Lifecare's Heartbeat every `keep-alive-interval`, as Lifecare's own web client does.
It never signs in. Each instance keeps its own session in memory and keeps that one alive, so there is nothing to
share between instances and nothing to lock.

TODO: how long Lifecare keeps an idle session. The keep-alive helps only if that is shorter than `session-ttl`, after
which the service signs in again anyway.

## Decision

- `spring-boot-starter-aspectj` is declared directly in `pom.xml`.
- The keep-alive stays on plain `@Scheduled`, as ADR 0005 decided.

## Consequences

- The circuit breakers now act, with dept44's defaults: a breaker opens when half of at least five calls in its last
  ten fail, and stays open for ten seconds. While it is open, calls through that client are refused at once.
- What a caller sees of an open breaker depends on where the call is made:
  - mostly 503, from dept44's problem handler;
  - in `GET /{municipalityId}/decisions` an open `elderlycare` or `familycare` breaker marks that source unavailable,
    as any other failure there does, but an open `party` breaker answers 503 for the whole list;
  - an open `employee` breaker only leaves caseworker names out, since `EmployeeIntegration` treats every failure as
    no name.
- A client error (4xx) from any integration does not count against its breaker, through the `ignoreExceptions` of each
  instance in `application.yml`. `ProfessionalWebErrorDecoder` passes a ProfessionalWeb 400, 403 or 404 on with the
  same status, and Lifecare's refusal status 461 as 422, each with Lifecare's message. Any other 4xx becomes 502 and
  does not count. A 5xx becomes 502 and counts.
- The ProfessionalWeb sign-in and the keep-alive's Heartbeat go through the service's own HTTP client, not the Feign
  client. The keep-alive therefore pings while the breaker is open. A sign-in runs inside a Feign call, from its
  request interceptor, so an open breaker refuses the call before any sign-in starts, and a sign-in that fails with 502
  counts against the breaker.
- An open or half-open breaker turns the aggregated `/actuator/health` to `RESTRICTED` until it closes. That never
  happened before, so anything that watches health sees a new status.
- `FeignClientCircuitBreakerTest` fails if AspectJ goes missing again, so removing the dependency cannot switch the
  breakers off unnoticed.
- If the service ever takes in `dept44-starter-scheduler`, the explicit dependency becomes redundant but does no harm.

