import { Button } from "@fleetpulse/ui";
import { useSessionViewModel } from "./auth/useSessionViewModel";
import { LoginView } from "./auth/LoginView";
import { VehicleListScreen } from "./features/vehicles/VehicleListScreen";

export function App() {
  const session = useSessionViewModel();

  if (session.status === "loading") {
    return <main aria-busy="true" />;
  }

  if (session.status !== "authenticated") {
    return <LoginView onSignIn={() => void session.signIn()} error={session.error} />;
  }

  return (
    <main>
      <header>
        <span>{session.userName}</span>
        <Button type="button" onClick={() => void session.signOut()}>
          Logout
        </Button>
      </header>
      <VehicleListScreen />
    </main>
  );
}
