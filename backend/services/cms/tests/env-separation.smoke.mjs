// FTW-58 acceptance smoke test: "changing a text in the QA CMS does not affect PROD".
//
// Starts two CMS instances from the same build, one per environment, each with its own
// database (as QA and PROD do with their own PostgreSQL), seeds both, changes the hero title
// in QA only, and checks that PROD still serves the original title. Also checks that the
// landing content is publicly readable and not publicly writable.
//
// Needs a previous `npm run build`. Run with: npm run test:envs
import { spawn } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { mkdirSync, rmSync } from 'node:fs';
import { join } from 'node:path';

const root = join(import.meta.dirname, '..');
const tmp = join(root, '.tmp', 'env-smoke');
rmSync(tmp, { recursive: true, force: true });
mkdirSync(tmp, { recursive: true });

const secret = () => randomBytes(16).toString('base64');
const ENVS = { qa: 1338, prod: 1339 };
const children = [];

function start(name, port) {
  const child = spawn(process.execPath, [join(root, 'node_modules', '@strapi', 'strapi', 'bin', 'strapi.js'), 'start'], {
    cwd: root,
    env: {
      ...process.env,
      NODE_ENV: 'production',
      HOST: '127.0.0.1',
      PORT: String(port),
      DATABASE_CLIENT: 'sqlite',
      DATABASE_FILENAME: join('.tmp', 'env-smoke', `${name}.db`),
      CMS_SEED: 'published',
      APP_KEYS: `${secret()},${secret()}`,
      API_TOKEN_SALT: secret(),
      ADMIN_JWT_SECRET: secret(),
      TRANSFER_TOKEN_SALT: secret(),
      JWT_SECRET: secret(),
      ENCRYPTION_KEY: secret(),
      STRAPI_TELEMETRY_DISABLED: 'true',
    },
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  let log = '';
  child.stdout.on('data', (d) => (log += d));
  child.stderr.on('data', (d) => (log += d));
  child.on('exit', (code) => {
    if (code && !child.stopping) console.error(`[${name}] exited with ${code}\n${log}`);
  });
  children.push(child);
  return child;
}

async function waitHealthy(base) {
  for (let i = 0; i < 120; i++) {
    try {
      const res = await fetch(`${base}/_health`);
      if (res.status === 204 || res.ok) return;
    } catch {
      /* not up yet */
    }
    await new Promise((r) => setTimeout(r, 1000));
  }
  throw new Error(`${base} did not start in 120 s`);
}

async function json(url, init) {
  const res = await fetch(url, init);
  const body = await res.text();
  return { status: res.status, body: body ? JSON.parse(body) : null };
}

const results = [];
function check(label, ok, detail = '') {
  results.push({ label, ok });
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${label}${detail ? `  (${detail})` : ''}`);
}

async function adminToken(base) {
  // First admin of a fresh instance (test values that live only in this throwaway database).
  const password = `Smoke-${randomBytes(6).toString('hex')}A1`;
  const reg = await json(`${base}/admin/register-admin`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'smoke@fleetpulse.test', password, firstname: 'Smoke', lastname: 'Test' }),
  });
  if (reg.status !== 200 && reg.status !== 201) throw new Error(`register-admin ${reg.status}: ${JSON.stringify(reg.body)}`);
  const jwt = reg.body.data.token;
  const tok = await json(`${base}/admin/api-tokens`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${jwt}` },
    body: JSON.stringify({ name: 'smoke', type: 'full-access', lifespan: null }),
  });
  if (tok.status !== 201 && tok.status !== 200) throw new Error(`api-tokens ${tok.status}: ${JSON.stringify(tok.body)}`);
  return tok.body.data.accessKey;
}

try {
  for (const [name, port] of Object.entries(ENVS)) start(name, port);
  const qa = `http://127.0.0.1:${ENVS.qa}`;
  const prod = `http://127.0.0.1:${ENVS.prod}`;
  await Promise.all([waitHealthy(qa), waitHealthy(prod)]);

  // 1. Every content type answers publicly, in both environments.
  for (const [name, base] of [['qa', qa], ['prod', prod]]) {
    const hero = await json(`${base}/api/hero?populate=*`);
    check(`${name}: GET /api/hero is public`, hero.status === 200 && !!hero.body.data?.title);
    check(`${name}: hero has the Sign in button`, hero.body.data?.signIn?.label === 'Sign in');
    const ps = await json(`${base}/api/problem-solutions?sort=order`);
    check(`${name}: three problems and solutions`, ps.status === 200 && ps.body.data.length === 3);
    const plans = await json(`${base}/api/plans?sort=order&populate=features`);
    check(
      `${name}: plans PERSONAL, FLEET, BUSINESS`,
      plans.status === 200 && plans.body.data.map((p) => p.code).join() === 'PERSONAL,FLEET,BUSINESS'
    );
    const faqs = await json(`${base}/api/faqs`);
    check(`${name}: GET /api/faqs is public`, faqs.status === 200 && faqs.body.data.length > 0);
    const posts = await json(`${base}/api/blog-posts?filters[slug][$eq]=welcome-to-fleetpulse`);
    check(`${name}: blog post by slug`, posts.status === 200 && posts.body.data.length === 1);
    const write = await json(`${base}/api/faqs`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ data: { order: 9, question: 'x', answer: 'y', category: 'general' } }),
    });
    check(`${name}: anonymous POST /api/faqs is refused`, write.status === 403 || write.status === 401, `HTTP ${write.status}`);
  }

  // 2. Change the hero title in QA only.
  const before = (await json(`${prod}/api/hero`)).body.data.title;
  const token = await adminToken(qa);
  const newTitle = `QA only title ${Date.now()}`;
  const put = await json(`${qa}/api/hero`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ data: { title: newTitle } }),
  });
  check('qa: editor updates the hero title', put.status === 200, `HTTP ${put.status}`);
  const qaAfter = (await json(`${qa}/api/hero`)).body.data.title;
  const prodAfter = (await json(`${prod}/api/hero`)).body.data.title;
  check('qa: landing reads the new title', qaAfter === newTitle);
  check('prod: title unchanged after the QA edit', prodAfter === before, prodAfter);
} catch (err) {
  check('smoke test ran to the end', false, err.message);
} finally {
  for (const c of children) {
    c.stopping = true;
    c.kill();
  }
}

const failed = results.filter((r) => !r.ok).length;
console.log(`\n${results.length - failed}/${results.length} checks passed`);
process.exit(failed ? 1 : 0);
