# Bugs

## A successful HTML error page on an api2 read counts as a lost session

`ProfessionalWebSessionResponseInterceptor` treats any HTML answer with a success status to a GET, other than a print's
parameter questions, as a lost session. An HTML error page that IIS or Lifecare answers with 200 therefore makes the
client bootstrap, sign in again for the whole process, ask twice more, and answer 502 with "would not accept a
freshly established session", which points at the session instead of the page.

Done when only Lifecare's sign-in page counts as a lost session on a read, and another HTML page answers 502 with a
text that says so, with tests for both.

