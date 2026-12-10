import "leaflet/dist/leaflet.css";
import { CircleMarker, MapContainer, TileLayer, Tooltip } from "react-leaflet";
import { MapLegend, VehicleMapState } from "@fleetpulse/ui";
import type { VehicleRow } from "../vehicles/vehicleRow";

const QUITO: [number, number] = [-0.18, -78.47];

type PlacedRow = VehicleRow & { position: [number, number] };

export interface LiveMapViewProps {
  rows: VehicleRow[];
  connected: boolean;
}

// View: one marker per vehicle that has reported; its state is shown with icon and text (FTW-65, NFR-05).
export function LiveMapView({ rows, connected }: LiveMapViewProps) {
  const placed = rows.filter((row): row is PlacedRow => row.position !== null);
  return (
    <section aria-label="Live map">
      <p role="status">{connected ? "Live" : "Reconnecting… positions refresh every 15 s"}</p>
      <MapContainer center={placed[0]?.position ?? QUITO} zoom={12} style={{ height: 420 }}>
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        {placed.map((row) => (
          <CircleMarker key={row.id} center={row.position} radius={8}>
            <Tooltip permanent>
              <VehicleMapState state={row.status === "online" ? "normal" : "no-signal"} label={row.plate} />
            </Tooltip>
          </CircleMarker>
        ))}
      </MapContainer>
      <MapLegend headingLevel="h3" />
    </section>
  );
}
