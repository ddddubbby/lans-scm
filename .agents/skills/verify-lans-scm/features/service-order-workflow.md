# Service order workflow

Service orders let customer service staff and technicians create, assign, track shipping and return-to-factory logistics, attach images, link ERP documents, close with summary/tags, and append post-close corrections.

## Sub-features

- `order-create` creates an order from customer archive or free text, normalizes serial codes, auto-fills product info, warns on open duplicate orders, and supports image attachments.
- `order-assign-todo` transfers ownership, updates the sidebar todo badge, and enforces assignee-only operations.
- `order-logistics` supports multi-round shipping (with overdue detection) and 5-node return-to-factory tracking (including walk-in drop-off, self-pickup, correction re-logging, and round voiding).
- `order-doc-link` links and unlinks enterprise-scoped sales outbound, return, and exchange documents with single-owner uniqueness.
- `order-close-correct` closes orders with required summary/tag and permits post-close audited corrections by assignee or admin.
- `order-concurrency-isolation` rejects stale optimistic-lock `version` submits without extra records and enforces strict enterprise and menu permission isolation.

## How to get to it (user POV)

- Sign in as `admin` or `chenfang`, then open `服务管理` -> `服务工单` (`#/servicedesk/order`).
- Click `+ 新建工单` to open the creation drawer, or click any order code row to open `#/servicedesk/order?id=<id>`.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `control-lans-scm.mjs doctor --run-id <RUN_ID>` reports `"healthy": true`.

- **Run full browser E2E journey.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs`. Verifies order creation, duplicate warning, assignment, todo badge, shipping/return rounds, image upload & lightbox, dirty-leave guard, summary/close, post-close correction, doc link/unlink, two-tab optimistic lock conflict, responsive widths (`1440`/`1280`/`768`/`390`) with zero overflow, and `zhouting` zero-access isolation.
- **Run API & concurrency stress proof.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>`. Verifies 6-image upload/readback, 6-way concurrent optimistic-lock race, 2-way concurrent doc-link race, fresh-tenant lazy dictionary init, cross-tenant `other_admin` refusal, and `zhouting` HTTP 200 `code=403` / `todoCount=0`.

## Gotchas

- `service-desk-e2e.mjs` and `service-desk-api.mjs` both mutate tenant `9001` order data; run each against a fresh `--run-id` instance.
- `zhouting` has no `ServiceOrder` menu bound and must never issue `/serviceOrder/todoCount`.
