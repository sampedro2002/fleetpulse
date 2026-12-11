import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const originalFetch = globalThis.fetch;

describe("api", () => {
  let api: any;
  let fetchMock: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    fetchMock = vi.fn();
    globalThis.fetch = fetchMock;
    vi.resetModules();
    const mod = await import("./api");
    api = mod.api;
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
  });

  it("GET /actuator/health returns { status: 'UP' }", async () => {
    fetchMock.mockResolvedValueOnce(
      new Response(JSON.stringify({ status: "UP" }), { status: 200 })
    );
    const { data } = await api.GET("/actuator/health");
    expect(data).toEqual({ status: "UP" });
  });
});
