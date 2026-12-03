# Unverified

What the code assumes about Lifecare but has only been checked against hand-written test answers.

## The service of a ProfessionalWeb decision

`GET /professional-web/decisions/{decisionId}` logs the decision without a service id, since the only answer seen is
a hand-written one without it. Lifecare's real answer may carry the service, as the decision proposal does in
`decision.serviceId`.

Code: `ProfessionalWebService.getDecision`. Done when a real answer has been read and the log takes the service from
it, or the answer is known not to carry one.
