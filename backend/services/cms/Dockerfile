# FleetPulse CMS (Strapi 5) - FTW-58.
# Build from the repository root, like the Java services:
#   docker build -f backend/services/cms/Dockerfile -t fleetpulse-cms:local .
# Debian slim (glibc) so better-sqlite3 and sharp use their prebuilt binaries.

FROM node:22-slim AS build
WORKDIR /opt/app
COPY backend/services/cms/package.json ./
RUN npm install --no-audit --no-fund
COPY backend/services/cms/ ./
ENV NODE_ENV=production
RUN npm run build && npm prune --omit=dev

FROM node:22-slim
WORKDIR /opt/app
ENV NODE_ENV=production
COPY --from=build --chown=node:node /opt/app ./
USER node
EXPOSE 1337
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 \
  CMD node -e "fetch('http://127.0.0.1:1337/_health').then(r=>process.exit(r.status===204?0:1)).catch(()=>process.exit(1))"
CMD ["npm", "run", "start"]
