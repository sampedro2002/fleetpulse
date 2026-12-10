# Multi-stage build for @fleetpulse/fleet (FTW-47).
# Build context: repository root.

FROM docker.io/library/node:24-alpine AS build
WORKDIR /workspace

RUN corepack enable

COPY pnpm-lock.yaml pnpm-workspace.yaml package.json turbo.json ./
COPY contracts ./contracts
COPY frontend/packages/ui ./frontend/packages/ui
COPY frontend/apps/fleet ./frontend/apps/fleet

# A filtered install skips the root devDependencies (turbo), so build with pnpm's own
# topological run: frontend/packages/ui first, then frontend/apps/fleet.
RUN pnpm install --frozen-lockfile --filter @fleetpulse/fleet... \
    && pnpm --filter @fleetpulse/fleet... run build

FROM docker.io/nginxinc/nginx-unprivileged:1.27.4-alpine AS runtime

ENV PUBLIC_API_URL="" \
    PUBLIC_KEYCLOAK_URL="" \
    PUBLIC_KEYCLOAK_REALM=fleetpulse \
    PUBLIC_KEYCLOAK_CLIENT_ID=fleetpulse-web \
    PUBLIC_SENTRY_DSN="" \
    PUBLIC_SENTRY_ENVIRONMENT=""

COPY --from=build /workspace/frontend/apps/fleet/dist /usr/share/nginx/html/app
COPY frontend/apps/fleet/nginx/default.conf.template /etc/nginx/templates/default.conf.template

EXPOSE 4173
