#!/usr/bin/env node
import { spawn, execFileSync } from "node:child_process";
import fs from "node:fs";
import net from "node:net";
import path from "node:path";
import crypto from "node:crypto";
import { createRequire } from "node:module";
import { fileURLToPath, pathToFileURL } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SKILL_DIR = path.resolve(__dirname, "..");
const REPO_ROOT = path.resolve(SKILL_DIR, "../../..");
const SCM_DIR = path.join(REPO_ROOT, "lans-scm", "scm");
const WEB_DIR = path.join(REPO_ROOT, "lans-scm-web");
const SCHEMA_DIR = path.join(SKILL_DIR, "schema");

const JAVA_HOME = process.env.JAVA_HOME || "/Users/tapp/.local/egg-verify/jdk-17.0.21.1+2/Contents/Home";
const MVN_BIN = process.env.MVN_BIN || "/Users/tapp/.m2/wrapper/dists/apache-maven-3.9.11/a2d47e15/bin/mvn";
const MYSQL_HOME = process.env.MYSQL_HOME || "/Users/tapp/.local/egg-verify/mysql-8.0.46-macos15-arm64";
const DB_NAME = "lans_scm_verify";

function parseArgs(argv) {
  const cmd = argv[0];
  const flags = {};
  for (let i = 1; i < argv.length; i++) {
    const a = argv[i];
    if (a.startsWith("--")) {
      const key = a.slice(2);
      const next = argv[i + 1];
      if (!next || next.startsWith("--")) {
        flags[key] = true;
      } else {
        flags[key] = next;
        i++;
      }
    }
  }
  return { cmd, flags };
}

function stateDirFor(runId) {
  return `/tmp/lans-scm-verify-${runId}`;
}

function stateFileFor(runId) {
  return path.join(stateDirFor(runId), "state.json");
}

function defaultEvidenceDir(runId) {
  return `/tmp/lans-scm-evidence-${runId}`;
}

function loadState(runId) {
  if (!runId) throw new Error("Missing --run-id");
  const file = stateFileFor(runId);
  if (!fs.existsSync(file)) throw new Error(`No verification instance found for run-id ${runId} (${file})`);
  return JSON.parse(fs.readFileSync(file, "utf8"));
}

function gitHead() {
  return execFileSync("git", ["-C", REPO_ROOT, "rev-parse", "HEAD"], { encoding: "utf8" }).trim();
}

function getFreePort() {
  return new Promise((resolve, reject) => {
    const srv = net.createServer();
    srv.unref();
    srv.on("error", reject);
    srv.listen(0, "127.0.0.1", () => {
      const { port } = srv.address();
      srv.close(() => resolve(port));
    });
  });
}

function isPidAlive(pid) {
  if (!pid) return false;
  try {
    process.kill(pid, 0);
    return true;
  } catch {
    return false;
  }
}

async function sleep(ms) {
  return new Promise(r => setTimeout(r, ms));
}

async function waitFor(label, fn, timeoutMs = 60000, intervalMs = 400) {
  const deadline = Date.now() + timeoutMs;
  let lastErr;
  while (Date.now() < deadline) {
    try {
      const res = await fn();
      if (res) return res;
    } catch (e) {
      lastErr = e;
    }
    await sleep(intervalMs);
  }
  throw new Error(`Timed out waiting for ${label}: ${lastErr ? lastErr.message : "condition remained false"}`);
}

function mysqlExec(socket, sql, db = DB_NAME, extraArgs = []) {
  const args = [`--socket=${socket}`, "-u", "root", ...extraArgs];
  if (db) args.push(db);
  return execFileSync(path.join(MYSQL_HOME, "bin", "mysql"), args, {
    input: sql,
    encoding: "utf8",
    maxBuffer: 20 * 1024 * 1024
  });
}

function findChromeExecutable() {
  const candidates = [
    process.env.CHROME_EXECUTABLE,
    "/Users/tapp/Library/Caches/ms-playwright/chromium-1228/chrome-mac-arm64/Google Chrome for Testing.app/Contents/MacOS/Google Chrome for Testing",
    "/Users/tapp/Library/Caches/ms-playwright/chromium-1200/chrome-mac-arm64/Google Chrome for Testing.app/Contents/MacOS/Google Chrome for Testing",
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
  ].filter(Boolean);
  for (const c of candidates) {
    if (fs.existsSync(c)) return c;
  }
  throw new Error("No Chromium or Google Chrome executable found. Set CHROME_EXECUTABLE.");
}

async function loadPlaywright() {
  const candidates = [
    process.env.PW_CORE,
    path.join(__dirname, "node_modules/playwright-core/index.mjs"),
    path.resolve(REPO_ROOT, "../doc/原型/交互原型-v2/最终/测试/node_modules/playwright-core/index.mjs")
  ].filter(Boolean);
  for (const p of candidates) {
    if (fs.existsSync(p)) {
      return await import(pathToFileURL(p).href);
    }
  }
  try {
    const req = createRequire(import.meta.url);
    return req("playwright-core");
  } catch {
    throw new Error("playwright-core not found. Set PW_CORE or install playwright-core.");
  }
}

async function httpJson(url, { method = "GET", headers = {}, body } = {}) {
  const opts = { method, headers: { ...headers } };
  if (body !== undefined) {
    opts.headers["Content-Type"] = "application/json";
    opts.body = typeof body === "string" ? body : JSON.stringify(body);
  }
  const resp = await fetch(url, opts);
  const text = await resp.text();
  let json = null;
  try {
    json = JSON.parse(text);
  } catch {
    json = { raw: text };
  }
  return { status: resp.status, ok: resp.ok, json, raw: text };
}

async function loginApi(baseUrl, username = "admin", password = "pass123") {
  const res = await httpJson(`${baseUrl}/api/login`, {
    method: "POST",
    body: { username, password }
  });
  if (res.status !== 200 || !res.json || res.json.code !== 200 || !res.json.data?.accessToken) {
    throw new Error(`Login failed for ${username}: HTTP ${res.status} body=${res.raw.slice(0, 300)}`);
  }
  return res.json.data;
}

async function cmdLaunch(flags) {
  const runId = flags["run-id"] || crypto.randomBytes(4).toString("hex");
  const dir = stateDirFor(runId);
  const evidenceDir = flags["evidence-dir"] || defaultEvidenceDir(runId);
  if (fs.existsSync(dir)) {
    throw new Error(`Run directory already exists: ${dir}. Pick a new --run-id or run cleanup first.`);
  }
  fs.mkdirSync(dir, { recursive: true });
  fs.mkdirSync(evidenceDir, { recursive: true });

  const mysqlPort = Number(flags["mysql-port"] || (await getFreePort()));
  const backendPort = Number(flags["backend-port"] || (await getFreePort()));
  const webPort = Number(flags["web-port"] || (await getFreePort()));
  const mysqlData = path.join(dir, "mysql-data");
  const mysqlSock = path.join(dir, "mysql.sock");
  const jarPath = path.join(SCM_DIR, "target", "scm-0.0.1-SNAPSHOT.jar");

  const env = {
    ...process.env,
    JAVA_HOME,
    PATH: `${path.join(JAVA_HOME, "bin")}:${path.join(MYSQL_HOME, "bin")}:${process.env.PATH}`
  };

  let mysqlPid = null;
  let backendPid = null;
  let webPid = null;

  try {
    if (!flags["skip-build"] || !fs.existsSync(jarPath)) {
      execFileSync(MVN_BIN, ["-f", path.join(SCM_DIR, "pom.xml"), "package", "-Dmaven.test.skip=true", "-q"], {
        env,
        stdio: "pipe"
      });
    }

    fs.mkdirSync(mysqlData, { recursive: true });
    execFileSync(
      path.join(MYSQL_HOME, "bin", "mysqld"),
      [
        "--initialize-insecure",
        `--datadir=${mysqlData}`,
        `--basedir=${MYSQL_HOME}`,
        `--log-error=${path.join(dir, "mysql-init.log")}`
      ],
      { env, stdio: "pipe" }
    );

    const mysqld = spawn(
      path.join(MYSQL_HOME, "bin", "mysqld"),
      [
        `--datadir=${mysqlData}`,
        `--basedir=${MYSQL_HOME}`,
        `--port=${mysqlPort}`,
        "--bind-address=127.0.0.1",
        `--socket=${mysqlSock}`,
        "--mysqlx=0",
        "--max-allowed-packet=67108864",
        `--log-error=${path.join(dir, "mysql.log")}`
      ],
      { env, detached: true, stdio: "ignore" }
    );
    mysqld.unref();
    mysqlPid = mysqld.pid;

    await waitFor("MySQL ping", () => {
      try {
        execFileSync(path.join(MYSQL_HOME, "bin", "mysqladmin"), [`--socket=${mysqlSock}`, "-u", "root", "ping", "--silent"], {
          env,
          stdio: "pipe"
        });
        return true;
      } catch {
        return false;
      }
    }, 30000);

    mysqlExec(mysqlSock, `CREATE DATABASE ${DB_NAME} DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`, null);
    mysqlExec(mysqlSock, fs.readFileSync(path.join(SCHEMA_DIR, "00_base_schema.sql"), "utf8"), DB_NAME);
    mysqlExec(mysqlSock, fs.readFileSync(path.join(SCHEMA_DIR, "01_seed_data.sql"), "utf8"), DB_NAME);

    // Automatically apply any service-desk DDL & menu seed SQL twice to prove idempotency
    const sdSqlDir = path.join(SCM_DIR, "sql", "service-desk");
    const appliedSql = [];
    if (fs.existsSync(sdSqlDir)) {
      const files = fs.readdirSync(sdSqlDir).filter(f => f.endsWith(".sql")).sort();
      for (const pass of [1, 2]) {
        for (const f of files) {
          mysqlExec(mysqlSock, fs.readFileSync(path.join(sdSqlDir, f), "utf8"), DB_NAME);
          if (pass === 1) appliedSql.push(f);
        }
      }
      // Also grant ServiceOrder menu to role_service (id=3) if menu exists so non-admin CS/tech tests work
      mysqlExec(
        mysqlSock,
        `INSERT INTO menu_role (menu_id, role_id)
         SELECT m.id, 3 FROM menu m
         WHERE m.name = 'ServiceOrder' AND m.deleteStatus = 0
           AND NOT EXISTS (SELECT 1 FROM menu_role mr WHERE mr.menu_id = m.id AND mr.role_id = 3);`,
        DB_NAME
      );
    }

    const backendLog = fs.openSync(path.join(dir, "backend.log"), "w");
    const backend = spawn(
      path.join(JAVA_HOME, "bin", "java"),
      [
        "-jar",
        jarPath,
        `--server.port=${backendPort}`,
        "--server.ssl.enabled=false",
        "--server.address=127.0.0.1",
        `--spring.datasource.url=jdbc:mysql://127.0.0.1:${mysqlPort}/${DB_NAME}?characterEncoding=utf-8&allowMultiQueries=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai`,
        "--spring.datasource.username=root",
        "--spring.datasource.password="
      ],
      { env, detached: true, stdio: ["ignore", backendLog, backendLog] }
    );
    backend.unref();
    fs.closeSync(backendLog);
    backendPid = backend.pid;

    await waitFor("Spring Boot login ready", async () => {
      if (!isPidAlive(backendPid)) {
        const log = fs.readFileSync(path.join(dir, "backend.log"), "utf8").slice(-1500);
        throw new Error(`Spring Boot exited early:\n${log}`);
      }
      const res = await httpJson(`http://127.0.0.1:${backendPort}/login`, {
        method: "POST",
        body: { username: "admin", password: "pass123" }
      });
      return res.status === 200 && res.json?.code === 200 && Boolean(res.json?.data?.accessToken);
    }, 60000, 500);

    const webLog = fs.openSync(path.join(dir, "web.log"), "w");
    const web = spawn(
      "pnpm",
      ["exec", "vite", "--host", "127.0.0.1", "--port", String(webPort), "--strictPort"],
      {
        cwd: WEB_DIR,
        env: { ...env, VITE_API_TARGET: `http://127.0.0.1:${backendPort}` },
        detached: true,
        stdio: ["ignore", webLog, webLog]
      }
    );
    web.unref();
    fs.closeSync(webLog);
    webPid = web.pid;

    await waitFor("Vite dev server ready", async () => {
      if (!isPidAlive(webPid)) {
        const log = fs.readFileSync(path.join(dir, "web.log"), "utf8").slice(-1500);
        throw new Error(`Vite exited early:\n${log}`);
      }
      const resp = await fetch(`http://127.0.0.1:${webPort}/`);
      if (!resp.ok) return false;
      const html = await resp.text();
      return html.includes("<div id=\"app\">") || html.includes("id=\"app\"");
    }, 45000, 400);

    const state = {
      runId,
      gitHead: gitHead(),
      startedAt: new Date().toISOString(),
      stateDir: dir,
      evidenceDir,
      dbName: DB_NAME,
      mysqlPort,
      mysqlSock,
      mysqlPid,
      backendPort,
      backendUrl: `http://127.0.0.1:${backendPort}`,
      backendPid,
      webPort,
      webUrl: `http://127.0.0.1:${webPort}`,
      webPid,
      appliedServiceDeskSql: appliedSql
    };
    fs.writeFileSync(stateFileFor(runId), JSON.stringify(state, null, 2));
    console.log(JSON.stringify(state, null, 2));
  } catch (err) {
    // Roll back started processes on launch failure
    for (const pid of [webPid, backendPid]) {
      if (pid && isPidAlive(pid)) {
        try { process.kill(-pid, "SIGTERM"); } catch { try { process.kill(pid, "SIGTERM"); } catch {} }
      }
    }
    if (mysqlPid && isPidAlive(mysqlPid)) {
      try {
        execFileSync(path.join(MYSQL_HOME, "bin", "mysqladmin"), [`--socket=${mysqlSock}`, "-u", "root", "shutdown"], { stdio: "ignore" });
      } catch {
        try { process.kill(mysqlPid, "SIGTERM"); } catch {}
      }
    }
    fs.rmSync(dir, { recursive: true, force: true });
    throw err;
  }
}

async function cmdDoctor(flags) {
  const state = loadState(flags["run-id"]);
  const currentHead = gitHead();
  const checks = {
    runId: state.runId,
    mysqlAlive: isPidAlive(state.mysqlPid),
    backendAlive: isPidAlive(state.backendPid),
    webAlive: isPidAlive(state.webPid),
    gitHeadMatches: state.gitHead === currentHead,
    expectedHead: state.gitHead,
    currentHead,
    dbEnterpriseCount: 0,
    loginOk: false,
    routeCount: 0,
    webUrl: state.webUrl,
    backendUrl: state.backendUrl,
    evidenceDir: state.evidenceDir
  };

  if (checks.mysqlAlive) {
    const out = mysqlExec(state.mysqlSock, "SELECT COUNT(*) FROM enterprise;", state.dbName, ["-N", "-B"]).trim();
    checks.dbEnterpriseCount = Number(out);
  }
  if (checks.webAlive && checks.backendAlive) {
    const auth = await loginApi(state.webUrl, "admin", "pass123");
    checks.loginOk = Boolean(auth.accessToken);
    const routesRes = await httpJson(`${state.webUrl}/api/route/getRoutes`, {
      headers: { Authorization: auth.accessToken }
    });
    checks.routeCount = Array.isArray(routesRes.json?.data) ? routesRes.json.data.length : 0;
  }

  const healthy =
    checks.mysqlAlive &&
    checks.backendAlive &&
    checks.webAlive &&
    checks.gitHeadMatches &&
    checks.dbEnterpriseCount >= 3 &&
    checks.loginOk &&
    checks.routeCount >= 1;

  console.log(JSON.stringify({ healthy, checks }, null, 2));
  if (!healthy) process.exit(1);
}

async function cmdApi(flags) {
  const state = loadState(flags["run-id"]);
  const user = flags.user || "admin";
  const password = flags.password || "pass123";
  const method = (flags.method || "GET").toUpperCase();
  const reqPath = flags.path;
  if (!reqPath) throw new Error("Missing --path");

  const auth = await loginApi(state.webUrl, user, password);
  const fullPath = reqPath.startsWith("/api/") ? reqPath : `/api${reqPath.startsWith("/") ? reqPath : `/${reqPath}`}`;
  const res = await httpJson(`${state.webUrl}${fullPath}`, {
    method,
    headers: { Authorization: auth.accessToken },
    body: flags.json ? JSON.parse(flags.json) : undefined
  });
  console.log(JSON.stringify({ status: res.status, data: res.json }, null, 2));
}

async function cmdSql(flags) {
  const state = loadState(flags["run-id"]);
  if (!flags.query) throw new Error("Missing --query");
  const out = mysqlExec(state.mysqlSock, flags.query, state.dbName, ["-B"]);
  process.stdout.write(out);
}

async function cmdBrowser(flags) {
  const state = loadState(flags["run-id"]);
  if (!flags.journey) throw new Error("Missing --journey <path-to-mjs>");
  const journeyPath = path.isAbsolute(flags.journey)
    ? flags.journey
    : path.resolve(SKILL_DIR, flags.journey);
  const evidenceDir = flags["evidence-dir"] || state.evidenceDir;
  fs.mkdirSync(evidenceDir, { recursive: true });

  const pw = await loadPlaywright();
  const chromium = pw.chromium || pw.default?.chromium;
  const executablePath = findChromeExecutable();
  const browser = await chromium.launch({
    headless: true,
    executablePath,
    args: ["--no-sandbox", "--disable-dev-shm-usage"]
  });

  const consoleErrors = [];
  const pageErrors = [];
  const failedRequests = [];
  const apiErrors = [];

  try {
    const context = await browser.newContext({ viewport: { width: 1440, height: 900 } });
    const page = await context.newPage();

    page.on("console", msg => {
      if (msg.type() === "error") consoleErrors.push(msg.text());
    });
    page.on("pageerror", err => {
      pageErrors.push(String(err));
    });
    page.on("response", async resp => {
      const url = resp.url();
      if (resp.status() >= 400) {
        failedRequests.push({ url, status: resp.status() });
      } else if (url.includes("/api/")) {
        try {
          const ct = resp.headers()["content-type"] || "";
          if (ct.includes("application/json")) {
            const body = await resp.json();
            if (body && typeof body.code === "number" && body.code >= 500) {
              apiErrors.push({ url, code: body.code, msg: body.msg });
            }
          }
        } catch {}
      }
    });

    const helpers = {
      httpJson,
      loginApi: (u, p) => loginApi(state.webUrl, u, p),
      sql: q => mysqlExec(state.mysqlSock, q, state.dbName, ["-N", "-B"]).trim(),
      async uiLogin(targetPage, username = "admin", password = "pass123") {
        await targetPage.goto(`${state.webUrl}/#/login`, { waitUntil: "networkidle" });
        await targetPage.locator('input[placeholder="账号"]').fill(username);
        await targetPage.locator('input[placeholder="密码"]').fill(password);
        await targetPage.getByRole("button", { name: "登录" }).click();
        await targetPage.waitForFunction(() => !location.hash.includes("/login"), { timeout: 20000 });
        await targetPage.waitForLoadState("networkidle");
      },
      async captureEvidence(targetPage, name) {
        const pngPath = path.join(evidenceDir, `${name}.png`);
        const ariaPath = path.join(evidenceDir, `${name}.aria.txt`);
        await targetPage.screenshot({ path: pngPath, fullPage: true });
        let aria = "";
        try {
          aria = await targetPage.locator("body").ariaSnapshot();
        } catch {
          aria = await targetPage.evaluate(() => document.body.innerText);
        }
        fs.writeFileSync(ariaPath, aria, "utf8");
        return { pngPath, ariaPath };
      },
      async newIsolatedPage(viewport = { width: 1440, height: 900 }) {
        const ctx = await browser.newContext({ viewport });
        const p = await ctx.newPage();
        p.on("console", msg => { if (msg.type() === "error") consoleErrors.push(msg.text()); });
        p.on("pageerror", err => { pageErrors.push(String(err)); });
        return { ctx, page: p };
      }
    };

    const mod = await import(pathToFileURL(journeyPath).href);
    const result = await mod.run({ page, context, browser, state, evidenceDir, helpers });

    const summary = {
      journey: path.basename(journeyPath),
      runId: state.runId,
      evidenceDir,
      consoleErrors,
      pageErrors,
      failedRequests,
      apiErrors,
      result
    };
    const reportPath = path.join(evidenceDir, `${path.basename(journeyPath, ".mjs")}.result.json`);
    fs.writeFileSync(reportPath, JSON.stringify(summary, null, 2));
    console.log(JSON.stringify(summary, null, 2));

    if (pageErrors.length > 0 || apiErrors.length > 0) {
      throw new Error(`Browser journey had runtime/API 5xx errors: pageErrors=${pageErrors.length}, apiErrors=${apiErrors.length}`);
    }
  } finally {
    await browser.close();
  }
}

async function cmdCleanup(flags) {
  const state = loadState(flags["run-id"]);
  const killGroup = pid => {
    if (!pid) return;
    try { process.kill(-pid, "SIGTERM"); } catch { try { process.kill(pid, "SIGTERM"); } catch {} }
  };

  killGroup(state.webPid);
  killGroup(state.backendPid);

  if (state.mysqlPid && isPidAlive(state.mysqlPid)) {
    try {
      execFileSync(
        path.join(MYSQL_HOME, "bin", "mysqladmin"),
        [`--socket=${state.mysqlSock}`, "-u", "root", "shutdown"],
        { stdio: "ignore", timeout: 10000 }
      );
    } catch {
      killGroup(state.mysqlPid);
    }
  }

  for (let i = 0; i < 20; i++) {
    if (!isPidAlive(state.webPid) && !isPidAlive(state.backendPid) && !isPidAlive(state.mysqlPid)) break;
    await sleep(250);
  }
  for (const pid of [state.webPid, state.backendPid, state.mysqlPid]) {
    if (isPidAlive(pid)) {
      try { process.kill(-pid, "SIGKILL"); } catch { try { process.kill(pid, "SIGKILL"); } catch {} }
    }
  }

  fs.rmSync(state.stateDir, { recursive: true, force: true });
  const evidencePreserved = fs.existsSync(state.evidenceDir);
  console.log(
    JSON.stringify(
      {
        cleaned: true,
        runId: state.runId,
        stateDirRemoved: !fs.existsSync(state.stateDir),
        evidenceDir: state.evidenceDir,
        evidencePreserved
      },
      null,
      2
    )
  );
}

const { cmd, flags } = parseArgs(process.argv.slice(2));
const handlers = {
  launch: cmdLaunch,
  doctor: cmdDoctor,
  api: cmdApi,
  sql: cmdSql,
  browser: cmdBrowser,
  cleanup: cmdCleanup
};

if (!cmd || !handlers[cmd]) {
  console.error("Usage: control-lans-scm.mjs <launch|doctor|api|sql|browser|cleanup> [--run-id <id>] ...");
  process.exit(2);
}

handlers[cmd](flags).catch(err => {
  console.error(err.stack || err.message);
  process.exit(1);
});
