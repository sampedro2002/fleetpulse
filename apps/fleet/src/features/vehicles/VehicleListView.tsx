import { Button } from "@fleetpulse/ui";
import type { VehicleListState, VehicleRow } from "./useVehicleListViewModel";

// Pure view (props only): accessible table with loading, empty and error-with-retry states.
export interface VehicleListViewProps {
  state: VehicleListState;
  rows: VehicleRow[];
  retry: () => void;
}

const COLUMNS = ["Plate", "Model", "Device type", "Online", "Speed (km/h)", "Last position"] as const;

export function VehicleListView({ state, rows, retry }: VehicleListViewProps) {
  if (state === "loading") {
    return (
      <p role="status" aria-busy="true">
        Loading vehicles…
      </p>
    );
  }

  if (state === "error") {
    return (
      <div role="alert">
        <p>Could not load vehicles.</p>
        <Button type="button" onClick={retry}>
          Retry
        </Button>
      </div>
    );
  }

  if (state === "empty") {
    return <p role="status">No vehicles.</p>;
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
          <tr key={row.plate}>
            <td>{row.plate}</td>
            <td>{row.model}</td>
            <td>{row.deviceType}</td>
            <td>{row.online}</td>
            <td>{row.speed ?? "—"}</td>
            <td>{row.lastPositionAt}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
