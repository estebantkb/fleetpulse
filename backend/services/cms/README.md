# cms: headless CMS of the landing page (FTW-58)

Strapi 5 with the content model of the public landing page (ADR-006, Figma design of FTW-19).
The Astro landing (`frontend/apps/landing`, FTW-45) reads it at build time through the REST API.
Spec: [`docs/specs/FTW-58.md`](../../../docs/specs/FTW-58.md).

This is a Node.js service, not a Gradle project: it has its own `package.json` and
`package-lock.json` (npm) and is not part of the pnpm workspace.

## Content types

| Content type | Kind | REST endpoint (public, read only) | Landing block |
| --- | --- | --- | --- |
| Hero | single | `GET /api/hero?populate=*` | Headline, subtitle, *Sign in* and *Download the Android app* |
| Problem and solution | collection | `GET /api/problem-solutions?sort=order` | The three problems and how FleetPulse solves them |
| Plan | collection | `GET /api/plans?sort=order&populate=*` | Plan cards; `code` = `PERSONAL`, `FLEET`, `BUSINESS` (accounts table) |
| FAQ | collection | `GET /api/faqs?sort=order` | Frequently asked questions |
| Blog post | collection | `GET /api/blog-posts?sort=publishedAt:desc` | Blog list and `?filters[slug][$eq]=<slug>` for one post |

Components: `landing.call-to-action` (label and URL) and `landing.plan-feature`.
Every type uses **draft and publish**: the public API only returns published entries.
On start, `src/index.ts` grants the Public role `find` / `findOne` on these types (never write).

## QA and PROD are separate spaces

Each environment runs its own CMS against its own PostgreSQL (one RDS per environment, FTW-48),
in the `cms` schema, so its tables never mix with core-api. Editing QA never touches PROD.
Content moves from QA to PROD only by entering it again in PROD (or with `strapi transfer`
when the team decides to).

## Local development

```bash
cd backend/services/cms
npm ci
cp .env.example .env        # fill the secrets
npm run develop             # admin on http://localhost:1337/admin
```

`CMS_SEED` fills an empty CMS with starter content: `off`, `draft` (QA and PROD default, the
Product Owner reviews and publishes) or `published` (local only).

## Tests

```bash
npm test            # content model checks, no Strapi start (node:test)
npm run build
npm run test:envs   # starts a "QA" and a "PROD" CMS and checks that a QA edit leaves PROD unchanged
```
