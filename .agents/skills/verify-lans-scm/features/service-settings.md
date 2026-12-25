# Service settings

Service settings lets administrators configure processing measures (`needShip` / `needReturn` switches, rename, enable/disable) and up to 3 levels of problem tags with cascading parent disable status.

## Sub-features

- `measure-crud` adds, renames, toggles `需寄件`/`需返厂`, and disables/enables measures without altering existing orders' snapshots.
- `tag-tree-crud` manages a 3-level tag hierarchy with sibling uniqueness, depth limit enforcement, and cascading `随上级停用` display.
- `setting-permission` restricts writes to users whose role binds `ServiceSetting`.

## How to get to it (user POV)

- Sign in as `admin`, then open `服务管理` -> `服务设置` (`#/servicedesk/setting`).

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.

- **Drive settings in browser.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs` (covers the `settings` step: switch toggles, add/rename/disable measure, add child tag, disable parent tag and assert `随上级停用`, re-enable).
- **Verify API constraints.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>` (asserts sibling duplicate rejection, >20-char rejection, level-4 rejection, self/descendant cycle rejection, and `chenfang` 403 refusal).

## Gotchas

- Default 6 measures and 5 tags are lazily inserted on the enterprise's first `GET /serviceDict/list` call; do not pre-seed them in SQL.
