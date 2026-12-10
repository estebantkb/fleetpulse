import type { ReactNode } from "react";
import logo from "../assets/logo.svg";
import mapIcon from "../assets/map.svg";
import truckIcon from "../assets/truck.svg";

export type Page = "map" | "vehicles";

// Only the sections that already exist; the others of the Figma menu come with their tasks.
const PAGES = [
  { id: "map", label: "Live map", icon: mapIcon },
  { id: "vehicles", label: "Vehicles", icon: truckIcon },
] as const;

export interface AppShellProps {
  page: Page;
  onNavigate: (page: Page) => void;
  userName: string | null;
  onSignOut: () => void;
  children: ReactNode;
}

// View: side menu of the Figma operator app (FTW-135); on phones it becomes a bottom bar.
export function AppShell({ page, onNavigate, userName, onSignOut, children }: AppShellProps) {
  const initials = (userName ?? "")
    .split(" ")
    .map((word) => word.charAt(0))
    .join("")
    .slice(0, 2)
    .toUpperCase();
  return (
    <div className="fp-shell">
      <nav className="fp-sidebar" aria-label="Main">
        <span className="fp-sidebar__brand">
          <img className="fp-sidebar__logo" src={logo} alt="" width={32} height={32} />
          FleetPulse
        </span>
        <ul className="fp-sidebar__nav">
          {PAGES.map(({ id, label, icon }) => (
            <li key={id}>
              <button
                type="button"
                className="fp-nav-item"
                aria-current={page === id ? "page" : undefined}
                onClick={() => onNavigate(id)}
              >
                {/* The Figma icon is a mask, so it takes the text color of the item. */}
                <span className="fp-nav-item__icon" style={{ maskImage: `url("${icon}")` }} aria-hidden="true" />
                {label}
              </button>
            </li>
          ))}
        </ul>
        <div className="fp-sidebar__user">
          <span className="fp-avatar" aria-hidden="true">
            {initials}
          </span>
          <span className="fp-sidebar__name">{userName}</span>
          <button type="button" className="fp-nav-item fp-sidebar__logout" onClick={onSignOut}>
            Logout
          </button>
        </div>
      </nav>
      <main className="fp-main">{children}</main>
    </div>
  );
}

export function TopBar({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <header className="fp-topbar">
      <h1 className="fp-topbar__title">{title}</h1>
      <div className="fp-topbar__meta">{children}</div>
    </header>
  );
}
