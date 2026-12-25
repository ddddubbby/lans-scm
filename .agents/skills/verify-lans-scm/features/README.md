# lans-scm verification map

This directory is the maintained source for verifying user-facing behavior in `lans-scm` (Java 17 Spring Boot backend + Vue 3 Element Plus web client + MySQL 8). Read this index first, then follow the matching feature recipe.

## Baseline preconditions

- Launch an isolated stack via `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs launch --run-id <RUN_ID>`.
- Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs doctor --run-id <RUN_ID>` and require `"healthy": true` before driving any feature.
- Seeded accounts in tenant `9001`: `admin` (enterprise admin), `chenfang` / `liqiang` / `zhaolei` (service staff), `zhouting` (no service permissions). Password for all seeded accounts is `pass123`.
- Isolation tenant `9002`: `other_admin` / `pass123`. Zero-config tenant `9003`: `fresh_admin` / `pass123`.
- Never drive an instance not launched by this verification run.

## Driving conventions

- Drive browser behavior through `control-lans-scm.mjs browser --run-id <RUN_ID> --journey <file>`.
- Drive API checks through `control-lans-scm.mjs api --run-id <RUN_ID> ...`.
- Cross-check persisted database state through `control-lans-scm.mjs sql --run-id <RUN_ID> --query "..."`.
- Prefer ARIA roles, accessible names, placeholder labels, and `data-testid` / `data-code` over brittle CSS paths.
- Always run `control-lans-scm.mjs cleanup --run-id <RUN_ID>` after the run, including failed runs.

## Proof and skip reporting

- UI proof requires a full-page screenshot (`.png`), an ARIA snapshot (`.aria.txt`), and a structured journey result JSON with zero `pageErrors` and zero `apiErrors`.
- Mutation proof requires reloading or querying a second view plus confirming the row in MySQL.
- Negative security proofs must exercise real cross-tenant (`other_admin`) and unauthorized (`zhouting`) accounts.
- Never report a skipped entry point as verified via another path.

## Feature entry contract

Each feature file has an H1 title, a short user-visible summary paragraph, and exactly four H2 sections in order: `Sub-features`, `How to get to it (user POV)`, `Driving it with control-lans-scm`, and `Gotchas`.

## Features

- [Login and role-filtered routes](./login-and-routes.md) covers account login, JWT issuance, route tree retrieval, and unauthenticated rejection.
- [Customer archive list](./customer-list.md) covers viewing tenant-scoped customer records in the browser and verifying cross-tenant isolation.
- [Sales outbound, return, and exchange query](./sales-outbound-api.md) covers baseline sales document fixtures and real API reads used by downstream service document linking.
- [Service order workflow](./service-order-workflow.md) covers full ticket lifecycle, shipping and return-to-factory rounds, images, document linking, concurrency, and multi-tenant/permission isolation.
- [Service settings](./service-settings.md) covers measures, 3-level tag hierarchy, cascading disable, and lazy defaults.
- [Service monthly report](./service-report.md) covers live 7-metric calculation, cross-month repair duration, paid-parts filtering, and drill-down navigation.
