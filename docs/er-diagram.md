# ClearPath tables

This is the diagram to agree on before `schema.sql`. Primary keys are marked `PK`. Foreign keys are marked `FK`. Unique columns are marked `UK`.

## How a request links to its steps

A student row in `users` submits a row in `clearance_requests`. That request id is stored on every matching row in `clearance_steps`. Each step also points at one office.

```mermaid
erDiagram
  USERS ||--o{ CLEARANCE_REQUESTS : submits
  CLEARANCE_REQUESTS ||--|{ CLEARANCE_STEPS : "request_id"
  OFFICES ||--o{ CLEARANCE_STEPS : "office_id"

  USERS {
    bigint id PK
    string role
  }

  CLEARANCE_REQUESTS {
    bigint id PK
    bigint student_id FK
    string academic_year
    string status
  }

  CLEARANCE_STEPS {
    bigint id PK
    bigint request_id FK
    bigint office_id FK
    string status
  }

  OFFICES {
    bigint id PK
    string name
  }
```

## Unique rules

These two rules are part of the diagram. They are also written on the tables below.

1. One active request per student per academic year.
2. A request cannot have two steps for the same office: unique `(request_id, office_id)`.

Active means the request status is not `COMPLETED` and not `CANCELLED`.

## Full diagram

```mermaid
erDiagram
  DEPARTMENTS ||--o{ USERS : "belongs to"
  OFFICES ||--o{ USERS : "works at"
  USERS ||--o{ CLEARANCE_REQUESTS : submits
  CLEARANCE_REQUESTS ||--|{ CLEARANCE_STEPS : "has steps"
  OFFICES ||--o{ CLEARANCE_STEPS : reviews
  USERS ||--o{ CLEARANCE_STEPS : decides
  USERS ||--o{ NOTIFICATIONS : receives
  CLEARANCE_REQUESTS ||--o{ NOTIFICATIONS : about
  CLEARANCE_REQUESTS ||--o| CERTIFICATES : "issues one"
  USERS ||--o{ CERTIFICATES : "student"
  USERS ||--o{ CERTIFICATES : "issued by"
  USERS ||--o{ AUDIT_LOG : acts
  USERS ||--o{ PASSWORD_RESET_TOKENS : resets

  DEPARTMENTS {
    bigint id PK
    string name UK
    string code UK
  }

  OFFICES {
    bigint id PK
    string name UK
    string type "LIBRARY, DORMITORY, CAFETERIA, DEPARTMENT, REGISTRAR, or a campus type such as FINANCE"
  }

  USERS {
    bigint id PK
    string university_id UK
    string email UK
    string full_name
    string phone
    string password_hash
    string role "STUDENT, OFFICE_STAFF, DEPARTMENT_HEAD, REGISTRAR, ADMIN"
    bigint department_id FK "nullable"
    bigint office_id FK "nullable"
    boolean active
  }

  PASSWORD_RESET_TOKENS {
    bigint id PK
    bigint user_id FK
    string token_hash UK
    datetime expires_at
    datetime used_at
    datetime created_at
  }

  CLEARANCE_REQUESTS {
    bigint id PK
    bigint student_id FK
    string type "semester-end, graduation, withdrawal"
    string academic_year "UNIQUE with student_id while the request is active"
    string status "DRAFT, SUBMITTED, IN_PROGRESS, READY_FOR_REGISTRAR, COMPLETED, CANCELLED"
    datetime submitted_at
    datetime completed_at
  }

  CLEARANCE_STEPS {
    bigint id PK
    bigint request_id FK "UNIQUE (request_id, office_id)"
    bigint office_id FK "UNIQUE (request_id, office_id)"
    string status "PENDING, APPROVED, REJECTED"
    bigint reviewer_id FK "nullable until a decision"
    string comment "required on reject"
    datetime decided_at
  }

  NOTIFICATIONS {
    bigint id PK
    bigint user_id FK
    bigint request_id FK
    string message
    boolean is_read
    datetime created_at
  }

  CERTIFICATES {
    bigint id PK
    bigint request_id FK UK
    bigint student_id FK
    string verification_code UK
    string file_path
    bigint issued_by FK
    datetime issued_at
  }

  AUDIT_LOG {
    bigint id PK
    bigint actor_id FK
    string action
    string entity_type
    bigint entity_id
    string detail
    datetime created_at
  }
```

## Reading notes

- Submit creates the request and four steps together: Library, Dormitory, Cafeteria, and Department. All four start as `PENDING`.
- Registrar is an office, and it is not one of those four steps. The registrar finishes the request after every office step is `APPROVED`.
- A re-check sets only the rejected step back to `PENDING`. The other steps stay as they are. That action belongs in `audit_log`.
- `users.department_id` and `users.office_id` are empty when the role does not need them.
