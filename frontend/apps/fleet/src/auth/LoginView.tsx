import { Button } from "@fleetpulse/ui";

export interface LoginViewProps {
  onSignIn: () => void;
  error?: string | null;
}

// View: only draws. The logic is in useSession.
export function LoginView({ onSignIn, error }: LoginViewProps) {
  return (
    <main>
      <h1>FleetPulse Fleet</h1>
      <p>Sign in with your FleetPulse account to see your vehicles.</p>
      <Button type="button" onClick={onSignIn}>
        Sign in
      </Button>
      {error ? <p role="alert">Sign in failed: {error}</p> : null}
    </main>
  );
}
