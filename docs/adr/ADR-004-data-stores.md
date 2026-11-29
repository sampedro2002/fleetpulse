# ADR-004: Data stores (three databases, one for each kind of data)

- **Status:** Accepted
- **Date:** 2026-11-27

## Context
Business data must stay correct and connected; GPS positions arrive every few seconds per vehicle and grow fast; the live map needs the current state instantly. The prototype keeps everything in PostgreSQL.

## Options
1. PostgreSQL only.
2. PostgreSQL for business data, MongoDB for position history and Redis for live state, with pgvector for embeddings.

## Decision
Option 2: PostgreSQL, MongoDB (document), Redis (cache), pgvector (vectors) (see 5.1, 5.2 and 5.3).

## Consequences
- **Good:** Each store fits its data, the history expires with a TTL index (7/30/90 days by plan) and the map updates instantly.
- **Bad:** There are more containers to run, back up and protect (FTW-40, FTW-98), existing positions must be migrated (FTW-59) and the three stores must be kept consistent.
