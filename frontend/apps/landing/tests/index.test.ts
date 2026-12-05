import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, it } from "vitest";

describe("landing index page", () => {
  it("includes the FleetPulse title and hero heading", () => {
    const html = readFileSync(resolve(import.meta.dirname, "../src/pages/index.astro"), "utf8");
    expect(html).toContain("<h1>FleetPulse</h1>");
    expect(html).toContain("<title>{title}</title>");
  });
});
