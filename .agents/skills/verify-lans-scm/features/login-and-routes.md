# Login and role-filtered routes

Login authenticates a user against the Spring Boot backend and MySQL user table, stores the JWT session in the browser, and loads the dynamic PureAdmin route tree filtered by the user's bound roles.

## Sub-features

- `login-ui` signs in via the account tab on `#/login` and enters the authenticated workspace.
- `routes-load` fetches `GET /api/route/getRoutes` with the raw JWT `Authorization` header.
- `auth-reject` rejects unauthenticated API calls with `code: 401`.

## How to get to it (user POV)

- Open `http://127.0.0.1:<webPort>/#/login` in a browser, enter username and password, and click `登录`.
- Send `POST /api/login` with JSON `{ "username", "password" }`.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `control-lans-scm.mjs doctor --run-id <RUN_ID>` reports `"healthy": true`.

- **Verify API login and routes.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs api --run-id <RUN_ID> --user admin --method GET --path /route/getRoutes`. Output shows `status: 200`, `code: 200`, and a non-empty `data` array containing `CustomerDir`.
- **Drive browser login.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/baseline-login-and-customer.mjs`. The browser leaves `#/login` and saves `01-after-login.png` and `01-after-login.aria.txt`.
- **Confirm proof persists.** Run `control-lans-scm.mjs cleanup --run-id <RUN_ID>` and confirm `/tmp/lans-scm-evidence-<RUN_ID>/01-after-login.png` still exists.

## Gotchas

- `lans-scm` expects the raw JWT in the `Authorization` header without a `Bearer ` prefix.
- Non-`role_sys` users fail login with `企业已过期` if `enterprise.expireTime` is null or in the past.
- Spring Boot enables SSL by default in `application.yml`; the launch helper disables SSL for isolated local runs via `--server.ssl.enabled=false`.
