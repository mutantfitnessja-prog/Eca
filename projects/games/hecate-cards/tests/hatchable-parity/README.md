# Hatchable Arena contract regression tests

This suite pins an exact read-only snapshot of the active Hatchable endpoint
`api/arena/action.js` and checks static gameplay/security invariants against it.

- Snapshot SHA-256: `415ab978df83e5a392ea3dbd71104898bc2b169c91d51af0fe5c6454a2cffd2d`
- Snapshot source: HÉCATE CARDS Hatchable project, read on 2026-12-22.
- Catalog parsed from snapshot: 120 unique cards, 21 distinct effect labels.
- Runner: Node's built-in `node:test`; no external dependencies.
- No Hatchable API calls, database access, user accounts, live matches, rewards,
  collection changes, or network access occur during these tests.

## Scope and limitation

These are static source-contract regression tests. They verify that selected
rules and safeguards are present in the pinned source; they do not execute the
production handler or prove end-to-end gameplay correctness. They must not be
described as dynamic PvP tests or production certification.

When the Hatchable endpoint changes, deliberately refresh the fixture and
pinned SHA after reviewing the diff. A SHA mismatch is a useful signal that
the snapshot is stale; do not silently update the pin.

CI uses a SHA-pinned `actions/checkout` release compatible with the repository's Node 24 maintenance baseline.
