# Clearance

A student submits one request. That request owns its office steps. Point at `clearance_requests.id` and follow it to `clearance_steps.request_id`.

```mermaid
erDiagram
  USERS ||--o{ CLEARANCE_REQUESTS : submits
  CLEARANCE_REQUESTS ||--|{ CLEARANCE_STEPS : "has steps"
  OFFICES ||--o{ CLEARANCE_STEPS : reviews
  USERS ||--o{ CLEARANCE_STEPS : decides

  USERS {
    bigint id PK
  }

  OFFICES {
    bigint id PK
    string name
  }

  CLEARANCE_REQUESTS {
    bigint id PK
    bigint student_id FK
    string type "semester-end, graduation, withdrawal"
    string academic_year "one active request per student per academic year"
    string status "DRAFT, SUBMITTED, IN_PROGRESS, READY_FOR_REGISTRAR, COMPLETED, CANCELLED"
    datetime submitted_at
    datetime completed_at
  }

  CLEARANCE_STEPS {
    bigint id PK
    bigint request_id FK "unique with office_id"
    bigint office_id FK "unique with request_id"
    string status "PENDING, APPROVED, REJECTED"
    bigint reviewer_id FK "nullable until someone decides"
    string comment "required when the step is rejected"
    datetime decided_at
  }
```

## Unique rules

- One active request per student per academic year. Active means the status is not `COMPLETED` and not `CANCELLED`.
- A request cannot have two steps for the same office: unique `(request_id, office_id)`.

On submit, the four steps are Library, Dormitory, Cafeteria, and Department. All four start as `PENDING`. Registrar is not a step. It opens only after those four offices approve, when the request is `READY_FOR_REGISTRAR`. Three approvals leave the request `IN_PROGRESS`. A re-check that returns one step to `PENDING` moves a ready request back to `IN_PROGRESS`.
