import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { loadConfig } from "./runtimeConfig";

const ENV_KEYS = [
  "VITE_API_BASE_URL",
  "VITE_KEYCLOAK_URL",
  "VITE_KEYCLOAK_REALM",
  "VITE_KEYCLOAK_CLIENT_ID",
] as const;

type FetchMock = ReturnType<typeof vi.fn>;

function jsonResponse(body: unknown, ok = true, status = 200) {
  return { ok, status, json: () => Promise.resolve(body) };
}

function stubFetch(response: unknown): FetchMock {
  const mock = vi.fn(() => Promise.resolve(response));
  vi.stubGlobal("fetch", mock);
  return mock;
}

describe("loadConfig", () => {
  beforeEach(() => {
    vi.spyOn(console, "warn").mockImplementation(() => undefined);
    for (const key of ENV_KEYS) vi.stubEnv(key, "");
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.unstubAllEnvs();
    vi.restoreAllMocks();
  });

  it("uses a valid config.json over environment variables", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "https://env.example.com/api");
    vi.stubEnv("VITE_KEYCLOAK_URL", "https://env.example.com/auth");
    vi.stubEnv("VITE_KEYCLOAK_REALM", "env-realm");
    vi.stubEnv("VITE_KEYCLOAK_CLIENT_ID", "env-client");
    const fetchMock = stubFetch(
      jsonResponse({
        apiBaseUrl: "https://qa.example.com/api",
        keycloakUrl: "https://qa.example.com/auth",
        keycloakRealm: "fleetpulse",
        keycloakClientId: "fleetpulse-web",
      }),
    );

    const config = await loadConfig();

    expect(config).toEqual({
      apiBaseUrl: "https://qa.example.com/api",
      keycloakUrl: "https://qa.example.com/auth",
      keycloakRealm: "fleetpulse",
      keycloakClientId: "fleetpulse-web",
    });
    // fetched with no-store before render, at the shared contract location
    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(String(url)).toMatch(/config\.json$/);
    expect(init).toMatchObject({ cache: "no-store" });
  });

  it("falls back per field to environment variables when config.json fields are missing or invalid", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "https://env.example.com/api");
    vi.stubEnv("VITE_KEYCLOAK_URL", "https://env.example.com/auth");
    vi.stubEnv("VITE_KEYCLOAK_REALM", "env-realm");
    vi.stubEnv("VITE_KEYCLOAK_CLIENT_ID", "env-client");
    stubFetch(
      jsonResponse({
        apiBaseUrl: "", // invalid: empty
        keycloakUrl: "not a url", // invalid: fails new URL()
        keycloakRealm: 42, // invalid: not a string
        // keycloakClientId missing
      }),
    );

    const config = await loadConfig();

    expect(config).toEqual({
      apiBaseUrl: "https://env.example.com/api",
      keycloakUrl: "https://env.example.com/auth",
      keycloakRealm: "env-realm",
      keycloakClientId: "env-client",
    });
  });

  it("uses environment variables when config.json is missing (404)", async () => {
    vi.stubEnv("VITE_API_BASE_URL", "http://localhost:8081/api");
    vi.stubEnv("VITE_KEYCLOAK_URL", "http://localhost:8080");
    vi.stubEnv("VITE_KEYCLOAK_REALM", "fleetpulse");
    vi.stubEnv("VITE_KEYCLOAK_CLIENT_ID", "fleetpulse-web");
    stubFetch(jsonResponse(null, false, 404));

    const config = await loadConfig();

    expect(config).toEqual({
      apiBaseUrl: "http://localhost:8081/api",
      keycloakUrl: "http://localhost:8080",
      keycloakRealm: "fleetpulse",
      keycloakClientId: "fleetpulse-web",
    });
    expect(console.warn).toHaveBeenCalled();
  });

  it("uses same-origin defaults when config.json is missing and no environment is set", async () => {
    stubFetch(jsonResponse(null, false, 404));

    const config = await loadConfig();

    expect(config.apiBaseUrl).toBe(`${window.location.origin}/api`);
    expect(config.keycloakUrl).toBe(`${window.location.origin}/auth`);
    expect(config.keycloakRealm).toBe("fleetpulse");
    expect(config.keycloakClientId).toBe("fleetpulse-web");
  });

  it("falls through and warns on invalid JSON", async () => {
    stubFetch({ ok: true, status: 200, json: () => Promise.reject(new SyntaxError("Unexpected token")) });

    const config = await loadConfig();

    expect(config.apiBaseUrl).toBe(`${window.location.origin}/api`);
    expect(config.keycloakUrl).toBe(`${window.location.origin}/auth`);
    expect(config.keycloakRealm).toBe("fleetpulse");
    expect(config.keycloakClientId).toBe("fleetpulse-web");
    expect(console.warn).toHaveBeenCalled();
  });

  it("falls through and warns on a network error", async () => {
    vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("network down"))));

    const config = await loadConfig();

    expect(config.keycloakRealm).toBe("fleetpulse");
    expect(console.warn).toHaveBeenCalled();
  });

  it("rejects a non-object config.json body", async () => {
    stubFetch(jsonResponse("hello"));

    const config = await loadConfig();

    expect(config.keycloakRealm).toBe("fleetpulse");
    expect(console.warn).toHaveBeenCalled();
  });
});
