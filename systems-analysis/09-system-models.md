# 9. System models

Five UML views describe Release 1.0, following the IFM3A diagram guides: use cases, conceptual classes, activity, sequence and state. Each model is traceable to requirements in Section 21. The use case diagram is drawn below; the other diagrams are written as Mermaid source so they can be edited in place and kept in the repo.

## 9.1 Use cases: identification, priority and packaging

![Use case diagram](diagrams/use-case-diagram.png)

The Registered User reaches every package; the line to a package stands for association with each use case inside it. The Guest reaches only Register, Log in and Reset password. UC-17 Deliver reminder is the only use case started by the system clock, not a person.

**Prioritised use cases.** Priority combines user value (from the survey) with architectural risk, so risky use cases are built early. Increment numbers match the schedule in Section 15.

| Rank | Use case | Package | Value | Risk | Increment |
| --- | --- | --- | --- | --- | --- |
| 1 | UC-01 Register, UC-02 Log in, UC-03 Log out | Account | High | High (security) | 1 |
| 2 | UC-07 Manage tasks, UC-08 Complete task | Tasks | High | Low | 2 |
| 3 | UC-19 View dashboard | Dashboard | High | Medium (aggregation, timezones) | 2 |
| 4 | UC-09 Recurring task | Tasks | High | High (recurrence) | 2 |
| 5 | UC-12 Manage events, UC-13 View calendar | Calendar | High | High (recurrence expansion) | 3 |
| 6 | UC-16 Set reminder, UC-17 Deliver reminder, UC-20 Register device | Reminders | High | High (scheduler, FCM) | 4 |
| 7 | UC-04 Reset password | Account | Medium | Medium (email) | 1 |
| 8 | UC-10 Filter and search, UC-11 Manage categories | Tasks | Medium | Low | 2 |
| 9 | UC-15 Manage notes | Notes | Medium | Low | 3 |
| 10 | UC-14 Link task to event | Calendar | Medium | Low | 3 |
| 11 | UC-18 View notifications | Reminders | Medium | Low | 4 |
| 12 | UC-05 Profile and settings, UC-06 Export or delete | Account | Medium | Medium (POPIA) | 1 and 6 |

**Fully dressed use case: UC-17 Deliver reminder**

| Field | Description |
| --- | --- |
| Primary actor | Scheduler (system clock) |
| Supporting actors | Notification services (FCM, email provider) |
| Stakeholders | Registered User: wants timely reminders and no reminders for finished items |
| Preconditions | A PENDING reminder exists with remind\_at ≤ now; its task or event exists and is not completed, cancelled or deleted |
| Trigger | Scheduler tick every 30 seconds |
| Main success scenario | 1. Scheduler selects due PENDING reminders, locking each row (SKIP LOCKED). 2. System loads the item and the user's channel settings. 3. System records an in-app notification. 4. If push is enabled and devices exist, system sends a push to each device through FCM. 5. FCM accepts. 6. System marks the reminder SENT with sent\_at. |
| Extensions | 2a. Item completed or deleted: mark CANCELLED, stop. 4a. Push disabled or no device: send email if enabled. 5a. FCM rejects a token as invalid: delete that DEVICE\_TOKEN and continue with the other channels. 5b. Provider error: increment attempts and retry next tick. 5c. Still unsent 15 min after remind\_at: mark MISSED (in-app only). |
| Postconditions | Reminder is SENT, CANCELLED or MISSED; a NOTIFICATION row records each channel used |
| Business rules | BR-10 to BR-13 |
| NFR | NFR-08 (≥ 99% within 60 s) |

## 9.2 Conceptual class diagram

Classes were extracted from the requirements' nouns using Pressman's class types: *external entities* (Notification services), *things* (Task, Note, Category), *occurrences or events* (Event, Reminder, Notification), *roles* (User), and *structures* (RecurrenceRule). Persistence-only classes (tokens) are left out of the conceptual view.

```mermaid
classDiagram
    class User {
        +UUID id
        +String name
        +String email
        +register()
        +updateProfile()
        +requestDeletion()
    }
    class Settings {
        +ZoneId timezone
        +Theme theme
        +boolean pushEnabled
        +boolean emailEnabled
    }
    class Task {
        +String title
        +Priority priority
        +TaskStatus status
        +Instant dueAt
        +Instant completedAt
        +complete()
        +reopen()
        +skipOccurrence()
        +isOverdue(now) boolean
    }
    class Category {
        +String name
        +String color
    }
    class Event {
        +String title
        +Instant startAt
        +Instant endAt
        +boolean allDay
        +occurrencesBetween(from, to)
        +overlaps(other) boolean
    }
    class RecurrenceRule {
        +String rrule
        +ZoneId zone
        +next(after) Instant
        +between(from, to) List
    }
    class Note {
        +String title
        +String content
        +boolean pinned
        +pin()
    }
    class Reminder {
        +int offsetMinutes
        +Instant remindAt
        +ReminderStatus status
        +reschedule(baseTime)
        +markSent()
        +cancel()
    }
    class Notification {
        +Channel channel
        +String title
        +Instant readAt
        +markRead()
    }
    class Device {
        +Platform platform
        +String fcmToken
    }
    class NotificationSender {
        <<interface>>
        +send(user, notification)
    }
    User "1" *-- "1" Settings
    User "1" --> "*" Task : owns
    User "1" --> "*" Event : owns
    User "1" --> "*" Note : owns
    User "1" --> "*" Category : defines
    User "1" --> "*" Device : registers
    Category "0..1" <-- "*" Task
    Task "1" *-- "*" Task : subtasks
    Task "*" -- "*" Event : linked
    Task "1" o-- "0..1" RecurrenceRule
    Event "1" o-- "0..1" RecurrenceRule
    Task "1" *-- "*" Reminder
    Event "1" *-- "*" Reminder
    Reminder "1" --> "*" Notification : produces
    NotificationSender <|.. PushSender
    NotificationSender <|.. EmailSender
    NotificationSender <|.. InAppSender
```

## 9.3 Activity diagrams

**a) Reset password** (UC-04)

```mermaid
flowchart TD
    A([Start]) --> B[User enters email on Forgot password]
    B --> C{Rate limit exceeded?}
    C -- yes --> C1[Return 429] --> Z([End])
    C -- no --> D{Account exists and active?}
    D -- no --> G[Return 202 'check your email']
    D -- yes --> E[Create single-use token, store hash, expires in 30 min]
    E --> F[Send email with reset link]
    F --> G
    G --> H[User opens link and enters new password]
    H --> I{Token valid, unused and unexpired?}
    I -- no --> I1[Show 'link expired', offer new link] --> Z
    I -- yes --> J{Password meets policy?}
    J -- no --> J1[Show field error] --> H
    J -- yes --> K[Save new hash, mark token used]
    K --> L[Revoke all refresh tokens]
    L --> M[Redirect to login] --> Z
```

**b) Complete a task, including recurring series** (UC-08, UC-09)

```mermaid
flowchart TD
    A([Start]) --> B[User ticks task]
    B --> C{Task belongs to user?}
    C -- no --> C1[404] --> Z([End])
    C -- yes --> D{Has open subtasks?}
    D -- yes --> D1{User confirms?}
    D1 -- no --> Z
    D1 -- yes --> E
    D -- no --> E[Set COMPLETED and completedAt]
    E --> F[Cancel pending reminders]
    F --> G{Part of a recurring series?}
    G -- no --> H[Publish TaskCompleted event]
    G -- yes --> I[Compute next occurrence from RRULE in series timezone]
    I --> J{Next occurrence before UNTIL or COUNT?}
    J -- no --> H
    J -- yes --> K[Create next task row and copy subtasks, category, reminder offsets]
    K --> H
    H --> L[Dashboard counts refresh] --> Z
```

## 9.4 Sequence diagrams

**a) Register** (UC-01)

```mermaid
sequenceDiagram
    actor G as Guest
    participant W as Web app
    participant C as AuthController
    participant S as AuthService
    participant R as UserRepository
    participant DB as PostgreSQL
    G->>W: Fill name, email, password
    W->>W: Client validation (Zod)
    W->>C: POST /api/v1/auth/register
    C->>C: Bean validation, rate-limit check
    C->>S: register(request)
    S->>R: existsByEmail(lowercase email)
    R->>DB: SELECT
    DB-->>R: false
    S->>S: hash password (BCrypt 12)
    S->>R: save(user + default settings)
    R->>DB: INSERT app_user, user_settings
    S-->>C: UserResponse
    C-->>W: 201 Created + Location
    W-->>G: Account created, go to login
```

**b) Deliver reminder** (UC-17)

```mermaid
sequenceDiagram
    participant SCH as ReminderScheduler
    participant RS as ReminderService
    participant DB as PostgreSQL
    participant N as NotificationService
    participant P as PushSender (FCM)
    participant E as EmailSender
    loop every 30 s
        SCH->>RS: dispatchDue(now)
        RS->>DB: SELECT ... WHERE status='PENDING' AND remind_at<=now FOR UPDATE SKIP LOCKED
        DB-->>RS: due reminders
        loop each reminder
            RS->>N: notify(reminder)
            N->>DB: INSERT notification (IN_APP)
            alt push enabled and device registered
                N->>P: send(tokens, message)
                P-->>N: ok / invalid token / error
            else push disabled or failed, email enabled
                N->>E: send(email, message)
            end
            RS->>DB: UPDATE reminder SET status='SENT' or attempts+1
        end
    end
```

## 9.5 State diagrams

```mermaid
stateDiagram-v2
    direction LR
    state "Task" as T {
        [*] --> TODO
        TODO --> IN_PROGRESS : start
        IN_PROGRESS --> TODO : pause
        TODO --> COMPLETED : complete
        IN_PROGRESS --> COMPLETED : complete
        COMPLETED --> TODO : reopen
        TODO --> CANCELLED : cancel
        IN_PROGRESS --> CANCELLED : cancel
        CANCELLED --> TODO : restore
    }
```

```mermaid
stateDiagram-v2
    direction LR
    state "Reminder" as R {
        [*] --> PENDING
        PENDING --> SENT : delivered
        PENDING --> PENDING : retry (attempts+1) / snooze
        PENDING --> FAILED : all channels failed
        FAILED --> PENDING : retry next tick
        PENDING --> MISSED : not sent within 15 min
        PENDING --> CANCELLED : item completed or deleted
        SENT --> [*]
        MISSED --> [*]
        CANCELLED --> [*]
    }
```



---
[← Back to the Systems Analysis index](README.md)
