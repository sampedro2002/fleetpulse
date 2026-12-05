#!/bin/bash
# FleetPulse bootstrap (FTW-48 / Confluence 6.2 section 6.4).
# Runs once at boot on Amazon Linux 2023. Installs Docker Engine and the
# Compose v2 plugin so the deploy workflow can run `docker compose ... up -d`.
# No secrets here: they come from Secrets Manager / SSM at deploy time,
# never from the repo.
set -euo pipefail

echo "FleetPulse bootstrap for '${environment}' starting at $(date -Is)"

# Docker Engine + Compose v2 plugin.
dnf install -y docker git
systemctl enable --now docker
dnf install -y docker-compose-plugin
usermod -aG docker ec2-user || true

# Marker used by health checks and runbooks.
mkdir -p /opt/fleetpulse
echo "${environment}" > /opt/fleetpulse/ENVIRONMENT

echo "FleetPulse bootstrap for '${environment}' finished at $(date -Is)"
