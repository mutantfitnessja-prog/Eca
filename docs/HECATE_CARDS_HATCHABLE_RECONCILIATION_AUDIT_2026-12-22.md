# HÉCATE CARDS — Hatchable/GitHub reconciliation audit (2026-12-22)

## Scope and evidence

Read-only inspection of Hatchable project `proj_Bm035sUaEah8` and GitHub repository `mutantfitnessja-prog/Eca`. No application data, wallet balances, player inventory, production code, secrets, or deployments were changed.

Hatchable inventory returned 217 files. The project includes Arena/matchmaking, action handling, decks, collection, evolutions, quests, season pass, cosmetics/HEC shop, pack opening, 14 SQL migrations, Phaser 4.3.0, PWA assets, offline support, and a substantial original portrait library.

GitHub PR #14 remains the separate production-foundation integration path. Its description explicitly says the repo contains a five-card seed and still requires a client, account flows, PvP WebSocket, admin, store, and production deployment. PR #35 (the earlier audit document) is merged. Do not assume the Hatchable app and GitHub engine are the same build.

## Confirmed cross-source rule mismatches

1. **Deck size and duplicate limits**
   - GitHub design document: 30-card decks; up to 3 copies of a normal card and 1 legendary.
   - Hatchable `api/decks.js`: accepts 8–30 cards and enforces a maximum of 2 copies of every card.
   - Impact: product rules and live validation disagree. Decide the authoritative rule set before changing validation or existing player decks.

2. **Hero health**
   - GitHub design document: heroes start at 40 health.
   - Hatchable `api/arena.js`: new matches initialize both heroes at 30 health.
   - Impact: balance and battle UX differ between the documented production engine and Hatchable runtime.

3. **Multiple card catalogues**
   - Hatchable has a frontend card list in `public/app.js`, a hardcoded `cardBook` in `api/arena/action.js`, and a separate rarity/pool catalogue in `api/shop/open-pack.js`.
   - The GitHub foundation has its own JSON schema, effect registry, and five-card seed.
   - Impact: card names, stats, rarity, effects, and availability can drift between collection, packs, Arena, and the future Godot/API engine. Establish one canonical card-data source and generate or validate all derived catalogues from it.

4. **Access declaration vocabulary needs platform confirmation**
   - The Hatchable-generated `AGENTS.md` describes routed access values as `public`, `member`, `admin`, or `scheduler`.
   - Several inspected routes declare `export const access = 'user'`.
   - Impact: possible mismatch between generated project guidance and deployed route declarations. Do not mass-rewrite; verify the current Hatchable validator/runtime contract first.

## Security and economy observations

- HEC shop uses per-user advisory locking, idempotency keys, wallet balance checks, inventory writes, and a transaction ledger. Preserve these safeguards.
- HEC wallet migration copies the former profile balance to a dedicated wallet table before dropping the old column. Validate migration state/backups before any replay or rollback.
- Pack opening has a dedicated per-user idempotency receipt table. Do not reset or truncate it.
- Asset register documents Kenney CC0 and font OFL assets, and records original HÉCATE artwork. Preserve provenance files and do not replace card portraits with unlicensed game assets.
- No payment activation, public visibility change, or live wallet mutation was attempted.

## Safe reconciliation sequence

1. Export/backup Hatchable source and schema using the platform's supported export/backup path.
2. Snapshot the GitHub main and production-foundation refs; compare file-level diffs and commit ancestry.
3. Choose and version the canonical rules: deck size, copy limits, hero health, turn order, card IDs, effects, rarity weights.
4. Create a migration-safe canonical card manifest; validate frontend, Arena, packs, and GitHub schema against it.
5. Add cross-catalogue tests and API tests for unauthorized access, idempotency, concurrency, pack probabilities, and deck constraints.
6. Only then integrate backend/client changes and run staging tests. Keep Hatchable production and GitHub production separate until acceptance tests pass.

## Acceptance criteria

- One versioned card catalogue drives collection, decks, packs, Arena and the future native client.
- Deck validation, hero health, and rarity/copy limits are identical across client, API and docs.
- Existing player collections, HEC balances, inventory and transaction history remain intact.
- All migrations are verified against a restorable backup.
- Tests pass on a staging database and the deployed build is smoke-tested before public release.

## Explicit non-actions

No branch force-push, merge, production deploy, database migration, payment activation, player data update, or public visibility change was performed by this audit.
