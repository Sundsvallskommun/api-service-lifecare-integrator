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
- WSO2 passes a JWT on in `X-JWT-Assertion`, which needs JWT generation turned on for the API in every environment.
  Every client sends the user in `X-Sent-By` (`<value>; type=<type>`). Calls without them are refused with 401 and 400
  since 2026-12-02, api-service-caremanagement included.
- Give the service a MariaDB database: `spring.datasource.url`, `username` and `password`. Flyway creates the
  `access_log` table at startup. Every read that logs answers 503 while the database cannot be written,
  `GET /decisions` included.
- `POST /professional-web/exchange` is gone and answers 404. Check that no client still calls it.
- ProfessionalWeb writes whose body gives `serviceId` in another case, or as something other than a whole number,
  are refused with 400.
- Clients may send their own reference in `X-Reference`, at most 255 characters, to find their accesses in the log.
- A calling system or user longer than 255 characters, or a user type longer than 64, is refused with 400.
- `GET /documents/{documentId}/content` needs the query parameter `partyId`, and `POST /actualisations/{id}/attachments`
  a `partyId` part. Without them both answer 400, so api-service-caremanagement and pw-drakel must send them before
  this deploys.
- Remove `integration.lifecare-professionalweb.session-cookie` (`INTEGRATION_LIFECAREPROFESSIONALWEB_SESSIONCOOKIE`)
  wherever it is set, and the secret behind it. The service no longer reads it and always signs in itself.

Done when every environment runs the new configuration. Then delete this file.
