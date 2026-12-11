import { StrictMode, useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import { StatusBadge, type Status } from "@fleetpulse/ui";
import { api } from "./api";

function App() {
  const [status, setStatus] = useState<Status | null>(null);
  useEffect(() => {
    api.GET("/actuator/health").then(({ data }) => {
      if (data) setStatus(data.status as Status);
    });
  }, []);
  return (
    <StrictMode>
      <main>
        <StatusBadge status={status ?? "no-data"} />
      </main>
    </StrictMode>
  );
}

createRoot(document.getElementById("root")!).render(<App />);
