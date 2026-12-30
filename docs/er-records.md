# Records

Notifications tell the student what changed. A certificate is issued once, after the registrar completes the request. The audit log keeps the action, including a re-check.

```mermaid
erDiagram
  USERS ||--o{ NOTIFICATIONS : receives
  CLEARANCE_REQUESTS ||--o{ NOTIFICATIONS : about
  CLEARANCE_REQUESTS ||--o| CERTIFICATES : "issues one"
  USERS ||--o{ CERTIFICATES : "issued by"
  USERS ||--o{ AUDIT_LOG : acts

  USERS {
    bigint id PK
  }

  CLEARANCE_REQUESTS {
    bigint id PK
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
    bigint request_id FK UK "one certificate per request"
    bigint student_id FK
    string verification_code UK
    string file_path
    bigint issued_by FK
    datetime issued_at
  }

  AUDIT_LOG {
    bigint id PK
    bigint actor_id FK
    string action "for example RECHECK_REQUESTED"
    string entity_type
    bigint entity_id
    string detail
    datetime created_at
  }
```

A public check looks up `certificates.verification_code`. Two certificates never share a code. Finalize writes one row and one PDF. The QR code on that PDF opens `/verify/{code}`. Anyone can check a code with `GET /api/verify/{code}` and no login. A real code returns the student name and issue date. A fake code returns invalid. The owning student and the registrar can download the PDF with `GET /api/certificates/{id}/pdf`. Approve, reject, re-check, and finalize each insert one notification for the student. `GET /api/notifications` lists that user's messages and the unread count.
