# OsmAnd GPS Simulator (`FTW-64`)

Lightweight, zero-dependency Node.js script that replays a route in Quito, Ecuador to the
FleetPulse OsmAnd ingestion endpoint (`/api/osmand`) via `POST`.

## Prerequisites

- Node.js 24+ (see `.node-version` at repository root).
- Local FleetPulse stack running (default `BASE_URL` is `http://localhost:8081`), with the target
  device IMEIs registered in PostgreSQL (`gps_device.imei`).
  - Demo seed IMEIs from `infra/db/demo/vehicles.sql`: `000000000043001`, `000000000043002`,
    `000000000043003`.

## Quick Start

```bash
# Single route pass against local API Gateway (http://localhost:8081)
node tests/gps-simulator/simulate.mjs

# Continuous loop for multiple vehicles
node tests/gps-simulator/simulate.mjs --imeis 000000000043001,000000000043002 --cycles 0 --interval-ms 2000

# Trigger speeding state (test value 115 km/h, sent in knots per OsmAnd protocol)
node tests/gps-simulator/simulate.mjs --mode speeding

# Trigger no-signal / offline state (sends 2 route steps then stops)
node tests/gps-simulator/simulate.mjs --mode no-signal

# Target a non-local environment explicitly via BASE_URL (never hard-code QA/PROD URLs)
BASE_URL=https://qa.example.invalid node tests/gps-simulator/simulate.mjs --imeis 000000000043001
```

## Protocol & Rate-Limit Notes

- `OsmandController` (`backend/services/gps-gateway`) accepts `POST` (and `GET`) on `/api/osmand`
  with query parameters `id` (IMEI), `lat`, `lon`, `timestamp` (Unix seconds), `speed` (knots),
  and `bearing` (degrees).
- **SOS / engine-on:** SOS and engine-on (`ignition`) states cannot be simulated via OsmAnd until
  the backend supports them.
- **Rate limit:** `api-gateway` (`application.yml`) limits `/api/osmand` to 60 requests per 60 s
  per IMEI. Keep `--interval-ms >= 1000` (the simulator prints a warning if `< 1000`).
- **Step counting:** `--stop-after <n>` counts route steps (each step sends one point per IMEI),
  and stops immediately after the last allowed step without an extra sleep.
