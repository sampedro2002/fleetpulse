# FTW-7: Redis Live-State Key Schema & Ingestion Flow

Confluence page: `5. Data > 5.3 Redis live-state key schema` (`7274518`).

```mermaid
flowchart LR
    GPS["GPS Device / Phone"] -->|"1. Position + IMEI"| GW["gps-gateway"]
    GW -->|"2. Lookup vehicle by IMEI"| PG[("PostgreSQL 16")]
    PG -->|"vehicle_id + account_id + plan"| GW
    GW -->|"3. HSET vehicle:{id}:state + PUBLISH"| RD[("Redis")]
    GW -->|"4. Insert historical point"| MG[("MongoDB")]
    RD -->|"5. Forward event"| WS["core-api WebSocket"]
    WS -->|"Push live update"| APP["fleet-app / customer-page"]
```
