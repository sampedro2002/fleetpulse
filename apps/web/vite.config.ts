import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// shortcut: dev-only proxy, add CORS/ALB routing when web and API are served from different origins
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      "/actuator": "http://localhost:8080",
      "/api": "http://localhost:8080",
    },
  },
});
