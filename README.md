# DailyLife

**Everything in your day, organised in one place.**

DailyLife is a personal life-management platform — tasks, calendar, notes, reminders and a daily dashboard — delivered as a web app and an Android/iOS app over one Spring Boot API and PostgreSQL database.

The project is run in two roles, in order:

| Folder | Role | What's inside |
| --- | --- | --- |
| [`systems-analysis/`](systems-analysis) | Systems Analyst | Proposal, feasibility, SRS (functional and non-functional requirements, user stories, business rules), UML models, data design, architecture, API contract, UI design, security and POPIA, project plan, risks, configuration management, test plan, metrics, traceability matrix, decision register |
| [`software-development/`](software-development) | Software Developer | `backend/` (Java 21, Spring Boot), `web/` (React + TypeScript), `mobile/` (React Native + Expo), `infrastructure/` (Docker, deployment) |

## Release plan

| Release | Theme | Scope |
| --- | --- | --- |
| 1.0 — **25 Nov 2026** | Daily core | Accounts, dashboard, tasks (subtasks, recurrence), calendar, notes, email/in-app/on-device reminders — web, then Android/iOS via Expo (no store release) |
| 1.1 | Routines and capture | Goals, habits, Life Inbox, weekly review |
| 2.0 | Life admin and sharing | Shopping, responsibilities, households, analytics, timeline |
| 3.0 | Intelligence and automation | Smart planner, automation rules, document vault, offline sync |
| 4.0 | AI assistant | Natural-language commands, calendar sync |

Details: [Scope and release plan](systems-analysis/02-scope-and-release-plan.md).

## Tech stack

Java 21 · Spring Boot · Spring Security · Spring Data JPA · PostgreSQL · Flyway · React + TypeScript · Tailwind CSS · React Native + Expo · Docker · GitHub Actions

**Hosting (free tiers):** API on Render (Docker web service) · web app on Render static site · PostgreSQL on Neon · email via Brevo · mobile builds via Expo EAS — all in Frankfurt. See [decision register](systems-analysis/22-decision-register.md).

## Working conventions

- Every change starts as an issue: **User story**, **Bug** or **Change request** (templates in `.github/ISSUE_TEMPLATE`).
- Branches: `feat/<ISSUE>-short-name`, `fix/<ISSUE>-short-name`, `docs/...`; merged to `main` by pull request.
- Commits follow [Conventional Commits](https://www.conventionalcommits.org) (`feat:`, `fix:`, `docs:`, `chore:`).
- Requirement IDs (`FR-TASK-08`, `NFR-12`, `BR-05`) are referenced in issues, PRs and tests — see the [traceability matrix](systems-analysis/21-traceability-matrix.md).

## Author

Reabetswe Mahlangu — [GitHub](https://github.com/Rea1521) · [LinkedIn](https://www.linkedin.com/in/reabetswe-mahlangu-11540a2a4)
