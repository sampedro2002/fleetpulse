// Shared runtime configuration contract (FTW-46 reads it, FTW-47 serves it).
//
// The app fetches `${import.meta.env.BASE_URL}config.json` with `cache: "no-store"`
// before the first render. The file is optional. Each field is resolved in order:
//   1. a valid value in config.json (non-empty string; URLs must pass `new URL()`)
//   2. the matching VITE_* environment variable
//   3. a same-origin default
// A 404, a network error or invalid JSON falls through and logs a warning.

export interface FleetConfig {
  apiBaseUrl: string;
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakClientId: string;
}

const DEFAULT_KEYCLOAK_REALM = "fleetpulse";
const DEFAULT_KEYCLOAK_CLIENT_ID = "fleetpulse-web";

const API_BASE_URL_ENV = "VITE_API_BASE_URL";
const KEYCLOAK_URL_ENV = "VITE_KEYCLOAK_URL";
const KEYCLOAK_REALM_ENV = "VITE_KEYCLOAK_REALM";
const KEYCLOAK_CLIENT_ID_ENV = "VITE_KEYCLOAK_CLIENT_ID";

function warn(message: string, detail?: unknown): void {
  if (detail === undefined) {
    console.warn(`[runtimeConfig] ${message}`);
  } else {
    console.warn(`[runtimeConfig] ${message}`, detail);
  }
}

function isNonEmptyString(value: unknown): value is string {
  return typeof value === "string" && value.trim().length > 0;
}

function isValidUrl(value: string): boolean {
  try {
    new URL(value);
    return true;
  } catch {
    return false;
  }
}

function readEnv(name: string): string | undefined {
  const env = import.meta.env as unknown as Record<string, unknown> | undefined;
  const value = env?.[name];
  return typeof value === "string" ? value : undefined;
}

function baseUrl(): string {
  const base = import.meta.env?.BASE_URL;
  return isNonEmptyString(base) ? base : "/";
}

function configFileUrl(): string {
  const base = baseUrl();
  return `${base.endsWith("/") ? base : `${base}/`}config.json`;
}

function origin(): string {
  return typeof window !== "undefined" && typeof window.location?.origin === "string"
    ? window.location.origin
    : "";
}

interface FieldSpec {
  fileValue: unknown;
  envValue: string | undefined;
  fallback: string;
  validate: (value: string) => boolean;
  label: string;
}

function resolveField(spec: FieldSpec): string {
  if (spec.fileValue !== undefined) {
    if (isNonEmptyString(spec.fileValue) && spec.validate(spec.fileValue)) {
      return spec.fileValue;
    }
    warn(`ignoring invalid ${spec.label} in config.json`, spec.fileValue);
  }
  if (spec.envValue !== undefined) {
    if (isNonEmptyString(spec.envValue) && spec.validate(spec.envValue)) {
      return spec.envValue;
    }
    warn(`ignoring invalid ${spec.label} environment value`, spec.envValue);
  }
  return spec.fallback;
}

function alwaysValid(): boolean {
  return true;
}

export async function loadConfig(): Promise<FleetConfig> {
  let fileConfig: Record<string, unknown> = {};

  try {
    const response = await fetch(configFileUrl(), { cache: "no-store" });
    if (!response.ok) {
      throw new Error(`config.json request failed with status ${response.status}`);
    }
    const json: unknown = await response.json();
    if (json === null || typeof json !== "object" || Array.isArray(json)) {
      throw new Error("config.json must contain a JSON object");
    }
    fileConfig = json as Record<string, unknown>;
  } catch (error) {
    warn("could not load config.json; falling back to environment values or defaults", error);
  }

  const siteOrigin = origin();

  return {
    apiBaseUrl: resolveField({
      fileValue: fileConfig.apiBaseUrl,
      envValue: readEnv(API_BASE_URL_ENV),
      fallback: `${siteOrigin}/api`,
      validate: isValidUrl,
      label: "apiBaseUrl",
    }),
    keycloakUrl: resolveField({
      fileValue: fileConfig.keycloakUrl,
      envValue: readEnv(KEYCLOAK_URL_ENV),
      fallback: `${siteOrigin}/auth`,
      validate: isValidUrl,
      label: "keycloakUrl",
    }),
    keycloakRealm: resolveField({
      fileValue: fileConfig.keycloakRealm,
      envValue: readEnv(KEYCLOAK_REALM_ENV),
      fallback: DEFAULT_KEYCLOAK_REALM,
      validate: alwaysValid,
      label: "keycloakRealm",
    }),
    keycloakClientId: resolveField({
      fileValue: fileConfig.keycloakClientId,
      envValue: readEnv(KEYCLOAK_CLIENT_ID_ENV),
      fallback: DEFAULT_KEYCLOAK_CLIENT_ID,
      validate: alwaysValid,
      label: "keycloakClientId",
    }),
  };
}
