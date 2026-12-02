// Minimal HTTP client. `apiBaseUrl` ends in `/api`; callers pass `/v1/...` paths.

export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message?: string) {
    super(message ?? `API request failed with status ${status}`);
    this.name = "ApiError";
    this.status = status;
  }
}

let apiBaseUrl = "";

/** Set once at startup from the runtime configuration. */
export function setApiBaseUrl(baseUrl: string): void {
  apiBaseUrl = baseUrl.replace(/\/+$/, "");
}

export function getApiBaseUrl(): string {
  return apiBaseUrl;
}

function joinUrl(base: string, path: string): string {
  const trimmedBase = base.replace(/\/+$/, "");
  const trimmedPath = path.replace(/^\/+/, "");
  return `${trimmedBase}/${trimmedPath}`;
}

function isAbsoluteUrl(value: string): boolean {
  return /^https?:\/\//i.test(value);
}

export async function apiGet<T>(path: string, token: string): Promise<T> {
  const url = isAbsoluteUrl(path) ? path : joinUrl(apiBaseUrl, path);

  let response: Response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: {
        Accept: "application/json",
        Authorization: `Bearer ${token}`,
      },
    });
  } catch (cause) {
    console.error(`API request failed: GET ${url}`, cause);
    throw cause;
  }

  if (!response.ok) {
    console.error(`API request failed: GET ${url} -> ${response.status}`);
    throw new ApiError(response.status);
  }

  return (await response.json()) as T;
}
