# 0008 The service logs who accessed which Lifecare object

**Status:** accepted, 2026-12-02

## Context

Lifecare records every call this service makes as the integration account. It cannot tell which user in which client
system read or changed what. api-service-caremanagement fills the gap by logging its own Lifecare accesses on its
errands (`LifecareAccessRecorder`). More clients are coming, and each would have to build the same log. All their
Lifecare traffic passes through this service, so this service is the one place that sees all of it.

Lifecare has no object matching a caremanagement errand. An actualisation belongs to one errand, but decisions,
calculations, payments and reminders point to the service (insats), and one service spans many errands. Only the
client knows which errand an access was made for.

Two words are kept apart below. The user is the person working in the client system. The subject is the person the
Lifecare data is about.

## Decision

### Who is calling

1. Every call to the API needs two things. Health checks and the API documentation do not. WSO2 passes its JWT on in
   `X-JWT-Assertion`, and its `sub` is the calling system's own account. The client sends the user in `X-Sent-By`. The
   service trusts the gateway and does not check the signature. A call is refused with 401 when it has no JWT, or
   when the JWT cannot be decoded or has no `sub`. Otherwise a call without `X-Sent-By` is refused with 400. Both
   checks run before Lifecare is called.

### What is logged

2. The service logs the Lifecare objects that a successful call gives to the client or changes, as `READ`, `CREATE`,
   `UPDATE` or `DELETE`. An object the client does not receive is not logged, such as a decision filtered out because
   it belongs to another subject. When one source of a merged answer fails, the other sources' objects are logged.
   A Lifecare call that ends in an error or a timeout logs nothing. A call that Lifecare first refused for a lost
   session and then answered is logged once.
3. A read writes one row for every object whose content the answer gives out, including the content of objects
   embedded in another object's answer. An embedded id alone is not content. A list of 30 full actualisations gives
   30 rows. A list is a summary when its items carry nothing but ids, titles, types and dates. A summary is not
   logged, but reading one of its objects is. Apart from the two cases in rule 5, a read that returns no objects
   writes no rows.
4. These calls are not logged: the decision code reasons, Lifecare's user directory, the job stimulus end date, and
   the calculation helpers `place-persons`, `amount`, `shared-cost` and `job-stimuli`, which answer from what the
   client sends.
5. A proposal is Lifecare's prefilled form for a new object. It has no id of its own, and it writes exactly one row:
   a `READ` of the service named in the request, or of the subject when the request names only the subject's partyId,
   with a view naming the
   kind of proposal, such as a decision proposal. The household check writes one `READ` of the service with the view
   `HOUSEHOLD`. These are the only rows with a view, since without one they would read as if the user had opened the
   service or the subject.
6. Showing an object and opening it for editing are both a `READ`, and each writes the rows rule 3 gives for its
   answer. A print is a `READ` and writes one row, for the printed object.
7. A write writes one row for each object it creates, changes or deletes, after Lifecare has accepted it. The row
   carries the id in the request path, or for a create the new id in Lifecare's answer. Job stimulus follows rule 8. The answer to a write is not also logged
   as a read. Adding an attachment is an `UPDATE` of the actualisation. Saving job stimulus is an `UPDATE`.

### How an object is identified

8. An object is identified by its source, its type and its id. The source is the care area of the call that gave the
   object out: `FAMILY_CARE`, `ELDERLY_CARE_SOL` or `ELDERLY_CARE_LSS`. FamilyCare and ProfessionalWeb read the same
   family care data with the same ids, so both log under `FAMILY_CARE` with the same type names. The subject is an
   object of type `PERSON` identified by partyId. Job stimulus has no id of its own and takes the id of the service.
9. Each row also carries the subject's partyId and the service id of its own object, when the request (path, query
   or body) or Lifecare's answer contains them. A personnummer does not count, since the service makes no extra call
   to turn it into a partyId. The rows for a subject's contacts carry the subject's partyId. A payee carries no
   partyId, since it may be someone else.
10. Each row records when it happened, the municipality, the calling system and the user.

### Reference

11. A client may send a reference in a header, such as its errand id. The service stores it on every row of that
    call and does not interpret it.

### Failure

12. A read is not answered if its rows cannot be written. The rows of one read are written in one transaction, all
    or none. A read that writes no rows does not touch the database.
13. If the rows for a write cannot be written, the failure goes to the application log and the write stands, since
    failing it would invite the user to make the same write again. That log entry names the action, the object, the
    calling system and the reference, and never a personnummer.

### Reading the log and storage

14. The log is read within one municipality, one key at a time: one object, one reference or one user. Every answer
    carries the time, the action, the object, the calling system and the user of each row.

    - Reading by object does not return references.
    - Reading by reference returns every row with that reference, whichever system sent it. Two systems are unlikely
      to use the same reference, and the service does not guard against it.
    - Reading by user returns what that user has done in every calling system, references included, so a follow-up
      can show which errand each access was made for.

    Any calling system may read any key. Reading the log is not logged.

15. The rows are kept in the service's own MariaDB database, created by Flyway. Nothing is purged for now.

16. Exchange, the old ProfessionalWeb pass-through, is not logged. It was removed on 2026-12-02, before the log
    covered ProfessionalWeb.

## Consequences

- The service gets a database, with a datasource to configure in every environment. The ProfessionalWeb keep-alive
  still runs on plain Spring scheduling, see [ADR 0005](0005-professionalweb-keep-alive-without-shedlock.md).
- If the database is down, every read that would write rows answers 503. That includes `GET /decisions`, which
  otherwise answers with the sources that work when one of them fails.
- An update of a decision or calculation logs the id in the path. Lifecare may act on an id in the body instead,
  which this service does not check.
- A client that does not send `X-Sent-By` today stops working. A reference longer than 255 characters is refused with
  400, since the log keeps no more.
- ProfessionalWeb answers are still passed on untouched, but the service now reads ids out of them, from lists and
  composite answers to write one row per object, and from creates to log the new object's id.
- An object Lifecare gives without an id cannot be logged. The call stands and the gap goes to the application log,
  for a read as for a write. An answer that gives the same object twice logs it once, and an empty answer logs
  nothing.
- A ProfessionalWeb write whose body names the `serviceId` the log records in another case, or as something other
  than a whole number, is refused with 400, since Lifecare might read a different service than the log would name.
- Where the ids sit in some of Lifecare's answers is only known from hand-written test answers. The assumptions are
  listed in [todo/unverified.md](../todo/unverified.md).
- Many ProfessionalWeb rows have no partyId, since those calls name only a service or an object. The log cannot be
  read per subject. Finding everything about a subject takes reading each of the subject's objects.
- The log does not tell showing and editing apart.
- A user is found by the value in `X-Sent-By`, regardless of its case and type. If two calling systems name the same
  person differently, reading by user finds only the name asked for.
- The log grows without limit, and it holds partyIds and user accounts with no end date. That belongs in the
  register of processing activities.
- api-service-caremanagement can remove `LifecareAccessRecorder`, which logs its Lifecare accesses. It keeps its own
  log of its own HTTP requests. It reads an errand's Lifecare accesses from this log by reference, and its follow-up
  of one user combines this log, read by user, with its own.
- api-service-eventlog was considered and rejected. Refusing reads that cannot be logged would make every Lifecare
  read depend on a remote call, and its model of one log per key does not fit lookups by object, reference and user.
- The requirements drawn from this record set the details: the reference header is `X-Reference`, a read that cannot
  be logged answers 503, `X-Sent-By` is stored as value and type, and the log is read through
  `/access-log/objects`, `/references` and `/users`. Which rows each endpoint writes is described in
  [architecture.md](../architecture.md) and decided in `AccessedObjectMapper` and `ProfessionalWebObjectMapper`.

