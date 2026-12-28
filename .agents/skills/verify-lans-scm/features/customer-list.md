# Customer archive list

Customer archive lets an authenticated user view their own enterprise's customer records in the web UI while keeping other enterprises' customers hidden.

## Sub-features

- `customer-list-render` loads tenant 9001 seeded customers in the browser.
- `customer-tenant-isolation` confirms tenant 9002 customers never appear for tenant 9001 users.
- `customer-db-match` verifies the browser view matches MySQL rows for enterprise 9001.

## How to get to it (user POV)

- Sign in as `admin`, then open `客户管理` -> `客户档案` (`#/customer/home`).

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.
- Seeded customers exist for enterprise `9001` (`杭州精衡仪器有限公司`, `宁波海通水产加工厂`, `苏州恒达食品配送中心`) and enterprise `9002` (`旁观客户电子有限公司`).

- **Drive browser view.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/baseline-login-and-customer.mjs`. The journey asserts `杭州精衡仪器有限公司` is visible and `旁观客户电子有限公司` has count `0`.
- **Cross-check MySQL.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs sql --run-id <RUN_ID> --query "SELECT id, name, enterpriseId FROM customer ORDER BY id;"`. Three rows belong to `9001` and one belongs to `9002`.
- **Inspect proof.** Open `/tmp/lans-scm-evidence-<RUN_ID>/02-customer-home.png` and `02-customer-home.aria.txt`.

## Gotchas

- Navigating directly to `#/customer/home` before login completes redirects to `#/login`. Always wait for the post-login hash transition first.
