# Keycloak 26 Operations & Secret Rotation (FTW-41)

Source of truth: Confluence `7.1 Keycloak, roles and permission matrix` (FTW-8) and `6.2 AWS cloud infrastructure and environments` (FTW-28).

## Realm configuration

The production-ready realm definition lives in `infra/keycloak/realm-fleetpulse.json`:

- **Realm:** `fleetpulse`
- **Roles:** `ACCOUNT_ADMIN`, `VEHICLE_OWNER`, `DRIVER`
- **Driver permission attribute:** `can_stop_engine_directly` (boolean, default `false`, mapped into access/ID tokens via `oidc-usermodel-attribute-mapper`)
- **Clients:**
  - `fleetpulse-web` — public, Authorization Code + PKCE (`S256`), redirects for local (`http://localhost:5173/callback`), QA (`https://qa.<domain>/callback`) and PROD (`https://<domain>/callback`)
  - `fleetpulse-backend` — confidential service account (`KEYCLOAK_BACKEND_SECRET` injected via `${env.KEYCLOAK_BACKEND_SECRET}`)
  - `fleetpulse-app` — public, Authorization Code + PKCE (`S256`) for Tauri desktop & Android (`tauri://localhost`, `http://localhost:1420/callback`, `fleetpulse://auth/callback`)
- **Security rules:**
  - `passwordPolicy`: min 8 characters, upper/lower/digit, not username, password history 3
  - `bruteForceProtected`: max 5 failures, 60s increment, 15m max lockout, 12h reset
  - Short-lived tokens: Access Token `300s` (5m), SSO Idle `1800s` (30m), SSO Max `36000s` (10h), refresh token rotation enabled (`revokeRefreshToken: true`, `refreshTokenMaxReuse: 0`)
- **No static users or `admin123`:** bootstrap admin uses `KC_BOOTSTRAP_ADMIN_PASSWORD` only; application users are never stored in `realm-fleetpulse.json`.

## QA / Production Compose configuration

In `infra/compose.qa.yaml` and `infra/compose.prod.yaml` (managed in the FTW-28/FTW-5 infrastructure branch), configure the `keycloak` service with production `start --import-realm` and the read-only realm mount:

```yaml
  keycloak:
    image: quay.io/keycloak/keycloak:26.0.8
    command: start --import-realm
    environment:
      KC_BOOTSTRAP_ADMIN_USERNAME: ${KEYCLOAK_ADMIN}
      KC_BOOTSTRAP_ADMIN_PASSWORD: ${KEYCLOAK_ADMIN_PASSWORD}
      KEYCLOAK_BACKEND_SECRET: ${KEYCLOAK_BACKEND_SECRET}
      FLEETPULSE_DOMAIN: ${FLEETPULSE_DOMAIN}
    volumes:
      - ./keycloak:/opt/keycloak/data/import:ro
```

## Rotating secrets on the server (FTW-41 checklist)

1. Generate new high-entropy random values (`openssl rand -base64 32`) in AWS Secrets Manager for:
   - `KEYCLOAK_ADMIN_PASSWORD` (and remove any temporary bootstrap `admin` password if rotated via Admin Console)
   - `KEYCLOAK_BACKEND_SECRET` (update both Keycloak client credentials for `fleetpulse-backend` and `core-api` / `api-gateway` secret env)
2. Never commit `.env` or plaintext secrets to Git; `.env.example` keeps `change-me` placeholders only.
3. Update the `fleetpulse-backend` client secret in Keycloak Admin Console (`Clients -> fleetpulse-backend -> Credentials -> Regenerate`) or re-import with the new `KEYCLOAK_BACKEND_SECRET` environment variable.
4. Restart `keycloak`, `api-gateway`, and `core-api` (`docker compose -f infra/compose.<env>.yaml up -d`) and verify OIDC discovery (`GET ${KEYCLOAK_PUBLIC_URL}/realms/fleetpulse/.well-known/openid-configuration`).

## Exporting the realm cleanly

To export updates made in Keycloak without leaking users or secrets:

```bash
docker exec fleetpulse-keycloak /opt/keycloak/bin/kc.sh export \
  --realm fleetpulse \
  --file /tmp/realm-fleetpulse.json \
  --users skip
docker cp fleetpulse-keycloak:/tmp/realm-fleetpulse.json infra/keycloak/realm-fleetpulse.json
```

After exporting, verify that `fleetpulse-backend.secret` is replaced with `${env.KEYCLOAK_BACKEND_SECRET}` and that no `users` block or plaintext secrets appear in the diff before committing.
