# FTW-11 – C4 System Context and Containers (source)

Source of the diagrams published in Confluence: *4.2 C4 System Context and Containers* (space FleetPulseWeb).
Edit the diagrams here and paste them back into the page, so both stay the same.

## Legend

| Notation | Meaning |
| --- | --- |
| `[Person]` | Human user or actor interacting with FleetPulse |
| `[External System]` | Hardware, SaaS or third-party service outside FleetPulse code |
| `[Container: Tech]` | Deployable application, gateway or service inside FleetPulse |
| `[Database / Cache: Tech]` | Persistent store or in-memory state engine |
| Arrow labels | Protocol: `HTTPS/REST`, `WebSocket`, `OIDC`, `TCP GPS103`, `GraphQL`, `Webhooks` |

## Level 1: System context

```mermaid
flowchart LR
    VIS["[Person]<br/>Visitor"]
    ADM["[Person]<br/>Account Admin / Vehicle Owner"]
    DRV["[Person]<br/>Driver"]
    CUS["[Person]<br/>Customer"]

    FP["[Software System]<br/>FleetPulse Platform<br/>(AWS + Docker)"]

    DEV["[External System]<br/>Coban GPS103 & Phones"]
    MAP["[External System]<br/>Maps & Routing (Valhalla/OSRM)"]
    PAY["[External System]<br/>Stripe / PayPal (Sandbox)"]
    LLM["[External System]<br/>LLM Provider"]
    NOTIF["[External System]<br/>Email / Push Services"]

    VIS -->|"HTTPS/REST"| FP
    ADM -->|"HTTPS/REST + WebSocket + OIDC"| FP
    DRV -->|"HTTPS/REST + WebSocket + OIDC"| FP
    CUS -->|"HTTPS/REST + WebSocket"| FP
    DEV -->|"TCP GPS103 / HTTPS"| FP
    FP -->|"HTTPS/REST"| MAP
    PAY -->|"Webhooks (HTTPS)"| FP
    FP -->|"HTTPS/REST"| LLM
    FP -->|"HTTPS/REST / Webhooks"| NOTIF
```

## Level 2: Containers

```mermaid
flowchart TB
    OP["[Person] Fleet Users<br/>(Web / Tauri Desktop & Android)"]
    VIS["[Person] Visitor / Customer"]
    GPS["[External System] Coban GPS103"]
    PAY["[External System] Stripe / PayPal"]

    subgraph CLOUD["FleetPulse Cloud (AWS + Docker)"]
        EDGE["[Container: Edge]<br/>Cloudflare (DNS / TLS / WAF)"]
        LB["[Container: Load Balancers]<br/>AWS ALB (HTTPS) + NLB (TCP)"]
        GW["[Container: API Gateway]<br/>Spring Cloud Gateway"]
        LAND["[Container: Landing Page]<br/>Astro SSG"]
        CMS["[Container: Content Service]<br/>Headless CMS (Strapi/Contentful)"]
        FLEET["[Container: Fleet App]<br/>React + Vite + Tauri"]
        CUST["[Container: Customer Page]<br/>React Microfrontend"]
        CORE["[Container: Core API]<br/>Java 21 + Spring Boot"]
        GPSGW["[Container: GPS Gateway]<br/>Java 21 + Spring Boot"]
        AI["[Container: Assistant Service]<br/>LLM + RAG + MCP"]
        N8N["[Container: Automation]<br/>n8n"]
        KC["[Container: Identity]<br/>Keycloak 26"]
        PG[("[Database]<br/>PostgreSQL 16 + pgvector")]
        MG[("[Database]<br/>MongoDB")]
        RD[("[Cache / PubSub]<br/>Redis")]
    end

    OP -->|"OIDC (PKCE)"| KC
    OP -->|"HTTPS/REST + WebSocket"| EDGE
    VIS -->|"HTTPS/REST"| EDGE
    EDGE -->|"HTTPS/REST"| LAND
    EDGE -->|"HTTPS/REST + WebSocket"| LB
    LAND -->|"GraphQL (build fetch)"| CMS
    CMS -->|"Webhooks"| EDGE

    LB -->|"HTTPS/REST + GraphQL + WebSocket"| GW
    GW -->|"HTTPS/REST + WebSocket"| FLEET
    GW -->|"HTTPS/REST + WebSocket"| CUST
    GW -->|"HTTPS/REST + GraphQL + WebSocket"| CORE
    GW -->|"HTTPS/REST"| AI

    GPS -->|"TCP GPS103"| LB
    LB -->|"TCP GPS103"| GPSGW
    PAY -->|"Webhooks (HTTPS)"| GW

    CORE -->|"OIDC / JWKS"| KC
    CORE -->|"JDBC / SQL"| PG
    CORE -->|"Mongo Wire"| MG
    CORE -->|"RESP + Pub/Sub"| RD
    CORE -->|"Webhooks"| N8N
    GPSGW -->|"JDBC / SQL"| PG
    GPSGW -->|"Mongo Wire"| MG
    GPSGW -->|"RESP + Pub/Sub"| RD
    AI -->|"JDBC / pgvector"| PG
```
