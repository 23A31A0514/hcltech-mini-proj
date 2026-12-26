# QueueLess – Database Design (`queueless_db`)

## Entity Relationship Diagram

```mermaid
erDiagram
    ROLES ||--o{ USER_ROLES : "assigned"
    USERS ||--o{ USER_ROLES : "has"
    USERS ||--o{ APPOINTMENTS : "books"
    SERVICES ||--o{ APPOINTMENTS : "receives"
    SERVICES ||--o{ TOKEN_COUNTERS : "tracks"

    ROLES {
        bigint id PK
        varchar name UK
    }
    USERS {
        bigint id PK
        varchar full_name
        varchar student_id UK
        varchar email UK
        varchar phone
        varchar department
        varchar year_of_study
        varchar password
        boolean enabled
        datetime created_at
    }
    USER_ROLES {
        bigint user_id PK,FK
        bigint role_id PK,FK
    }
    SERVICES {
        bigint id PK
        varchar code UK
        varchar name UK
        varchar description
        varchar icon
        int average_processing_minutes
        int daily_capacity
        boolean active
        datetime created_at
    }
    TOKEN_COUNTERS {
        bigint id PK
        bigint service_id FK
        date counter_date
        int last_sequence
    }
    APPOINTMENTS {
        bigint id PK
        varchar token_number
        int token_sequence
        date booking_date
        time booking_time
        varchar status
        bigint user_id FK
        bigint service_id FK
        datetime created_at
        datetime serving_at
        datetime completed_at
        datetime cancelled_at
        varchar notes
    }
```

## Key Constraints & Indexes

- **`users`**: `UNIQUE (email)`, `UNIQUE (student_id)`, indexes on `department` and `enabled`.
- **`roles`**: `UNIQUE (name)` storing `ROLE_STUDENT` and `ROLE_ADMIN`.
- **`user_roles`**: Composite primary key `(user_id, role_id)` with foreign keys to `users` and `roles`.
- **`services`**: `UNIQUE (name)`, `UNIQUE (code)`, index on `active`.
- **`token_counters`**: `UNIQUE (service_id, counter_date)` — row-locked with `PESSIMISTIC_WRITE` during token booking.
- **`appointments`**:
  - `UNIQUE (service_id, booking_date, token_number)`
  - `UNIQUE (service_id, booking_date, token_sequence)`
  - `CHECK (status IN ('WAITING', 'SERVING', 'COMPLETED', 'CANCELLED'))`
  - Composite index `(service_id, booking_date, status)` for fast live queue queries.
  - Foreign keys use `ON DELETE RESTRICT` to prevent accidental loss of historical appointment records.

## Normalization

The schema satisfies **3NF**:
- Roles are separated into `roles` + `user_roles` (no repeating role strings in `users`).
- Service details live only in `services` (not duplicated inside `appointments`).
- Student details live only in `users`.
- Daily sequence counters are normalized into `token_counters`.
