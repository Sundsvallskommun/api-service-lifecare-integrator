# Bugs

## A successful HTML error page on an api2 read counts as a lost session

`ProfessionalWebSessionResponseInterceptor` treats any HTML answer with a success status to a GET, other than a print's
parameter questions, as a lost session. An HTML error page that IIS or Lifecare answers with 200 therefore makes the
client bootstrap, sign in again for the whole process, ask twice more, and answer 502 with "would not accept a
freshly established session", which points at the session instead of the page.

Done when only Lifecare's sign-in page counts as a lost session on a read, and another HTML page answers 502 with a
text that says so, with tests for both.

## Lifecare's test environment lacks the call that lists a service's reminders

`GET /family-care/services/{serviceId}/reminders`, and the change and removal that check a reminder is on the
service first, call `Reminders/ListRemindersByServiceId`. Lifecare's test environment answers it 404, "No HTTP
resource was found that matches the request URI", so there the three answer an error. The path and its answer were
recorded from Lifecare's web app in production in August 2026, so test may run another Lifecare version.

Code: `ProfessionalWebClient.readRemindersByServiceId`, `FamilyCareReminderService`. Done when the call the web app
makes to list a service's reminders has been recorded in test and the client makes the call both environments answer.
