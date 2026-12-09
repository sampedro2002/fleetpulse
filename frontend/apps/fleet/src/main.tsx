import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { AuthProvider } from "react-oidc-context";
import { App } from "./App";
import { oidcConfig } from "./auth/oidcConfig";
import { loadConfig } from "./config/runtimeConfig";
import { setApiBaseUrl } from "./services/apiClient";

async function start() {
  // The URLs of each environment are read before the first render (FTW-47 config.json).
  const config = await loadConfig();
  setApiBaseUrl(config.apiBaseUrl);

  const queryClient = new QueryClient();

  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <AuthProvider {...oidcConfig(config, window.location.origin, import.meta.env.BASE_URL)}>
        <QueryClientProvider client={queryClient}>
          <App />
        </QueryClientProvider>
      </AuthProvider>
    </StrictMode>,
  );
}

void start();
