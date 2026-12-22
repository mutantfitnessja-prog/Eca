# HÉCATE — Browser QA

Isolated Playwright Test suite for **read-only public smoke checks** of HÉCATE MINER.

## Local setup

```bash
npm install --ignore-scripts --no-audit --no-fund
npx playwright install chromium
npm test
```

The CI workflow installs the pinned `@playwright/test@1.66.1` dependency and Chromium on an ephemeral GitHub Actions runner. It does not install software on the owner's phone or production server.

## Coverage

- Public MINER homepage: HTTP 200, page title, main heading and store/affiliate navigation.
- Public product catalogue: HTTP 200, response shape and product fields.
- Safety invariant: `sales_enabled` must remain `false` until the owner explicitly approves a tested launch.

Desktop Chrome and Pixel 7 emulation run in CI. Tests are read-only: they do not sign in, create accounts, mine/claim HEC, open packs, place orders, call Stripe checkout, or change data.

## Configuration

Override the target for a staging deployment with `HECATE_MINER_BASE_URL`. Never point this suite at a payment-mutating or production-write test flow.

The suite intentionally does not test private EMPIRE/CARDS pages or authenticated user routes; those need separate test identities and a staging policy.
