import { Button, StatusBadge } from "@fleetpulse/ui";
import type { VehicleListState } from "./useVehicleList";
import type { VehicleRow } from "./vehicleRow";

export interface VehicleListViewProps {
  /** "cards" for the side panel of the live map, "table" for the Vehicles screen (Figma screens 4 and 11). */
  variant: "cards" | "table";
  state: VehicleListState;
  rows: VehicleRow[];
  onRetry: () => void;
  onSignIn: () => void;
}

const COLUMNS = ["Plate", "Model", "Device type", "Status", "Speed", "Last position"];

// View: only draws the state it receives from useVehicleList.
export function VehicleListView({ variant, state, rows, onRetry, onSignIn }: VehicleListViewProps) {
  if (state === "loading") {
    return <p className="fp-state" role="status">Loading vehicles…</p>;
  }
  if (state === "unauthorized") {
    return (
      <div className="fp-state" role="alert">
        <p>Your session expired.</p>
        <Button type="button" onClick={onSignIn}>
          Sign in again
        </Button>
      </div>
    );
  }
  if (state === "error") {
    return (
      <div className="fp-state" role="alert">
        <p>Could not load the vehicles.</p>
        <Button type="button" onClick={onRetry}>
          Retry
        </Button>
      </div>
    );
  }
  if (state === "empty") {
    return <p className="fp-state" role="status">No vehicles yet.</p>;
  }

  if (variant === "cards") {
    return (
      <ul className="fp-vehicle-cards">
        {rows.map((row) => (
          <li key={row.id} className="fp-vehicle-card">
            <span className="fp-vehicle-card__line">
              <strong>{row.plate}</strong>
              <StatusBadge status={row.status} />
            </span>
            <span className="fp-vehicle-card__line fp-vehicle-card__meta">
              <span>
                {row.model} · {row.speed}
              </span>
              <span>{row.lastPosition}</span>
            </span>
          </li>
        ))}
      </ul>
    );
  }

  return (
    <table className="fp-table">
      <caption className="fp-sr-only">Vehicles</caption>
      <thead>
        <tr>
          {COLUMNS.map((column) => (
            <th key={column} scope="col">
              {column}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row.id}>
            {/* data-label names each cell when the table becomes cards on phones. */}
            <td data-label="Plate">{row.plate}</td>
            <td data-label="Model">{row.model}</td>
            <td data-label="Device type">
              <span className="fp-tag">{row.deviceType}</span>
            </td>
            <td data-label="Status">
              <StatusBadge status={row.status} />
            </td>
            <td data-label="Speed">{row.speed}</td>
            <td data-label="Last position">{row.lastPosition}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
