# DailyLife API (backend)

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · PostgreSQL · Flyway · JWT

Implements SADS Sections 10–12. Increment 1 delivers: registration, login, refresh-token rotation with reuse
detection, logout, password reset by email, profile and settings, rate limiting, standard error format,
request IDs, OpenAPI docs.

## Run locally (Windows)

Prerequisites: **JDK 21** (`java -version` must show 21) and **Docker Desktop** running.

```bat
cd C:\rn\DailyLife
docker compose -f software-development\infrastructure\docker-compose.yml up -d

cd software-development\backend
run-local.cmd
```

`run-local.cmd` starts the API with the `local` profile (`application-local.yml`): database on port 5440, API on port 8090, email to Mailpit. These ports avoid other projects on the same machine; production still uses `PORT` and the environment variables.

- API: http://localhost:8090/api/v1
- Swagger UI: http://localhost:8090/swagger-ui.html
- Health: http://localhost:8090/actuator/health
- Emails (password reset): http://localhost:8025

`mvnw.cmd` downloads Maven 3.9.11 the first time it runs.

## Test

```bat
mvnw.cmd verify
```

Integration tests start a throwaway PostgreSQL 16 container, so Docker must be running.

## Configuration (environment variables)

| Variable | Example | Notes |
| --- | --- | --- |
| `JDBC_DATABASE_URL` | `jdbc:postgresql://<neon-host>/dailylife?sslmode=require` | Neon gives a `postgresql://` URL; prefix `jdbc:` and move user/password to the next two variables |
| `DB_USERNAME` / `DB_PASSWORD` | | Neon role |
| `JWT_SECRET` | 64 random characters | At least 32 bytes; never commit it |
| `CORS_ALLOWED_ORIGINS` | `https://dailylife-web.onrender.com` | Comma-separated |
| `APP_WEB_BASE_URL` | `https://dailylife-web.onrender.com` | Used in password-reset links |
| `COOKIE_SECURE` | `true` | Must be `true` in production |
| `COOKIE_SAME_SITE` | `Strict` | See open item on same-site hosting below |
| `SMTP_HOST` / `SMTP_PORT` | `smtp-relay.brevo.com` / `587` | Brevo SMTP; leave `SMTP_HOST` empty to log emails instead |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | | Brevo SMTP login and key |
| `MAIL_FROM` | your verified Brevo sender | |
| `SPRING_PROFILES_ACTIVE` | `prod` | Structured JSON logs |

## Module layout

```
com.dailylife
├── auth/      login, refresh, logout, reset; JWT; refresh and reset tokens
├── user/      account, profile, settings, password policy
├── common/    errors, request IDs, rate limiter, mail
└── config/    security, CORS, OpenAPI, properties
```

Modules talk to each other through services and events, never through each other's repositories
(enforced by `ArchitectureTest`).
