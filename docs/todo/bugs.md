# Bugs

## A successful HTML error page on an api2 read counts as a lost session

`ProfessionalWebSessionResponseInterceptor` treats any HTML answer with a success status to a GET, other than a print's
parameter questions, as a lost session. An HTML error page that IIS or Lifecare answers with 200 therefore makes the
client bootstrap, sign in again for the whole process, ask twice more, and answer 502 with "would not accept a
freshly established session", which points at the session instead of the page.

Done when only Lifecare's sign-in page counts as a lost session on a read, and another HTML page answers 502 with a
text that says so, with tests for both.

## The service's reminders are read from an endpoint Lifecare lacks

`GET /family-care/services/{serviceId}/reminders`, and the change and removal that check a reminder is on the
service first, call `Reminders/ListRemindersByServiceId`. Lifecare's test environment answers it 404, "No HTTP
resource was found that matches the request URI", so the three answer an error. The path came from hand-written
answers; the call Lifecare's web app makes to list a service's reminders has not been recorded.

Code: `ProfessionalWebClient.readRemindersByServiceId`, `FamilyCareReminderService`. Done when the web app's call
has been recorded and the client makes it, with fixtures from its real answer.
