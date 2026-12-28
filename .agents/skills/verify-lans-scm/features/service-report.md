# Service monthly report

Monthly report calculates 7 live service metrics (total orders, quality, training, calibration, repair, paid parts, and repair duration), unclosed count, and clickable drill-down links for a chosen `YYYY-MM`.

## Sub-features

- `report-kpis` renders total orders (`当月新建`), unclosed count/percentage (`占当月新建 N%`), and average repair duration (`当月修好，共 N 轮`; `暂无数据` with no unit when there are no repaired rounds). The unclosed bar is folded into the KPI only; the distribution has five rows.
- `report-basis` shows visible statistical basis lines (`按新建月份统计，单张工单可同时命中多项`, `按修好月份统计，自然小时，共 N 轮`), paid-parts count as `N 起（共 M 件）`, and zero-count rows as muted non-clickable spans while keeping `data-testid`, `data-value` and `data-pct`.
- `report-month` uses a Chinese month picker (`YYYY年MM月`, future months disabled) with `上月` and `本月` quick buttons carrying `aria-pressed`.
- `report-drilldown` drills from non-zero distribution bars/KPIs into matching orders and from repair detail rows into order detail.
- `report-cross-month` attributes each non-voided return round's repair duration to the month of its latest `REPAIRED` record while excluding voided rounds and zero-price free parts.

## How to get to it (user POV)

- Sign in as `admin`, then open `服务管理` -> `统计报表` (`#/servicedesk/report`), and pick a month via `data-testid="report-month"` or the `上月` / `本月` buttons.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.

- **Drive report UI & drill-down.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs` (`report` step asserts `m-total`, `m-unclosed`, no `未关闭` distribution row, paid-parts drill-down to the exact order, and repair row navigation).
- **Verify cross-month & exclusion math.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>` (asserts November-to-December repair round counted in December, voided round 2 excluded, free gift doc excluded from paid parts, and `chenfang` 403 refusal).

## Gotchas

- Report figures are recalculated live on every open; post-close corrections and doc unlinking immediately change historical month numbers.
- Labels `质量问题` and `培训问题` match the wording written in correction records by the backend.
