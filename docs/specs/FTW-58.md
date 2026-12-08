# FTW-58: CMS content models and acceptance of the landing page

| Field | Value |
| --- | --- |
| Jira | [FTW-58](https://brunosapedro123.atlassian.net/browse/FTW-58) |
| Owner | Daniel Tumbaco (Product Owner) |
| Sprint | Sprint 3 – Live Fleet Tracking |
| Spec status | Implemented (content model); landing acceptance pending FTW-45 |
| Course requirement | #6 PaaS (headless CMS) and #22 Astro |
| Product requirement | none (marketing site) |
| Branch | `feature/FTW-58-cms-content-models` |

## 1. Context

ADR-006 chose Astro with a headless CMS so the landing texts change without a new deploy.
The compose files of QA and PROD already declare a `cms` service on port 1337 with a
PostgreSQL connection (Strapi), but there was no CMS project and no content model.
Sequence: FTW-19 (Figma design, done) → **FTW-58** → FTW-45 (Astro landing).

## 2. Requirement

- **Course requirement:** #6 PaaS: the CMS is a managed content service the PO edits on their
  own; #22 Astro: the content model is what the Astro landing reads.
- **In scope:** Strapi 5 project in `backend/services/cms`; content types hero,
  problems/solutions, plans, FAQ and blog; public read-only access; one separate CMS per
  environment (QA and PROD); starter content; tests.
- **Out of scope:** the Astro pages that read the CMS (FTW-45), the CMS Docker image and its
  publication (FTW-123), and exposing the CMS admin panel on the internet (open point below).

## 3. Contract

REST API of Strapi 5, read only for the Public role, published entries only.

| Content type | Kind | Endpoint | Fields |
| --- | --- | --- | --- |
| `hero` | single | `GET /api/hero?populate=*` | `title`, `subtitle`, `signIn` and `downloadApp` (call to action: `label`, `url`), `image` |
| `problem-solution` | collection | `GET /api/problem-solutions?sort=order` | `order`, `problemTitle`, `problemText`, `solutionTitle`, `solutionText`, `icon` |
| `plan` | collection | `GET /api/plans?sort=order&populate=*` | `code` (`PERSONAL`, `FLEET`, `BUSINESS`), `name`, `order`, `description`, `monthlyPrice`, `currency`, `historyRetentionDays`, `highlighted`, `features[]` (`text`, `included`), `callToAction` |
| `faq` | collection | `GET /api/faqs?sort=order` | `order`, `question`, `answer`, `category` (`general`, `plans`, `devices`, `security`) |
| `blog-post` | collection | `GET /api/blog-posts` | `title`, `slug`, `excerpt`, `body` (blocks), `coverImage`, `author` |

Writes (`POST`, `PUT`, `DELETE`) need an admin user or an API token: anonymous calls get 403.

**Infrastructure:** `infra/compose.qa.yaml` and `infra/compose.prod.yaml` add to `cms`:
`DATABASE_SCHEMA=cms`, `CMS_SEED` and the Strapi secrets from new `CMS_*` variables of
`infra/.env` (documented in `infra/.env.example`). The secrets default to empty so the other
services keep deploying until the `web` profile is turned on.

## 4. Acceptance criteria

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | A CMS in QA and another in PROD | An editor changes the hero title in QA | QA serves the new title and PROD keeps the old one |
| 2 | The landing build | It calls the CMS without credentials | It gets the hero, three problems and solutions, the plans, the FAQ and the blog |
| 3 | An anonymous visitor | They send `POST /api/faqs` | The CMS answers 403 |
| 4 | An empty CMS in QA or PROD | It starts with `CMS_SEED=draft` | Starter content exists as drafts and nothing is public until the PO publishes it |
| 5 | The Astro landing of FTW-45 in QA and PROD | The PO reviews it | The PO signs the acceptance record below |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | Content types, components, plan codes against `schema.sql`, Public role read only, seed | `node:test` (`npm test`) | Local |
| Integration | Two CMS instances (QA and PROD) with their own database: public reads, 403 on write, a QA edit leaves PROD unchanged (criteria 1 to 3) | `npm run test:envs` | Local |
| Manual | Criteria 4 and 5 | Admin panel and landing | QA environment |

## 6. Observability (ODD)

On start the CMS logs `[FTW-58] Public read granted: …` when it adds permissions and
`[FTW-58] Seeded (<mode>): …` when it creates starter content. Strapi's `/_health` answers 204.

## 7. QA and production impact

- **Validation in QA:** set the `CMS_*` variables in `infra/.env`, start with
  `COMPOSE_PROFILES=web` once the image exists (FTW-123), publish the drafts, change a text and
  check that PROD does not change.
- **Configuration per environment:** different `CMS_*` secrets in QA and PROD; `CMS_SEED=draft`.
- **Rollback:** stop the `cms` service; its tables live only in the `cms` schema
  (`DROP SCHEMA cms CASCADE` removes them without touching core-api).

## 8. Risks and open points

- ADR-006 still says "Strapi or Contentful"; the compose files and this task use Strapi 5.
- The CMS admin panel is not routed by Caddy (`/admin` falls to the landing). Editors reach it
  through an SSH tunnel to port 1337 until the team decides how to expose it.
- Plan prices are placeholders (0 USD) until the PO sets them.

## 9. PO acceptance record

| Item | QA | PROD |
| --- | --- | --- |
| Content types match the Figma blocks of FTW-19 | ☐ | ☐ |
| Changing a text in the QA CMS does not change PROD | ☐ | ☐ |
| Astro landing of FTW-45 shows the CMS content | ☐ | ☐ |
| Date and signature of the Product Owner | | |

## 10. Links

- Jira: FTW-58, FTW-19, FTW-45
- ADR: ADR-006 (headless CMS), ADR-030 (repository layout)
- Pull request: to open from `feature/FTW-58-cms-content-models`
