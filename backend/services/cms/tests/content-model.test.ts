// FTW-58: checks the landing content model without starting Strapi.
// Run with: npm test (node:test, Node 24 strips the TypeScript types).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { PUBLIC_READ_ACTIONS } from '../src/bootstrap/public-permissions.ts';
import { SEED, seedModeFrom } from '../src/bootstrap/seed.ts';

const root = join(import.meta.dirname, '..');
const apiDir = join(root, 'src', 'api');

type Attribute = { type: string; required?: boolean; component?: string; enum?: string[] };
type Schema = { kind: string; info: { singularName: string }; options: { draftAndPublish: boolean }; attributes: Record<string, Attribute> };

const schema = (name: string): Schema =>
  JSON.parse(readFileSync(join(apiDir, name, 'content-types', name, 'schema.json'), 'utf8'));

const component = (uid: string) => {
  const [category, name] = uid.split('.');
  return JSON.parse(readFileSync(join(root, 'src', 'components', category, `${name}.json`), 'utf8'));
};

const EXPECTED = {
  hero: 'singleType',
  'problem-solution': 'collectionType',
  plan: 'collectionType',
  faq: 'collectionType',
  'blog-post': 'collectionType',
} as const;

test('the CMS has exactly the content types of FTW-58', () => {
  const found = readdirSync(apiDir).filter((d) => !d.startsWith('.')).sort();
  assert.deepEqual(found, Object.keys(EXPECTED).sort());
  for (const [name, kind] of Object.entries(EXPECTED)) {
    const s = schema(name);
    assert.equal(s.kind, kind, `${name} kind`);
    assert.equal(s.info.singularName, name);
    assert.equal(s.options.draftAndPublish, true, `${name} must use draft and publish`);
  }
});

test('every component used by a content type exists', () => {
  for (const name of Object.keys(EXPECTED)) {
    for (const attr of Object.values(schema(name).attributes)) {
      if (attr.type === 'component') assert.ok(component(attr.component!), attr.component);
    }
  }
});

test('plan codes match the plan column of the accounts table', () => {
  const sql = readFileSync(join(root, '..', '..', '..', 'infra', 'db', 'postgres', 'schema.sql'), 'utf8');
  const match = sql.match(/plan IN \(([^)]+)\)/);
  assert.ok(match, 'plan CHECK constraint not found in schema.sql');
  const dbPlans = match[1].split(',').map((s) => s.trim().replace(/'/g, '')).sort();
  assert.deepEqual([...schema('plan').attributes.code.enum!].sort(), dbPlans);
});

test('the Public role reads every content type and never writes', () => {
  for (const name of Object.keys(EXPECTED)) {
    assert.ok(PUBLIC_READ_ACTIONS.includes(`api::${name}.${name}.find` as never), `${name}.find`);
  }
  for (const action of PUBLIC_READ_ACTIONS) {
    assert.match(action, /\.(find|findOne)$/, `${action} is not read-only`);
  }
});

test('seed data fills every required field', () => {
  const check = (name: string, item: Record<string, unknown>) => {
    for (const [field, attr] of Object.entries(schema(name).attributes)) {
      if (attr.required && attr.type !== 'uid') {
        assert.notEqual(item[field], undefined, `${name}.${field} missing in seed`);
      }
    }
  };
  check('hero', SEED.hero);
  SEED.problemSolutions.forEach((i) => check('problem-solution', i));
  SEED.plans.forEach((i) => check('plan', i));
  SEED.faqs.forEach((i) => check('faq', i));
  SEED.blogPosts.forEach((i) => check('blog-post', i));
  assert.equal(SEED.problemSolutions.length, 3, 'the design has three problems and solutions');
});

test('CMS_SEED defaults to off', () => {
  assert.equal(seedModeFrom(undefined), 'off');
  assert.equal(seedModeFrom('yes'), 'off');
  assert.equal(seedModeFrom(' Draft '), 'draft');
  assert.equal(seedModeFrom('published'), 'published');
});
