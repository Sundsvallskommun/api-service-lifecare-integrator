# Bugs

## An HTML error page is read as a lost ProfessionalWeb session

`ProfessionalWebExchange.needsSession` treats every `text/html` answer as "session needed", whatever the status. A 404
or 500 page in HTML from Lifecare or IIS makes `ProfessionalWebExchange` bootstrap, sign in again for the whole
process, and send the call up to three times before answering 502. For a write such as `CreateReminder` that can
create the same thing more than once. It applies to exchange only: the api2 Feign client counts HTML as a lost
session only with a success status.

Check first that Lifecare's sign-in page always comes with status 200. Done when only a successful HTML answer counts
as a lost session, with tests for a 404 and a 500 HTML page. It also goes when exchange is removed, see
[cleanup.md](cleanup.md).

## A successful HTML error page on an api2 read counts as a lost session

`ProfessionalWebSessionResponseInterceptor` treats any HTML answer with a success status to a GET, other than a print's
parameter questions, as a lost session. An HTML error page that IIS or Lifecare answers with 200 therefore makes the
client bootstrap, sign in again for the whole process, ask twice more, and answer 502 with "would not accept a
freshly established session", which points at the session instead of the page.

Done when only Lifecare's sign-in page counts as a lost session on a read, and another HTML page answers 502 with a
text that says so, with tests for both.
