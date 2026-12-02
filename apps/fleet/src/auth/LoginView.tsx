import { Button } from "@fleetpulse/ui";

// Pure view: the sign-in button and the error message.
export interface LoginViewProps {
  onSignIn: () => void;
  error?: string | null;
}

export function LoginView({ onSignIn, error }: LoginViewProps) {
  return (
    <main>
      <h1>FleetPulse Fleet</h1>
      <p>Sign in to continue.</p>
      <Button type="button" onClick={onSignIn}>
        Sign in
      </Button>
      {error ? <p role="alert">{error}</p> : null}
    </main>
  );
}
