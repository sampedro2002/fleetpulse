import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  // Local dev only: /api goes to the API, so the browser sees one origin and needs no CORS.
  // QA/PROD serve the page and /api behind the same host.
  server: { port: 5174, proxy: { "/api": process.env.API_URL ?? "http://localhost:8081" } },
  test: {
    environment: "jsdom",
    // lcov is imported by SonarCloud (FTW-131); text keeps the terminal readable.
    coverage: {
      provider: "v8",
      reporter: ["lcov", "text"],
      reportsDirectory: "coverage",
      include: ["src/**/*.{ts,tsx}"],
      exclude: ["src/**/*.test.{ts,tsx}", "src/**/*.spec.{ts,tsx}", "src/**/*.d.ts"],
    },
  },
});
