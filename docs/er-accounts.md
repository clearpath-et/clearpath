# Accounts

Departments and offices are the places people belong to. A user is a student, office staff, a department head, the registrar, or an admin.

```mermaid
erDiagram
  DEPARTMENTS ||--o{ USERS : "belongs to"
  OFFICES ||--o{ USERS : "works at"
  USERS ||--o{ PASSWORD_RESET_TOKENS : resets

  DEPARTMENTS {
    bigint id PK
    string name UK
    string code UK
  }

  OFFICES {
    bigint id PK
    string name UK
    string type "LIBRARY, DORMITORY, CAFETERIA, DEPARTMENT, REGISTRAR"
  }

  USERS {
    bigint id PK
    string university_id UK
    string email UK
    string full_name
    string phone
    string password_hash
    string role "STUDENT, OFFICE_STAFF, DEPARTMENT_HEAD, REGISTRAR, ADMIN"
    bigint department_id FK "nullable; students and department heads"
    bigint office_id FK "nullable; office staff and registrar"
    boolean active
  }

  PASSWORD_RESET_TOKENS {
    bigint id PK
    bigint user_id FK
    string token_hash UK
    datetime expires_at
    datetime used_at "nullable until the link is used or replaced"
    datetime created_at
  }
```

`department_id` and `office_id` stay empty when that role does not need them. A disabled user has `active = false` and cannot log in. A password reset stores only `token_hash`. The raw token is sent in the email link and is never written to this table.

The demo accounts for these roles are loaded by [`db/seed.sql`](../db/seed.sql).
