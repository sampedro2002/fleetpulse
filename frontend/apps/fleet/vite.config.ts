import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

// The Tauri CLI sets TAURI_ENV_PLATFORM when it runs `pnpm dev:tauri` or `pnpm build:qa|prod` (FTW-89).
const isTauri = Boolean(process.env.TAURI_ENV_PLATFORM);

export default defineConfig({
  // Web: served under /app/ by the fleet image and Caddy (FTW-47).
  // Tauri: the app is the root of its own origin (http://tauri.localhost/, FTW-89).
  base: isTauri ? "/" : "/app/",
  plugins: [react()],
  // Vite must not watch the Rust build output of src-tauri (FTW-25 spike, EBUSY on Windows).
  server: { watch: { ignored: ["**/src-tauri/**"] } },
  // Keep the Rust errors of `tauri dev` visible in the terminal.
  clearScreen: false,
  test: {
    environment: "jsdom",
    // lcov is imported by SonarCloud (FTW-131); text keeps the terminal readable.
    coverage: {
      provider: "v8",
      reporter: ["lcov", "text"],
      reportsDirectory: "coverage",
      include: ["src/**/*.{ts,tsx}"],
      exclude: ["src/**/*.test.{ts,tsx}", "src/**/*.spec.{ts,tsx}", "src/**/*.d.ts"],
      thresholds: { lines: 80 },
    },
  },
});
