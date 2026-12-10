import { Button } from "@fleetpulse/ui";
import { LoginView } from "./auth/LoginView";
import { useSession } from "./auth/useSession";
import { LiveMapView } from "./features/map/LiveMapView";
import { useLivePositions } from "./features/map/useLivePositions";
import { useVehicleList } from "./features/vehicles/useVehicleList";
import { VehicleListView } from "./features/vehicles/VehicleListView";

function VehiclesPage({ accessToken, onSignIn }: { accessToken: string; onSignIn: () => void }) {
  const vehicles = useVehicleList(accessToken);
  const connected = useLivePositions(accessToken, vehicles.rows.map((row) => row.id));
  return (
    <>
      {vehicles.state === "ready" && <LiveMapView rows={vehicles.rows} connected={connected} />}
      <VehicleListView state={vehicles.state} rows={vehicles.rows} onRetry={vehicles.retry} onSignIn={onSignIn} />
    </>
  );
}

export function App() {
  const session = useSession();

  if (session.status === "loading") {
    return <p role="status">Loading…</p>;
  }
  if (session.status !== "signedIn" || session.accessToken === null) {
    return <LoginView onSignIn={session.signIn} error={session.error} />;
  }

  return (
    <main>
      <header>
        <h1>FleetPulse Fleet</h1>
        <span>{session.userName}</span>{" "}
        <Button type="button" onClick={session.signOut}>
          Logout
        </Button>
      </header>
      <VehiclesPage accessToken={session.accessToken} onSignIn={session.signIn} />
    </main>
  );
}
