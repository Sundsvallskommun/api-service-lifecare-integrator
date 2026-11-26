# 0007 AspectJ is a direct dependency, so the circuit breakers take effect

**Status:** accepted, 2026-11-26

## Context

Every Feign client carries resilience4j's `@CircuitBreaker` (`elderlycare`, `familycare`, `employee`, `party`,
`lifecare-professionalweb`). The annotation does nothing on its own. A Spring AOP aspect applies it, and resilience4j
creates that aspect only when AspectJ is on the classpath. Without AspectJ, nothing fails and nothing is logged: the
calls just go out unguarded.

Other dept44 services get AspectJ without asking for it, through `dept44-starter-scheduler`, which needs it for
ShedLock. This service does not use that starter. Its only scheduled job is the ProfessionalWeb keep-alive, and that
runs on plain `@Scheduled` because the service has no database for ShedLock to lock in
([ADR 0005](0005-professionalweb-keep-alive-without-shedlock.md)). So AspectJ never came along, and no circuit breaker
in the service has ever counted a call. A check on 2026-11-26 showed it: no `circuitBreakerAspect` bean, the Feign
clients were not AOP proxies, and a failed call left the `familycare` breaker at zero calls.

The keep-alive is still worth having. Lifecare drops a session nobody uses for a while, and signing in again is
expensive: several hops through MobilityGuard and, with two-factor sign-in, a one-time code. While a session is held,
`ProfessionalWebKeepAlive` calls Lifecare's Heartbeat every `keep-alive-interval`, as Lifecare's own web client does.
It never signs in. Each instance keeps its own session in memory and keeps that one alive, so there is nothing to
share between instances and nothing to lock. That is why it needs no database.

TODO: how long Lifecare keeps an idle session. The keep-alive helps only if that is shorter than `session-ttl`, after
which the service signs in again anyway.

## Decision

- `spring-boot-starter-aspectj` is declared directly in `pom.xml`.
- The keep-alive stays on plain `@Scheduled`, as ADR 0005 decided.

## Consequences

- The circuit breakers now act. When one opens, calls through that client are refused at once, and dept44's problem
  handler answers 503. In `GET /{municipalityId}/decisions` an open breaker marks that source unavailable, as any
  other failure does.
- Lifecare's 4xx answers do not count against a breaker, through the `ignoreExceptions` of each instance in
  `application.yml`.
- `FeignClientCircuitBreakerTest` fails if AspectJ goes missing again, so removing the dependency cannot switch the
  breakers off unnoticed.
- If the service ever takes in `dept44-starter-scheduler`, the explicit dependency becomes redundant but does no harm.

