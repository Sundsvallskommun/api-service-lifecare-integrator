# Before the next deploy

What every environment needs before the changes since 2026-11-19 can start there.

- Rename the keys: `integration.lifecare-ec.*` becomes `integration.elderlycare.*` and `integration.lifecare-fc.*`
  becomes `integration.familycare.*`. As environment variables: `INTEGRATION_LIFECAREEC_*` becomes
  `INTEGRATION_ELDERLYCARE_*` and `INTEGRATION_LIFECAREFC_*` becomes `INTEGRATION_FAMILYCARE_*`, `USERKEY` included.
- Give `key` and `user-key` percent-encoded (`%2B`, `%2F`, `%3D`). The service refuses to start on a decoded key.
- Rename any overrides under `resilience4j.circuitbreaker.instances.lifecare-*` or
  `spring.cloud.openfeign.client.config.lifecare-*`, and any dashboards or alerts on the circuit breaker names.
- Clients that match on the problem `detail` see `elderlycare error: …` and `familycare error: …` instead of
  `lifecare-ec error: …` and `lifecare-fc error: …`.
- Every client sends a JWT from WSO2 in `Authorization` and the user in `X-Sent-By` (`<value>; type=<type>`). Calls
  without them are refused with 401 and 400 since 2026-12-02, api-service-caremanagement included.
- Give the service a MariaDB database: `spring.datasource.url`, `username` and `password`. Flyway creates the
  `access_log` table at startup, and `GET /person` answers 503 while the database cannot be written.

Done when every environment runs the new configuration. Then delete this file.
