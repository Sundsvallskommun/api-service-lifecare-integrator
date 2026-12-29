# Decisions needed

Behaviour that looks wrong but needs a decision before anyone changes it.

## A handed-in ProfessionalWeb session stops being kept alive

A session cookie configured by hand is no longer kept alive after its time to live (20 minutes), although it is
meant to be used until Lifecare stops accepting it. A reset also throws away the cookies Lifecare has rotated. Exchange is
removed, so the Feign client is now the session code's only user and this can be decided.

Code: `ProfessionalWebSession`.
