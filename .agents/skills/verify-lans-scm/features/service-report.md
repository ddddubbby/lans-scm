# Service monthly report

Monthly report calculates 7 live service metrics (total orders, quality, training, calibration, repair, paid parts, and repair duration), unclosed count, and clickable drill-down links for a chosen `YYYY-MM`.

## Sub-features

- `report-kpis` renders total orders, unclosed count/percentage, and average repair duration.
- `report-drilldown` drills from distribution bars into matching orders and from repair detail rows into order detail.
- `report-cross-month` attributes each non-voided return round's repair duration to the month of its latest `REPAIRED` record while excluding voided rounds and zero-price free parts.

## How to get to it (user POV)

- Sign in as `admin`, then open `服务管理` -> `统计报表` (`#/servicedesk/report`), and pick a month via `data-testid="report-month"`.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.

- **Drive report UI & drill-down.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs` (`report` step asserts `m-total`, paid-parts drill-down to the exact order, and repair row navigation).
- **Verify cross-month & exclusion math.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>` (asserts November-to-December repair round counted in December, voided round 2 excluded, free gift doc excluded from paid parts, and `chenfang` 403 refusal).

## Gotchas

- Report figures are recalculated live on every open; post-close corrections and doc unlinking immediately change historical month numbers.
