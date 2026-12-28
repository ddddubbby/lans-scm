# Service settings

Service settings lets administrators configure processing measures (`needShip` / `needReturn` switches labelled `我方寄配件` / `客户返厂` in the header, mobile labels, aria-labels and toasts, rename, enable/disable) and up to 3 levels of problem tags with cascading parent disable status.

## Sub-features

- `measure-crud` adds, renames, toggles `我方寄配件` / `客户返厂`, and disables/enables measures without altering existing orders' snapshots. New measures can set both switches in the create editor (`new-need-ship`, `new-need-return`) and are sorted after existing siblings (`sort` = highest sibling + 1).
- `tag-tree-crud` manages a 3-level tag hierarchy with sibling uniqueness, depth limit enforcement, new siblings sorted last, and cascading parent disable status. Disabling asks for confirmation with the enabled descendant count (`N 个下级标签会一起停用，历史记录保留。`), while enabling is immediate; a tag disabled only by its parent shows `随上级停用` and hides its own stop/start button.
- `setting-permission` restricts writes to users whose role binds `ServiceSetting`.

## How to get to it (user POV)

- Sign in as `admin`, then open `服务管理` -> `服务设置` (`#/servicedesk/setting`).

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.

- **Drive settings in browser.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs` (covers the `settings` step: `客诉回访：我方寄配件` toggles, add/rename/disable measure with confirmation, add child tag, disable parent tag with `3 个下级标签` confirmation and assert `随上级停用` plus hidden child stop button, re-enable).
- **Verify API constraints.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>` (asserts sibling duplicate rejection, >20-char rejection, level-4 rejection, self/descendant cycle rejection, and `chenfang` 403 refusal).

## Gotchas

- Default 6 measures and 5 tags are lazily inserted on the enterprise's first `GET /serviceDict/list` call; do not pre-seed them in SQL.
- Stopping a measure also asks for confirmation; enabling any measure or tag does not.
