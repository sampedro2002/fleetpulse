import { useState } from "react";
import { LoginView } from "./auth/LoginView";
import { useSession } from "./auth/useSession";
import { AppShell, TopBar, type Page } from "./shell/AppShell";
import { VehicleListView } from "./features/vehicles/VehicleListView";
import { useVehicleList } from "./features/vehicles/useVehicleList";

interface VehiclesPageProps {
  page: Page;
  accessToken: string;
  onSignIn: () => void;
}

function VehiclesPage({ page, accessToken, onSignIn }: VehiclesPageProps) {
  const { state, rows, retry } = useVehicleList(accessToken);
  const total = rows.length;
  const list = (
    <VehicleListView
      variant={page === "map" ? "cards" : "table"}
      state={state}
      rows={rows}
      onRetry={retry}
      onSignIn={onSignIn}
    />
  );

  if (page === "vehicles") {
    return (
      <>
        <TopBar title="Vehicles">
          <span className="fp-topbar__count">{total} vehicles</span>
        </TopBar>
        <div className="fp-content">{list}</div>
      </>
    );
  }
  // The live map is wired in the next commit of FTW-150.
  return (
    <>
      <TopBar title="Live map">
        <span className="fp-counter">
          <strong>{total}</strong> vehicles
        </span>
      </TopBar>
      <div className="fp-content">Live map — wiring in the next commit.</div>
    </>
  );
}

export function App() {
  const session = useSession();
  const [page, setPage] = useState<Page>("map");

  if (session.status === "loading") {
    return (
      <p className="fp-splash" role="status">
        Loading…
      </p>
    );
  }
  if (session.status !== "signedIn" || session.accessToken === null) {
    return <LoginView onSignIn={session.signIn} error={session.error} />;
  }

  return (
    <AppShell page={page} onNavigate={setPage} userName={session.userName} onSignOut={session.signOut}>
      <VehiclesPage page={page} accessToken={session.accessToken} onSignIn={session.signIn} />
    </AppShell>
  );
}
