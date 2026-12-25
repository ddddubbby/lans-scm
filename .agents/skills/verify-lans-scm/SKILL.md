---
name: verify-lans-scm
description: Launch an isolated local MySQL 8 + Spring Boot + Vite stack for lans-scm and drive real API and Playwright Chromium browser verification with persistent proof artifacts. Use whenever verifying backend endpoints, database migrations, tenant isolation, permissions, or Vue 3 UI journeys in lans-scm.
---

# Verify lans-scm

This skill runs an isolated full-stack verification environment for `lans-scm` (`lans-scm/scm` Java 17 Spring Boot backend + `lans-scm-web` Vue 3 Element Plus frontend + ephemeral MySQL 8) and drives it with real HTTP calls, SQL assertions, and Playwright Chromium browser interactions. Never substitute static lint checks for a live stack run.

All commands below run from the `lans-scm` repository root (`/Users/tapp/Desktop/Build/服务管理项目/lans-scm`).

## Launch

Start a fresh isolated instance with its own ephemeral MySQL 8 datadir, random free ports, idempotent DDL execution (including every `lans-scm/scm/sql/service-desk/*.sql` applied twice), seeded multi-tenant fixtures (`enterpriseId` 9001, 9002, 9003), real Spring Boot JAR (`--server.ssl.enabled=false`), and real Vite dev server proxying `/api` to the backend:

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs launch --run-id <RUN_ID>
```

Optional flags:
- `--skip-build` reuses an already-packaged `lans-scm/scm/target/scm-0.0.1-SNAPSHOT.jar` when backend code did not change.
- `--evidence-dir <ABS_PATH>` sets the proof output directory (defaults to `/tmp/lans-scm-evidence-<RUN_ID>`).

Ready means:
1. Ephemeral MySQL 8 answers `mysqladmin ping`, has `lans_scm_verify` initialized with `00_base_schema.sql`, `01_seed_data.sql`, and all `lans-scm/scm/sql/service-desk/*.sql` (applied twice).
2. Spring Boot answers `POST /login` with HTTP 200, `code: 200`, and a valid JWT `accessToken`.
3. Vite dev server serves the Vue shell at `http://127.0.0.1:<webPort>/` and proxies `/api/*` to `http://127.0.0.1:<backendPort>`.

Instance metadata and PIDs are stored in `/tmp/lans-scm-verify-<RUN_ID>/state.json`. Two runs with different `--run-id` values never share ports, sockets, or data directories.

## Doctor

Run this read-only check before driving journeys or whenever anything looks unexpected:

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs doctor --run-id <RUN_ID>
```

Doctor checks:
- MySQL, Spring Boot, and Vite PIDs from `state.json` are alive.
- Current `git rev-parse HEAD` matches the build revision recorded at launch.
- MySQL responds with at least 3 seeded enterprises.
- `POST /api/login` through Vite returns a real JWT and `GET /api/route/getRoutes` returns the route tree.

Do not drive an instance that `doctor` marks unhealthy, and never drive an instance that this run did not launch.

## Drive

### Real browser journey (Playwright Chromium)

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser \
  --run-id <RUN_ID> \
  --journey scripts/journeys/<journey-file>.mjs
```

Browser journeys run real Chromium against `http://127.0.0.1:<webPort>`, record every `console.error`, `pageerror`, HTTP `>= 400`, and JSON `code >= 500`, and fail automatically on uncaught page errors or 5xx API responses. Prefer accessible roles/names (`getByRole`, `getByPlaceholder`, `getByText`) and stable `data-testid` / `data-code` attributes over fragile CSS chains or coordinates.

### Real authenticated API call (through Vite proxy)

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs api \
  --run-id <RUN_ID> \
  --user admin \
  --method GET \
  --path /route/getRoutes
```

For POST requests pass `--json '{"key":"value"}'`. Note `lans-scm` uses raw JWT tokens in `Authorization` (no `Bearer ` prefix); the helper handles login automatically.

### Direct MySQL state assertion

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs sql \
  --run-id <RUN_ID> \
  --query "SELECT id, name, enterpriseId FROM customer WHERE enterpriseId = 9001;"
```

## Evidence

Proof artifacts are written to `/tmp/lans-scm-evidence-<RUN_ID>` (or `--evidence-dir`), strictly outside `/tmp/lans-scm-verify-<RUN_ID>` so teardown never deletes proof.

Proof standards:
- Drive real user paths (UI login, clicks, form submission, page reload) rather than internal state setters or test-only backdoors.
- Capture both the action result in the browser (full-page PNG screenshot + ARIA snapshot + journey result JSON) and persisted side effects (second read-only view or MySQL query).
- Verify negative paths with real accounts: cross-tenant read/write via `other_admin` (enterprise 9002), unauthorized menu access via `zhouting` (no ServiceDesk menus), and stale optimistic-lock `version` rejection.
- Never weaken assertions when a fixture precondition is missing; fix the seed or report the failure in the feature's `Gotchas`.

## Cleanup

Tear down only the processes started for `<RUN_ID>`:

```bash
node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs cleanup --run-id <RUN_ID>
```

Cleanup sends `SIGTERM` to the recorded Vite and Spring Boot process groups, cleanly shuts down MySQL via `mysqladmin shutdown` on its run socket, deletes `/tmp/lans-scm-verify-<RUN_ID>`, and preserves `/tmp/lans-scm-evidence-<RUN_ID>`. Never kill processes by name (`pkill`/`killall`).

## Helpers

- `scripts/control-lans-scm.mjs` — Executable Node 22 CLI (`launch`, `doctor`, `api`, `sql`, `browser`, `cleanup`).
- `schema/00_base_schema.sql` — Isolated MySQL 8 base tables derived from `qoder-feat-1` entities.
- `schema/01_seed_data.sql` — Multi-tenant fixtures (`9001` primary, `9002` isolation tenant, `9003` fresh zero-config tenant).
- `scripts/journeys/` — Executable Playwright browser journey modules.
- `features/README.md` — Maintained user-facing feature verification map. Read before driving features.
