import { defineConfig } from "@playwright/test";

// FTW-70: the E2E flows run in a real browser against the Vite dev server.
// Keycloak, the API and the STOMP socket are mocked in the test, so no backend or QA is needed.
// The env values win over a local .env.local, so the app always calls the mocked URLs.
export default defineConfig({
  testDir: "e2e",
  testMatch: "*.e2e.ts",
  reporter: [["list"], ["html", { open: "never" }]],
  use: { baseURL: "http://localhost:5173/app/" },
  webServer: {
    command: "pnpm dev --port 5173 --strictPort",
    url: "http://localhost:5173/app/",
    env: {
      VITE_API_BASE_URL: "http://localhost:5173/api",
      VITE_KEYCLOAK_URL: "http://localhost:5173/auth",
      VITE_KEYCLOAK_REALM: "fleetpulse",
      VITE_KEYCLOAK_CLIENT_ID: "fleetpulse-web",
    },
  },
});
