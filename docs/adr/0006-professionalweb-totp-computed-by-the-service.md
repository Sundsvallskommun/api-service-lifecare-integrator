# 0006 The service computes the integration account's one-time code

**Status:** accepted, 2026-11-26

## Context

MobilityGuard is moving the integration account to two-factor sign-in. After the password, its TOTP login asks for a
six-digit code from an authenticator app. The service signs in without a person present, so nobody is there to read
a code off a phone. MobilityGuard belongs to another team, and that team decides when the requirement starts.

## Decision

- The account is enrolled with a TOTP secret. The service holds that secret as `totp-secret` and computes the code
  itself (RFC 6238 defaults: HMAC-SHA1, six digits, 30 seconds), in
  `src/main/java/.../integration/professionalweb/session/TotpGenerator.java`.
- `two-factor-enabled` decides whether the service answers the code step. The secret can sit in the configuration
  with the flag off, and the flag is turned on when MobilityGuard starts asking.

## Consequences

- The secret and the password sit in the same configuration. Whoever can read it holds both factors, so for this
  account two-factor sign-in protects against a leaked password, not against a leaked configuration. The secret is
  kept like the password.
- Switching two-factor sign-in on or off changes one flag. The secret stays in the configuration as it is.
- With the flag off, a code step fails the sign-in with 502 and a message naming the flag. With the flag on and no
  secret, or an empty one, every sign-in fails at its start with 502 and a message naming `totp-secret`, before the
  first request to MobilityGuard. In both cases
  the call that needed the sign-in gets the 502. The service still starts.
- The code depends on the server clock. If the clock drifts, MobilityGuard refuses the code.
- The alternative is an account MobilityGuard exempts from two-factor sign-in. If that ever becomes possible,
  this can go.

