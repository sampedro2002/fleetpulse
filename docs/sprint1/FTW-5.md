# FTW-5: PostgreSQL Entity-Relationship Diagram (ERD)

Confluence page: `5. Data > 5.1 PostgreSQL entity-relationship diagram` (`7307290`).

```mermaid
erDiagram
    account ||--o{ user_profile : "has"
    account ||--o{ vehicle : "owns"
    account ||--o{ customer : "has"
    account ||--o{ saved_route : "saves"
    account ||--o{ payment : "pays"
    account ||--o{ knowledge_chunk : "indexes"
    account ||--o{ command_audit_event : "audits"
    vehicle ||--o| gps_device : "equipped_with"
    vehicle ||--o{ trip : "performs"
    customer ||--o{ trip : "tracks"
    trip ||--o{ share_link : "exposes"
    vehicle ||--o{ share_link : "exposes"
    vehicle ||--o{ alert : "raises"
    vehicle ||--o{ sos_event : "raises"
    vehicle ||--o{ engine_request : "targets"
    vehicle ||--o{ vehicle_command : "receives"
    engine_request ||--o| vehicle_command : "creates"
    vehicle_command ||--o{ command_audit_event : "logs"
    engine_request ||--o{ command_audit_event : "logs"
```
