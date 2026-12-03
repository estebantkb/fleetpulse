import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

export default defineConfig({
  // Served under /app/ by the fleet image and Caddy (FTW-47).
  base: "/app/",
  plugins: [react()],
  test: {
    environment: "jsdom",
  },
});
