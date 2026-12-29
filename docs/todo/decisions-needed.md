# Decisions needed

Behaviour that looks wrong but needs a decision before anyone changes it.

## `from` and `to` mean different things per source

EC decisions are filtered locally on overlap with the window. FC decisions are filtered by FamilyCare itself, on its
own reading of the dates.

Code: `DecisionService`, `DateWindow`.

## Page numbers are translated one way only

The page number goes down to FC 0-based (`toFcPageNr`), but the page in FC's answer is passed back as it is. If FC
answers 0-based, the client gets `page=0`. Needs checking against a real FC first.

Code: `FamilyCareIntegration.toFcPageNr`, `MapperUtil.toPagingMetaData`.

## A handed-in ProfessionalWeb session stops being kept alive

A session cookie configured by hand is no longer kept alive after its time to live (20 minutes), although it is
meant to be used until Lifecare stops accepting it. A reset also throws away the cookies Lifecare has rotated. Exchange is
removed, so the Feign client is now the session code's only user and this can be decided.

Code: `ProfessionalWebSession`.
