# 11. Architecture

DailyLife is a layered, modular monolith. Two clients call one versioned REST API, and one Spring Boot deployable holds separate business modules over one PostgreSQL database. The architectural style is layered within each module (controller → service → repository) and client–server between apps and API. Microservices are rejected for now: one developer gains nothing from distributed deployment.

## 11.1 Component view

```mermaid
flowchart LR
    subgraph Clients
        WEB["Web app<br/>React + TypeScript"]
        MOB["Mobile app<br/>React Native + Expo<br/>local notifications"]
    end
    subgraph API["Spring Boot backend (one deployable)"]
        SEC["Security filter<br/>JWT, rate limit, CORS"]
        AUTH[auth]
        USER[user + settings]
        TASKS[tasks]
        CAL[calendar]
        NOTES[notes]
        DASH[dashboard]
        NOTIF["notifications<br/>reminder timer + senders"]
        COMMON["common<br/>errors, recurrence, time"]
    end
    DB[(PostgreSQL on Neon)]
    MAIL[Brevo email]
    WEB -->|HTTPS JSON /api/v1| SEC
    MOB -->|HTTPS JSON /api/v1| SEC
    SEC --> AUTH & USER & TASKS & CAL & NOTES & DASH & NOTIF
    DASH -.->|service interfaces| TASKS & CAL & NOTES & NOTIF
    TASKS -.-> NOTIF
    CAL -.-> NOTIF
    AUTH & USER & TASKS & CAL & NOTES & NOTIF --> DB
    NOTIF --> MAIL
    AUTH --> MAIL
```

The dashboard owns no tables. It composes data through the other modules' public service interfaces. No module reads another module's repository; an ArchUnit test enforces this in CI.

**Modules added on 14 November 2026.** Six packages join the monolith: inbox, goals, habits, responsibilities, planner and review. They follow the same rule as the others: a module uses another module only through its public service or its events, never its repositories (checked by an architecture test). The inbox calls the task, event and note services to convert an item. Goals call the task service for linked tasks. Responsibilities create a backing task and listen to the task module's "rolled" and "closed" events to keep their history. The planner reads tasks and events and holds its scheduling rule in one class with no database access, so it is unit-tested on its own. The review only reads from the other modules.

## 11.2 Deployment view

```mermaid
flowchart TB
    subgraph Device["User devices"]
        B["Browser"]
        P["Android APK (EAS internal build)<br/>iOS via Expo Go + EAS Update"]
    end
    subgraph Render["Render – Frankfurt"]
        STATIC["Static site<br/>web bundle"]
        APIC["Web service (Docker, free)<br/>Java 21, Spring Boot<br/>in-memory reminder timer"]
    end
    subgraph Neon["Neon – Frankfurt"]
        PG[("PostgreSQL (free)<br/>scales to zero after 5 min")]
    end
    subgraph Ext["External services"]
        E[Brevo email]
        U["Uptime monitor<br/>pings /actuator/health every 10 min"]
        X["Expo (EAS Build / Update)"]
    end
    B -->|HTTPS| STATIC
    B -->|HTTPS /api/v1| APIC
    P -->|HTTPS /api/v1| APIC
    APIC -->|TLS, pooled| PG
    APIC --> E
    U -->|keeps awake, no DB call| APIC
    X -.->|app updates| P
    P -.->|local notifications<br/>scheduled on device| P
```

Three environments: **local** (Docker Compose with PostgreSQL and Mailpit), **staging** and **production**. Each has its own database and secrets, held in environment variables only.

## 11.3 Key design decisions

| Decision | Choice | Reason |
| --- | --- | --- |
| Backend style | Modular monolith, package per module | Separation without distributed overhead |
| API | REST, JSON, /api/v1, OpenAPI 3 | Two clients, simple caching, versioning |
| Web token storage | Access token in memory; refresh token in an httpOnly, Secure, SameSite=Strict cookie scoped to /api/v1/auth (full flow in 11.5) | No token in localStorage, so XSS cannot steal it |
| Mobile token storage | Both tokens in expo-secure-store (Keychain / Keystore) | OS-protected storage |
| Reminder scheduling | In-memory next-due timer + hourly resync; SKIP LOCKED claims (DEC-05) | Lets Neon scale to zero between reminders; safe if a second instance is added |
| Recurrence | RFC 5545 RRULE strings, expanded with a Java iCal library (e.g. ical4j or lib-recur) | Industry standard; supports later Google Calendar sync |
| Email | Brevo transactional email (DEC-09); Mailpit locally | Free tiers fit private development |
| Search | PostgreSQL full-text search (tsvector + GIN) | No separate search service |
| Caching | None in 1.0; Redis only when measurements need it | Avoids premature complexity |
| Object mapping | DTOs + MapStruct; entities never exposed | Controls API contracts |
| Errors | One @RestControllerAdvice producing the standard error format | Consistent client handling |
| Web state | TanStack Query for server state; React Hook Form + Zod for forms | Caching, retries, typed validation |

## 11.4 Design concepts and patterns applied

- **Separation of concerns and modularity:** one package per business capability; controller, service and repository layers.
- **Functional independence:** high cohesion inside modules; low coupling through service interfaces and domain events (e.g. TaskCompleted cancels reminders).
- **Observer:** Spring application events tell notifications when tasks or events change.
- **Strategy:** one NotificationSender interface with Push, Email and In-app implementations.
- **Facade:** DashboardService exposes one call over four modules.
- **Adapter:** FCM and email clients wrapped behind interfaces so providers can be swapped.
- **Repository and DTO patterns** via Spring Data JPA and mappers.

## 11.5 Authentication flow for web and mobile

Both clients send the **access token as a Bearer header** on every protected call. Only the way the *refresh token* travels differs: a cookie on web, the request body on mobile. CSRF protection is needed only on the cookie path.

| Step | Web (React) | Mobile (Expo) |
| --- | --- | --- |
| Login | POST /auth/login with `X-Client: web` → body returns `accessToken` + `expiresIn`; response sets `dl_refresh` cookie (httpOnly, Secure, SameSite=Strict, Path=/api/v1/auth, Max-Age 30 days). Refresh token is never in the body | POST /auth/login with `X-Client: mobile` → body returns `accessToken` + `refreshToken`; both saved in expo-secure-store |
| Calling the API | `Authorization: Bearer <access token>` from memory (lost on page reload, then silently refreshed) | `Authorization: Bearer <access token>` |
| Refresh | On 401 or about 1 min before expiry: POST /auth/refresh with `credentials: 'include'` and header `X-CSRF: 1`; the cookie carries the refresh token; a rotated cookie is set and a new access token returned | POST /auth/refresh with `{ refreshToken }` in the body; the new pair replaces the stored pair |
| Logout | POST /auth/logout (cookie + X-CSRF) → token revoked, cookie cleared | POST /auth/logout with the refresh token in the body → revoked; secure store cleared; device token unregistered |
| Concurrent refresh | One shared refresh promise in the client; other requests wait for it (avoids triggering reuse detection) | Same pattern |

**CSRF.** Bearer-protected endpoints are not exposed to CSRF, because browsers never attach that header automatically. The cookie endpoints (/auth/refresh and /auth/logout) are protected by SameSite=Strict, a required custom header (`X-CSRF: 1`, which forces a CORS preflight) and an `Origin` check against the allow-list. Spring Security's default CSRF filter is disabled because these three controls replace it.

**CORS.** Allowed origins come from configuration: `https://app.dailylife.…` and staging, plus `http://localhost:5173` in development only. Credentials are allowed only for /api/v1/auth/\*\*. Allowed headers: Authorization, Content-Type, X-CSRF, X-Client, If-Match. Exposed headers: ETag, Location. Native mobile apps are not subject to CORS.

**Token contents.** The access token is a JWT signed with HS256 using a secret of at least 256 bits from the environment (RS256 later if other services need to verify it). Claims are `sub` (user ID), `iat`, `exp` and `jti` only; no email or personal data.



---
[← Back to the Systems Analysis index](README.md)
