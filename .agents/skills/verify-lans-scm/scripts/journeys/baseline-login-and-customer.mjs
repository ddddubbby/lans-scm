export async function run({ page, state, helpers }) {
  const steps = [];

  // 1. Login via real browser UI -> Vite /api/login -> Spring Boot -> MySQL
  await helpers.uiLogin(page, "admin", "pass123");
  steps.push({ step: "ui-login", url: page.url() });
  const afterLogin = await helpers.captureEvidence(page, "01-after-login");

  // 2. Navigate to Customer Archive through real sidebar / route and verify real MySQL rows render
  await page.goto(`${state.webUrl}/#/customer/home`, { waitUntil: "networkidle" });
  await page.getByText("杭州精衡仪器有限公司").waitFor({ state: "visible", timeout: 15000 });
  const customerVisible = await page.getByText("杭州精衡仪器有限公司").isVisible();
  const otherTenantLeak = await page.getByText("旁观客户电子有限公司").count();
  if (!customerVisible) throw new Error("Seeded tenant 9001 customer not rendered in browser");
  if (otherTenantLeak > 0) throw new Error("Cross-tenant leak: tenant 9002 customer appeared for tenant 9001");
  const customerSnap = await helpers.captureEvidence(page, "02-customer-home");
  steps.push({ step: "customer-home", customerVisible, otherTenantLeak });

  // 3. Cross-check real backend API and MySQL directly
  const auth = await helpers.loginApi("admin", "pass123");
  const routesRes = await helpers.httpJson(`${state.webUrl}/api/route/getRoutes`, {
    headers: { Authorization: auth.accessToken }
  });
  const dbCustomerCount = Number(helpers.sql("SELECT COUNT(*) FROM customer WHERE enterpriseId = 9001;"));
  if (dbCustomerCount !== 3) throw new Error(`Expected 3 customers for tenant 9001, got ${dbCustomerCount}`);

  steps.push({
    step: "api-and-db-cross-check",
    routesStatus: routesRes.status,
    routesCount: routesRes.json?.data?.length || 0,
    dbCustomerCount
  });

  return {
    passed: true,
    steps,
    artifacts: [afterLogin, customerSnap]
  };
}
