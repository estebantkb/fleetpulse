import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import { VehicleMapState } from "./VehicleMapState";

describe("VehicleMapState", () => {
  afterEach(cleanup);

  it.each([
    ["normal", "●", "Normal"],
    ["no-signal", "○", "No signal"],
    ["speeding", "▲", "Speeding"],
    ["engine-on", "▶", "Engine on"],
    ["sos", "!", "SOS"],
  ] as const)("renders class, icon and text for %s", (state, icon, text) => {
    const { container } = render(<VehicleMapState state={state} />);
    const marker = container.firstElementChild!;

    expect(marker.className).toBe(`fp-map-state fp-map-state--${state}`);
    expect(marker.textContent).toBe(`${icon}${text}`);
    expect(screen.getByText(icon).getAttribute("aria-hidden")).toBe("true");
  });

  it("supports a custom label while hiding the decorative icon", () => {
    render(<VehicleMapState state="speeding" label="115 km/h" />);

    expect(screen.getByText("115 km/h")).toBeDefined();
    expect(screen.getByText("▲").getAttribute("aria-hidden")).toBe("true");
  });

  it("provides an accessible aria-label when showLabel is false", () => {
    render(<VehicleMapState state="sos" showLabel={false} label="Vehicle SOS alert" />);

    const marker = screen.getByRole("img", { name: "Vehicle SOS alert" });
    expect(marker.textContent).toBe("!");
    expect(screen.getByText("!").getAttribute("aria-hidden")).toBe("true");
  });

  it("disables the SOS pulse animation under prefers-reduced-motion", () => {
    const css = readFileSync(resolve(import.meta.dirname, "components.css"), "utf8");

    expect(css).toMatch(/@media\s*\(prefers-reduced-motion:\s*reduce\)\s*\{[\s\S]*\.fp-map-state--sos\s*\{[\s\S]*animation:\s*none/);
  });
});
