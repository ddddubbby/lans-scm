# Sales outbound, return, and exchange query

Baseline sales outbound (`orders_sale_outinv`), sales return (`orders_sale_return`), and exchange (`orders_exchange`) records exist in the isolated MySQL database and respond to authenticated queries scoped by enterprise.

## Sub-features

- `sale-out-fixture` seeds paid parts (`CK20261210001`) and zero-price free gift (`CK20261215002`) outbound orders for tenant `9001` plus an isolated outbound order (`CK20261212999`) for tenant `9002`.
- `sale-return-fixture` seeds return order `TH20261216001` for tenant `9001`.
- `sale-exchange-fixture` seeds exchange order `HH20261218001` swapping `SN240655` to `SN240901` for tenant `9001`.

## How to get to it (user POV)

- Query `/api/saleOut/...`, `/api/saleReturn/...`, `/api/saleExchange/...` or downstream service document search endpoints while authenticated.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `doctor` reports `"healthy": true`.

- **Check outbound records in DB.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs sql --run-id <RUN_ID> --query "SELECT code, customerName, sum, enterpriseId FROM orders_sale_outinv ORDER BY id;"`. Returns `CK20261210001`, `CK20261215002` (9001) and `CK20261212999` (9002).
- **Check serial fixtures.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs sql --run-id <RUN_ID> --query "SELECT serialCode, goodsName, enterpriseId FROM task_serial_product ORDER BY id;"`. Returns `SN240655`, `sn 240888`, `SN240901` (9001) and `SN999001` (9002).

## Gotchas

- `order_item_saleinvout` has no `enterpriseId` column; queries joining items must always filter on parent `orders_sale_outinv.enterpriseId`.
