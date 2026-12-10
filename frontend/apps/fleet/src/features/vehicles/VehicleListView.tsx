import { Button, StatusBadge } from "@fleetpulse/ui";
import type { VehicleListState } from "./useVehicleList";
import type { VehicleRow } from "./vehicleRow";

export interface VehicleListViewProps {
  state: VehicleListState;
  rows: VehicleRow[];
  onRetry: () => void;
  onSignIn: () => void;
}

const COLUMNS = ["Plate", "Model", "Device type", "Status", "Speed", "Last position"];

// View: only draws the state it receives from useVehicleList.
export function VehicleListView({ state, rows, onRetry, onSignIn }: VehicleListViewProps) {
  if (state === "loading") {
    return <p role="status">Loading vehicles…</p>;
  }
  if (state === "unauthorized") {
    return (
      <div role="alert">
        <p>Your session expired.</p>
        <Button type="button" onClick={onSignIn}>
          Sign in again
        </Button>
      </div>
    );
  }
  if (state === "error") {
    return (
      <div role="alert">
        <p>Could not load the vehicles.</p>
        <Button type="button" onClick={onRetry}>
          Retry
        </Button>
      </div>
    );
  }
  if (state === "empty") {
    return <p role="status">No vehicles yet.</p>;
  }

  return (
    <table>
      <caption>Vehicles</caption>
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
            <td>{row.plate}</td>
            <td>{row.model}</td>
            <td>{row.deviceType}</td>
            <td>
              <StatusBadge status={row.status} />
            </td>
            <td>{row.speed}</td>
            <td>{row.lastPosition}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
