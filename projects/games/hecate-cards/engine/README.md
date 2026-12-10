# HÉCATE CARDS engine

Run the deterministic core rules tests from this directory:

```bash
python -m unittest discover -s tests -v
```

The current tested engine slice supports:
- Creature deployment with energy and board-capacity checks.
- Creature-vs-creature combat and attacks against the opposing hero.
- Shield absorption and creature death/graveyard movement.
- Bleed application and resolution at the affected creature owner's end phase.
- Targeted spell effects: damage, hero healing, shield and bleed.
- Damage-preserving creature transformation, retaining shield and status counters.
- Turn changes, energy refresh, card draw, fatigue and concession.
- Atomic action application and duplicate action-id rejection.

The catalog validator blocks effects that are merely registered as future work but
are not implemented in the rules engine.

Not yet implemented: curse resolution, silence semantics, sacrifice/renascence,
mulligan, full rules timing, authoritative persistence, matchmaking and networking.
The API service must serialize each match transition and persist the returned
state plus the action idempotency key in one database transaction.
