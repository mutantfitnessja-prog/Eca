# HÉCATE CARDS engine

Run the deterministic core rules tests from this directory:

\`\`\`bash
python -m unittest discover -s tests -v
\`\`\`

The current engine supports creature deployment, creature-vs-creature combat,
hero attacks, shield absorption, bleed at the owner's end phase, turn energy,
drawing, fatigue and concession.

Spell resolution, transformation, silence semantics, renascence, mulligan,
matchmaking, persistence and network authority are not implemented in this
slice. The API service must serialize each match transition and persist the
returned state plus action idempotency key in one database transaction.
