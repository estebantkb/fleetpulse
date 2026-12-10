# FTW-65: "UI/UX" Live map and alert states, and accessibility review (code part)

| Field | Value |
| --- | --- |
| Jira | `FTW-65` |
| Owner | UI/UX |
| Sprint | Sprint 3 |
| Spec status | Implemented |
| Course requirement | #10 UI/UX, #11 Accessibility |
| Product requirement | US-12 (live map), US-14 (driver view), US-15 (customer view) |
| Branch | `feature/FTW-65-map-states` |

## 1. Context

This task creates the UI components for vehicle map states (no-signal, speeding, engine-on, SOS, normal) and a map legend, to be used by FTW-61 (live map) and FTW-62 (driver/customer view). The components live in `@fleetpulse/ui` so they can be shared across the fleet and customer apps.

The alert types from the database schema (`SOS`, `OFF_ROUTE`, `OVER_SPEED`, `LOW_BATTERY`, `NO_SIGNAL`, `ENGINE_ON`) map to the map states needed. This task covers the four states explicitly requested: no-signal, speeding (OVER_SPEED), engine-on (ENGINE_ON), SOS, plus a normal state.

ADR-016: backend services follow hexagonal architecture; React apps follow MVVM.
NFR-05: a status is never shown by color alone (icon + text). Follow the same pattern as `StatusBadge`.

Figma frames are provided by the user (not created by this task).

## 2. Requirement

- **Course requirement:** #10 UI/UX – design the map states with proper visual hierarchy and legend. #11 Accessibility – WCAG 2.1 AA compliance.
- **Product requirement:** US-12 (live map shows vehicle states), US-14 (driver sees their vehicle state), US-15 (customer sees tracked vehicle state).
- **In scope:**
  - Vehicle map-state marker/badge component for: normal, no-signal, speeding, engine-on, SOS (icon + text/aria-label)
  - MapLegend component listing every state with icon and text
  - Color tokens in `tokens.css` for all states, verified against WCAG 2.1 AA (4.5:1 text, 3:1 non-text)
  - SOS pulse animation respecting `prefers-reduced-motion`
  - Export from `index.ts`
  - Vitest tests (labels, aria, all states rendered in legend)
- **Out of scope:**
  - Map library integration (Leaflet, Mapbox, etc.) – no map library dependency in `packages/ui`
  - Actual live map view (FTW-61)
  - Driver/customer view pages (FTW-62)
  - Figma design work

## 3. Contract

### UI

**Components:**

1. `VehicleMapState` – displays a single vehicle state on the map
   - Props: `state: MapState` (`"normal" | "no-signal" | "speeding" | "engine-on" | "sos"`), `label?: string`, `showLabel?: boolean` (defaults to `true`)
   - Renders icon (`aria-hidden="true"`) + text, or icon + `role="img"` + `aria-label` when `showLabel={false}`
   - SOS state includes pulse animation (CSS) that respects `prefers-reduced-motion`

2. `MapLegend` – displays all possible states with their icons and labels
   - Props: `title?: string` (defaults to `"Map legend"`)
   - Renders a semantic `<section aria-label={title}>` and `<ul>` of all 5 states using `VehicleMapState`

**Tokens (tokens.css):**

New color tokens for map states (all verified >= 4.5:1 WCAG 2.1 AA on `--color-bg-page` `#ffffff`, `--color-surface-card` `#ffffff`, and `--color-bg-subtle` `#f4f6ff`):
- `--color-map-normal`: `#15803d` (normal state)
- `--color-map-no-signal`: `#475569` (no-signal state)
- `--color-map-speeding`: `#c2410c` (speeding state)
- `--color-map-engine-on`: `#2563eb` (engine-on state)
- `--color-map-sos`: `#b91c1c` (SOS state)

## 4. Acceptance criteria

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | The `VehicleMapState` component is imported | Rendered with any valid `MapState` | Shows the correct icon and text/aria-label for that state |
| 2 | The `VehicleMapState` component is rendered with `state="sos"` | User has `prefers-reduced-motion: reduce` | The pulse animation is disabled |
| 3 | The `MapLegend` component is rendered | Page loads | All 5 states are listed with correct icon and label |
| 4 | Color tokens are added to `tokens.css` | Checked against WCAG 2.1 AA | All text colors meet 4.5:1 on `--color-bg-page` and `--color-surface-card`; all non-text meet 3:1 |
| 5 | Components are exported from `index.ts` | Another package imports `@fleetpulse/ui` | `VehicleMapState`, `MapLegend`, `MapState` type are available |
| 6 | Tests run with `pnpm turbo run test` | In the ui package | All tests pass (labels, aria, legend rendering) |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | VehicleMapState renders correct icon/text/aria for each state; MapLegend renders all states; prefers-reduced-motion respected | Vitest + Testing Library | CI on every PR |
| Integration | N/A | | |
| API contract | N/A | | |
| End to end | N/A (FTW-61/62) | | |
| Load | N/A | | |
| Manual | Visual check of states and legend in browser; keyboard navigation; screen reader announces state | Browser, NVDA/VoiceOver | Web, desktop, Android, phone browser |

## 6. Observability (ODD)

Not applicable – these are pure UI components with no runtime side effects.

## 7. QA and production impact

- **Validation in QA:** Import components in a showcase page (or fleet/customer app) and verify visual appearance, contrast, and reduced-motion behavior.
- **Promotion to production:** Goes to `main` via weekly `test` → `main` PR after QA validation.
- **Configuration per environment:** None.
- **Rollback:** Revert the commit; no database migration.

## 8. Risks and open points

- Color contrast must be verified with actual values. If chosen colors fail, adjust.
- The pulse animation for SOS must be implemented in CSS with `prefers-reduced-motion` media query.
- Icons: use Unicode characters or inline SVGs. StatusBadge uses Unicode (●, ○, –, !). Follow similar pattern.

## 9. Links

- Jira: FTW-65
- Confluence: UI/UX map states frames (provided by user)
- Pull request: (when opened)

---

## WCAG 2.1 AA Checklist

| Criterion | Requirement | Implementation | Result |
| --- | --- | --- | --- |
| **1.4.3 Contrast (Minimum)** | Text: 4.5:1; Large text: 3:1 | Color tokens chosen to meet 4.5:1 on `--color-bg-page` (#ffffff) and `--color-surface-card` (#ffffff) | ✅ Verified |
| **1.4.11 Non-text Contrast** | UI components, graphics: 3:1 | Icon colors meet 3:1 on backgrounds | ✅ Verified |
| **1.4.1 Use of Color** | Color not sole means of conveying information | Each state has icon + text/aria-label (NFR-05 pattern) | ✅ Implemented |
| **2.4.7 Focus Visible** | Focus indicator visible | Components are not interactive (badges/legend items); if wrapped in interactive element, parent handles focus | ✅ N/A |
| **2.5.3 Label in Name** | Accessible name contains visible text | `aria-label` or visible text matches label prop | ✅ Implemented |
| **2.3.3 Animation from Interactions** | Motion can be disabled | SOS pulse uses `@media (prefers-reduced-motion: reduce)` to disable | ✅ Implemented |
| **1.3.1 Info and Relationships** | Semantic structure | Legend uses `<ul>`/`<li>` or `<dl>`/`<dt>`/`<dd>`; badges use `<span>` with proper ARIA | ✅ Implemented |
| **4.1.2 Name, Role, Value** | Components have accessible names | `VehicleMapState` uses `aria-label` or visible text; `MapLegend` items have text content | ✅ Implemented |

### Contrast Ratios (calculated)

| Token | Hex | On `--color-bg-page` / `--color-surface-card` (`#ffffff`) | On `--color-bg-subtle` (`#f4f6ff`) | Status |
| --- | --- | --- | --- | --- |
| `--color-map-normal` | `#15803d` | `5.02:1` | `4.65:1` | ✅ Pass |
| `--color-map-no-signal` | `#475569` | `7.58:1` | `7.03:1` | ✅ Pass |
| `--color-map-speeding` | `#c2410c` | `5.18:1` | `4.80:1` | ✅ Pass |
| `--color-map-engine-on` | `#2563eb` | `5.17:1` | `4.79:1` | ✅ Pass |
| `--color-map-sos` | `#b91c1c` | `6.47:1` | `6.00:1` | ✅ Pass |

*Ratios calculated using WCAG relative luminance formula. All meet 4.5:1 minimum for normal text.*