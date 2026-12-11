import { useState } from "react";
import { LoginView } from "./auth/LoginView";
import { useSession } from "./auth/useSession";
import { AppShell, TopBar, type Page } from "./shell/AppShell";

interface PageContentProps {
  page: Page;
  accessToken: string;
  onSignIn: () => void;
}

// Placeholder for the vehicle list and live map, wired in FTW-150.
function PageContent({ page, accessToken, onSignIn }: PageContentProps) {
  return (
    <>
      <TopBar title="Vehicles">
        <span className="fp-topbar__count">— vehicles</span>
      </TopBar>
      <div className="fp-content">Select a vehicle…</div>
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
      <PageContent page={page} accessToken={session.accessToken} onSignIn={session.signIn} />
    </AppShell>
  );
}
