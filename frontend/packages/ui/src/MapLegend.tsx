import { MAP_STATES, VehicleMapState } from "./VehicleMapState";

export interface MapLegendProps {
  /** Optional heading text. Defaults to "Map legend". */
  title?: string;
}

export function MapLegend({ title = "Map legend" }: MapLegendProps) {
  return (
    <section className="fp-map-legend" aria-label={title}>
      <h2 className="fp-map-legend__title">{title}</h2>
      <ul className="fp-map-legend__list">
        {MAP_STATES.map(({ state }) => (
          <li key={state} className="fp-map-legend__item">
            <VehicleMapState state={state} />
          </li>
        ))}
      </ul>
    </section>
  );
}
