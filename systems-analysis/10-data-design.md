# 10. Data design

Release 1.0 uses 21 PostgreSQL tables plus a DELETION\_LEDGER (email hash, deleted\_at; Section 8.4) that is not linked to any user row. The model covers identity and sessions, the four content modules, recurrence, task–event links, reminder delivery and in-app notifications. The user's timezone is held only in USER\_SETTINGS. All keys are UUIDs and all timestamps are TIMESTAMPTZ (stored in UTC).

```mermaid
erDiagram
    APP_USER ||--|| USER_SETTINGS : configures
    APP_USER ||--o{ REFRESH_TOKEN : holds
    APP_USER ||--o{ PASSWORD_RESET_TOKEN : requests
    APP_USER ||--o{ DEVICE_TOKEN : registers
    APP_USER ||--o{ TASK_CATEGORY : defines
    APP_USER ||--o{ TASK : owns
    APP_USER ||--o{ EVENT : owns
    APP_USER ||--o{ NOTE_CATEGORY : defines
    APP_USER ||--o{ NOTE : owns
    APP_USER ||--o{ NOTIFICATION : receives
    TASK_CATEGORY |o--o{ TASK : categorises
    TASK |o--o{ TASK : "parent of"
    TASK ||--o{ TASK_EVENT_LINK : "linked by"
    EVENT ||--o{ TASK_EVENT_LINK : "linked by"
    EVENT |o--o{ EVENT : "exception of"
    NOTE_CATEGORY |o--o{ NOTE : groups
    TASK |o--o{ REMINDER : has
    EVENT |o--o{ REMINDER : has
    REMINDER |o--o{ NOTIFICATION : produces

    APP_USER {
        uuid id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar status
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
    }
    USER_SETTINGS {
        uuid user_id PK, FK
        varchar timezone
        varchar theme
        boolean push_enabled
        boolean email_enabled
        int default_reminder_minutes
    }
    REFRESH_TOKEN {
        uuid id PK
        uuid user_id FK
        uuid family_id
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
        timestamptz revoked_at
    }
    PASSWORD_RESET_TOKEN {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK
        timestamptz expires_at
        timestamptz used_at
    }
    DEVICE_TOKEN {
        uuid id PK
        uuid user_id FK
        varchar platform
        varchar fcm_token UK
        timestamptz last_seen_at
    }
    TASK_CATEGORY {
        uuid id PK
        uuid user_id FK
        varchar name
        varchar color
    }
    TASK {
        uuid id PK
        uuid user_id FK
        uuid category_id FK
        uuid parent_task_id FK
        uuid series_id
        varchar title
        text description
        varchar priority
        varchar status
        timestamptz due_at
        varchar rrule
        varchar timezone
        timestamptz completed_at
        timestamptz created_at
        timestamptz updated_at
    }
    EVENT {
        uuid id PK
        uuid user_id FK
        uuid recurrence_parent_id FK
        varchar title
        text description
        varchar location
        timestamptz start_at
        timestamptz end_at
        boolean all_day
        varchar timezone
        varchar rrule
        timestamptz recurrence_id
        boolean cancelled
    }
    TASK_EVENT_LINK {
        uuid task_id PK, FK
        uuid event_id PK, FK
    }
    NOTE_CATEGORY {
        uuid id PK
        uuid user_id FK
        varchar name
    }
    NOTE {
        uuid id PK
        uuid user_id FK
        uuid category_id FK
        varchar title
        text content
        boolean pinned
        tsvector search_vector
        timestamptz updated_at
    }
    REMINDER {
        uuid id PK
        uuid user_id FK
        uuid task_id FK
        uuid event_id FK
        int offset_minutes
        timestamptz remind_at
        varchar status
        int attempts
        timestamptz sent_at
    }
    NOTIFICATION {
        uuid id PK
        uuid user_id FK
        uuid reminder_id FK
        varchar channel
        varchar title
        varchar body
        timestamptz read_at
        timestamptz created_at
    }
```

## 10.1 Data dictionary (Release 1.0)

| Table | Purpose | Key constraints and indexes |
| --- | --- | --- |
| APP\_USER | Account identity (named APP\_USER because USER is reserved in PostgreSQL) | email unique, lower-case; status ∈ {ACTIVE, PENDING\_DELETION}; password\_hash not null |
| USER\_SETTINGS | Preferences, one row per user; the only home of timezone | PK = user\_id; timezone must be a valid IANA ID; theme ∈ {LIGHT, DARK, SYSTEM} |
| REFRESH\_TOKEN | Rotating session tokens, stored hashed (SHA-256) | token\_hash unique; index (user\_id), (family\_id) |
| PASSWORD\_RESET\_TOKEN | Single-use reset links | token\_hash unique; expires\_at = created + 30 min |
| DEVICE\_TOKEN | FCM push targets per device | fcm\_token unique; platform ∈ {ANDROID, IOS, WEB} |
| TASK\_CATEGORY | User-defined task groups | unique (user\_id, name); color = hex string |
| TASK | Tasks, subtasks and the current occurrence of a recurring series | title not null, ≤ 200 chars; priority and status check constraints; parent\_task\_id FK with ON DELETE CASCADE; skipped boolean; search\_vector tsvector (title + description) with GIN index; indexes (user\_id, status, due\_at), (user\_id, category\_id) |
| EVENT | Events, recurring masters (rrule set) and occurrence exceptions (recurrence\_parent\_id + recurrence\_id) | check end\_at > start\_at; index (user\_id, start\_at, end\_at) |
| TASK\_EVENT\_LINK | Many-to-many link between tasks and events | composite PK; both FKs ON DELETE CASCADE |
| NOTE\_CATEGORY | User-defined note groups | unique (user\_id, name) |
| NOTE | Notes with full-text search | GIN index on search\_vector (generated from title + content); index (user\_id, pinned, updated\_at) |
| REMINDER | Scheduled reminders | check: exactly one of task\_id, event\_id is set; status ∈ {PENDING, SENDING, SENT, FAILED, MISSED, CANCELLED}; delivery-tracking columns per Section 8.2; partial index on (remind\_at) WHERE status = 'PENDING' |
| NOTIFICATION | In-app notification inbox and delivery record | channel ∈ {PUSH, EMAIL, IN\_APP}; unique (reminder\_id, channel) to prevent duplicates; index (user\_id, read\_at) |

**Tables added on 14 November 2026 (migration V5, DEC-15).** They are not drawn in the diagram above. Every table carries user\_id with ON DELETE CASCADE unless it hangs off a parent that does, so account deletion (8.4) removes them too.

| Table | Purpose | Key constraints and indexes |
| --- | --- | --- |
| GOAL | A goal with an optional target date | status ∈ {ACTIVE, ACHIEVED, ARCHIVED}; index (user\_id, status) |
| GOAL\_MILESTONE | Steps of a goal | goal\_id FK ON DELETE CASCADE; done boolean with done\_at |
| TASK (changed) | Two new columns | goal\_id FK to GOAL with ON DELETE SET NULL (BR-25); estimated\_minutes between 5 and 480; index on completed\_at for the weekly review |
| HABIT | A daily or weekly habit | frequency ∈ {DAILY, WEEKLY}; target\_per\_week 1 to 7; archived boolean |
| HABIT\_LOG | One row per day a habit was done | unique (habit\_id, log\_date) (BR-26); FK ON DELETE CASCADE |
| INBOX\_ITEM | Captured text waiting to be sorted | processed\_at null while waiting; converted\_type ∈ {TASK, EVENT, NOTE} with converted\_id; partial index on waiting items |
| RESPONSIBILITY | A bill or renewal: category, amount, notes | task\_id FK to TASK with ON DELETE SET NULL (the backing task, DEC-17); category check constraint; amount ≥ 0 |
| RESPONSIBILITY\_HISTORY | Each time a responsibility was done or skipped | responsibility\_id FK ON DELETE CASCADE; due\_at, closed\_at, skipped |

The weekly review and the planner store nothing of their own: both are computed from tasks, events, habits, goals and responsibilities on request.

## 10.2 Reserved for later releases

| Release | Tables |
| --- | --- |
| 1.1 | WEEKLY\_REVIEW (stored weekly summaries, only if the summary email needs them) |
| 2.0 | SHOPPING\_LIST, SHOPPING\_ITEM, SHOPPING\_TEMPLATE, HOUSEHOLD, HOUSEHOLD\_MEMBER, HOUSEHOLD\_INVITE, HOUSEHOLD\_TASK, TIMELINE\_ENTRY, ACHIEVEMENT, DECISION |
| 3.0 | AUTOMATION\_RULE, ENTITY\_LINK (generic cross-module links), DOCUMENT (encrypted, object-storage key), SCENARIO, SYNC\_CHANGE\_LOG |

Shared data in 2.0 is checked through HOUSEHOLD\_MEMBER membership and role, never by a client-supplied ID alone.



---
[← Back to the Systems Analysis index](README.md)
