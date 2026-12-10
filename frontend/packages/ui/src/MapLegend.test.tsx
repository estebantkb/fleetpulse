import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import { MapLegend } from "./MapLegend";
import { MAP_STATES } from "./VehicleMapState";

describe("MapLegend", () => {
  afterEach(cleanup);

  it("renders a landmark region and lists all map states with icon and text", () => {
    render(<MapLegend />);

    expect(screen.getByRole("region", { name: "Map legend" })).toBeDefined();
    const items = screen.getAllByRole("listitem");
    expect(items).toHaveLength(MAP_STATES.length);

    for (const { icon, text } of MAP_STATES) {
      expect(screen.getByText(text)).toBeDefined();
      expect(screen.getByText(icon).getAttribute("aria-hidden")).toBe("true");
    }
  });

  it("supports a custom title", () => {
    render(<MapLegend title="Vehicle states" />);

    expect(screen.getByRole("region", { name: "Vehicle states" })).toBeDefined();
  });
});
