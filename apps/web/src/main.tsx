import { StrictMode, useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import { StatusBadge } from "@fleetpulse/ui/status-badge";
import { api } from "./api";

function App() {
  const [status, setStatus] = useState<string | null>(null);
  useEffect(() => {
    api.GET("/actuator/health").then(({ data }) => {
      if (data) setStatus(data.status);
    });
  }, []);
  return (
    <StrictMode>
      <main>
        <StatusBadge status={status ?? "—"} />
      </main>
    </StrictMode>
  );
}

createRoot(document.getElementById("root")!).render(<App />);
