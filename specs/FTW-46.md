# FTW-46: Login with Keycloak and the vehicle list in apps/fleet

| Field | Value |
| --- | --- |
| Jira | [FTW-46](https://brunosapedro123.atlassian.net/browse/FTW-46) |
| Owner | Luis Tm (Frontend) |
| Sprint | Sprint 2 |
| Spec status | Approved |
| Course requirement | #2 React web frontend, #5 Security (Keycloak), #15 Architectures (MVVM) |
| Product requirement | none |
| Branch | `feature/FTW-46-login-vehicle-list` |

## 1. Context

`apps/fleet` is a placeholder. The Sprint 2 demo needs these two things:

- login with Keycloak (realm `fleetpulse`, public PKCE client `fleetpulse-web`)
- the vehicle list from `GET /api/v1/vehicles` (FTW-43)

The FTW-25 spike (`spikes/ftw-25/react-tauri`) tried TanStack Query and Zustand. ADR-016
asks for MVVM in the React apps.

## 2. Requirement

- **In scope:**
  - login, logout and the token sent to the API
  - the vehicle list with its loading, empty and error states
  - runtime configuration (shared contract below)
  - Vitest unit tests
- **Out of scope:**
  - the live map, forms and the design system (FTW-54, Sprint 3)
  - Tauri packaging (FTW-89)
  - the Docker image (FTW-47)

## 3. Contract

### Libraries

- `oidc-client-ts` and `react-oidc-context` for login: standard OIDC with PKCE S256, typed, not
  tied to the Keycloak server version, and reusable by Tauri with `fleetpulse-app`.
- `@tanstack/react-query` v5 for server data. Zustand is not needed yet.
- Dev dependencies: `vitest`, `@testing-library/react` and `jsdom`. The `test` script becomes
  `vitest run`.

### Base path

The app is served under `/app/`: Vite `base: "/app/"`, locally too. Caddy's `/` belongs to the
landing app. The Keycloak redirect URI is `<origin>/app/callback`.

- In `infra/keycloak/realm-fleetpulse.json`, update `fleetpulse-web.redirectUris` to `/app/callback`.
- Update `webOrigins` only if needed.

### Shared runtime config contract (FTW-46 reads it, FTW-47 serves it)

The app fetches `${import.meta.env.BASE_URL}config.json` (that is `/app/config.json`) with
`cache: "no-store"` before the first render. The file is optional:

```json
{ "apiBaseUrl": "https://qa.<domain>/api", "keycloakUrl": "https://qa.<domain>/auth",
  "keycloakRealm": "fleetpulse", "keycloakClientId": "fleetpulse-web" }
```

Each field is resolved in this order of precedence:

1. A valid value in `config.json`: a non-empty string, and URLs must pass `new URL()`.
2. `import.meta.env.VITE_API_BASE_URL`, `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM` or
   `VITE_KEYCLOAK_CLIENT_ID`.
3. A same-origin default: `${origin}/api`, `${origin}/auth`, `fleetpulse` or `fleetpulse-web`.

A 404, a network error or invalid JSON falls through and logs a warning. `apiBaseUrl` already
ends in `/api`, and the client calls `/v1/vehicles`. Never commit `public/config.json`.

### Files (MVVM)

All files are under `apps/fleet/`.

- `vite.config.ts`: `base: "/app/"` and `test: { environment: "jsdom" }`.
- `src/config/runtimeConfig.ts`: `loadConfig(): Promise<FleetConfig>` implements the contract
  above.
- `src/main.tsx`: awaits `loadConfig()`, then renders `AuthProvider` wrapping
  `QueryClientProvider` wrapping `App`. The `AuthProvider` settings are:
  - `authority = ${keycloakUrl}/realms/${keycloakRealm}`
  - `client_id = keycloakClientId`
  - `redirect_uri = origin + BASE_URL + "callback"`
  - `post_logout_redirect_uri = origin + BASE_URL`
  - `onSigninCallback` removes the query string with `history.replaceState`.
- Authentication:
  - `src/auth/useSessionViewModel.ts` returns
    `{ status, userName, roles, accessToken, signIn, signOut }`.
  - `src/auth/LoginView.tsx` is a pure view: the sign-in button and the error message.
- API client:
  - `src/api/httpClient.ts`: `apiGet<T>(path, token)` sends `Authorization: Bearer` and throws
    `ApiError{status}` on a non-2xx answer.
  - `src/api/vehicles.ts`: `fetchVehicles`.
  - `src/api/types.ts`: `Vehicle`, `Device` and `LiveState`, as in
    `packages/contracts/openapi.yaml`.
- Vehicle list feature:
  - `src/features/vehicles/useVehicleListViewModel.ts`:
    - It calls `useQuery({ queryKey: ["vehicles"], enabled: isAuthenticated })` with no retry on
      401, and a 401 triggers `signinRedirect()`.
    - It returns `{ state: "loading"|"error"|"empty"|"ready", rows, retry }`.
    - A pure `toRow()` maps each vehicle to a row:
      - `plate`, `model`, `deviceType`
      - `online` ("Online", "Offline", or "No data" when `live` is absent)
      - `speed` (km/h)
      - `lastPositionAt` (`Intl.DateTimeFormat`, or "Never reported")
  - `src/features/vehicles/VehicleListView.tsx`: a pure view (props only) with an accessible
    table and the loading, empty and error-with-retry states.
  - `src/features/vehicles/VehicleListScreen.tsx`: connects the view model to the view.
- `src/App.tsx`: shows `LoginView` when signed out. When signed in, it shows a header (user
  name and logout button) and `VehicleListScreen`. Use `@fleetpulse/ui` components where they
  fit.
- `apps/fleet/.env.example` (committed):
  - `VITE_API_BASE_URL=http://localhost:8081/api`
  - `VITE_KEYCLOAK_URL=http://localhost:8080`
  - `VITE_KEYCLOAK_REALM=fleetpulse`
  - `VITE_KEYCLOAK_CLIENT_ID=fleetpulse-web`

  Also add `.env.local` and `public/config.json` to `.gitignore`.

## 4. Acceptance criteria

| # | Given | When | Then |
| --- | --- | --- | --- |
| 1 | A user who is not signed in | They open `/app/` | The login view is shown |
| 2 | The login view | They sign in on Keycloak | They return to `/app/` signed in, and the query string is removed |
| 3 | A signed-in user | The list loads | A table of plate, model, device type, online, speed and last position time |
| 4 | An account with no vehicles | The list loads | The empty state |
| 5 | The API fails | The list loads | The error state with a Retry button |
| 6 | The API answers 401 | The list loads | Redirect to login |
| 7 | A signed-in user | They click Logout | Keycloak session ends and the login view returns |
| 8 | `config.json` is missing | The app starts | `VITE_*` values or same-origin defaults are used |

## 5. Test plan

| Level | What is tested | Tool | Where it runs |
| --- | --- | --- | --- |
| Unit | `runtimeConfig` precedence and the invalid-JSON fallback | Vitest | CI on every PR |
| Unit | `toRow()` with and without `live` | Vitest | CI on every PR |
| Unit | `VehicleListView` renders the four states | Vitest and Testing Library | CI on every PR |
| Manual | Criteria 1 to 7 against the local backend | Browser | Local, then QA |

Commands: `pnpm install`, then `pnpm turbo run lint test build`.

## 6. Observability (ODD)

Config fallback and API errors are logged with `console.warn` and `console.error`. Sentry
comes in Sprint 3 (FTW-63).

## 7. QA and production impact

- **Local run:**
  1. `docker compose -f infra/compose.yaml up -d`
  2. `./gradlew :backend:core-api:bootRun` on port 8081
  3. `pnpm --filter @fleetpulse/fleet dev`
  4. Open http://localhost:5173/app/
  - Locally the app calls core-api directly (this needs FTW-56 CORS). The local gateway shares
    host port 8081, so run one or the other.
- **Validation in QA:** criteria 1 to 7 at `https://qa.<domain>/app/`.
- **Configuration per environment:** served `config.json` (FTW-47). Live Keycloak realms need
  the `/app/callback` redirect URI added once in the admin console.
- **Rollback:** redeploy the previous fleet-app image tag.

## 8. Risks and open points

- `--import-realm` skips existing realms, so the realm JSON change only applies to fresh local
  Keycloak containers.

## 9. Links

- Jira: FTW-46 · Depends on FTW-41, FTW-43, FTW-56 · Next: FTW-47, FTW-89
