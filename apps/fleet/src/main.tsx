import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { AuthProvider } from "react-oidc-context";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { App } from "./App";
import { setApiBaseUrl } from "./api/httpClient";
import { loadConfig } from "./config/runtimeConfig";

async function bootstrap(): Promise<void> {
  // Runtime configuration is loaded before the first render.
  const config = await loadConfig();
  setApiBaseUrl(config.apiBaseUrl);

  const queryClient = new QueryClient();

  const origin = window.location.origin;
  const baseUrl = import.meta.env.BASE_URL; // "/app/"

  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <AuthProvider
        authority={`${config.keycloakUrl}/realms/${config.keycloakRealm}`}
        client_id={config.keycloakClientId}
        redirect_uri={origin + baseUrl + "callback"}
        post_logout_redirect_uri={origin + baseUrl}
        scope="openid profile email"
        onSigninCallback={() => {
          // Return to the app root with the query string removed.
          window.history.replaceState({}, document.title, origin + baseUrl);
        }}
      >
        <QueryClientProvider client={queryClient}>
          <App />
        </QueryClientProvider>
      </AuthProvider>
    </StrictMode>,
  );
}

void bootstrap();
