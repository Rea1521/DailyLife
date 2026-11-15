# 15. Project plan

Release 1.0 is estimated at 454 hours including contingency. At a realistic 12–15 hours a week alongside full-time work, that is about 37 weeks: a target of 1 August 2027 for Release 1.0 alone.

## 15.1 Process model

**Incremental delivery with lightweight Scrum/Kanban** (an incremental process model with agile practices). Each increment is a vertical slice: backend, web UI and tests for one module, deployed to staging. Work runs in 2-week sprints on a GitHub Projects board (Backlog → Ready → In progress → Review → Done) with a WIP limit of 2.

- **Sprint planning (30 min):** choose issues to fit the measured velocity.
- **Sprint review:** demo to one tester and record feedback as issues.
- **Retrospective (15 min):** one thing to keep and one to change, logged in docs/retros.md. This is the SPI loop in Section 20.
- **Definition of Done:** acceptance criteria pass; unit and integration tests green in CI; ownership test added for new endpoints; OpenAPI updated; reviewed via pull request (self-review checklist); deployed to staging.

## 15.2 The 4 Ps and W5HH

| Question | Answer |
| --- | --- |
| Why is the system being developed? | To replace fragmented personal-organisation apps with one connected platform (Section 1) |
| What will be done? | Release 1.0 scope (Section 2) |
| When will it be done? | Increments below; Release 1.0 target 1 Aug 2027 |
| Who is responsible? | Rea: analyst, developer, tester, operator. Testers give feedback |
| Where are they located? | Johannesburg; remote testers |
| How will it be done? | Incremental, Spring Boot + React + React Native, CI/CD (Sections 11, 17) |
| How much of each resource? | 454 hours; under R1,000 in cash before the app-store launch (Section 1.5) |

## 15.3 Work breakdown structure and estimate

Two independent estimates agree within about 10%. That gives reasonable confidence in the total.

| WBS | Work package | Effort (h) |
| --- | --- | --- |
| 1 | Analysis and design: survey, interviews, models, wireframes, validation | 30 |
| 2 | Project setup: monorepo, Docker Compose, CI, Flyway baseline, OpenAPI, error handling | 12 |
| 3 | Auth, user and settings: register, login, refresh rotation, reset email, export, delete | 30 |
| 4 | Tasks: CRUD, categories, subtasks, filters, search | 24 |
| 5 | Recurrence engine: RRULE parsing, rolling tasks, event expansion, exceptions, DST tests | 20 |
| 6 | Calendar: events, views API, links, conflicts | 28 |
| 7 | Notes: CRUD, categories, pin, full-text search | 10 |
| 8 | Reminders and notifications: scheduler, FCM, email, in-app, snooze, missed | 26 |
| 9 | Dashboard API | 8 |
| 10 | Web app: shell, auth, dashboard, tasks, calendar, notes, notifications, settings | 80 |
| 11 | Mobile app: Expo setup, secure storage, all screens, push permissions | 70 |
| 12 | Testing: security, load, accessibility, usability, UAT | 25 |
| 13 | Deployment and operations: environments, backups, monitoring, store builds | 15 |
|  | **Subtotal** | **378** |
|  | Contingency 20% (new skills: Expo, FCM, recurrence) | 76 |
|  | **Total** | **454** |

**Cross-check by story points:** 90 points (Section 7) × about 4 h per point = 360 h, plus non-story work (setup, deployment, analysis) of about 57 h = 417 h before contingency, against 378 h bottom-up. The plan uses the bottom-up figure and recalibrates after Sprint 2 using measured velocity.

## 15.4 Schedule

![Release 1.0 schedule](diagrams/release-1-schedule.png)

The critical path runs Foundation and auth → Tasks and recurrence → Reminders → Mobile → Hardening. Calendar and notes can slip a day without moving the release, because mobile depends only on the API being stable. The 454-hour, 37-week estimate in 15.3 remains the reference for a solo developer working unaided; Section 15.5 is the plan in force.

## 15.5 Accelerated plan: Release 1.0 on 25 November 2026 (supersedes 15.3–15.4)

DEC-14 moves Release 1.0 to **25 November 2026**: deployed for real users on web, with Android and iOS through internal builds and no store release. That is 17 days. The plan is feasible because implementation is AI-assisted and driven directly by this specification, while the analyst acts as product owner, reviewer, tester and operator. Scope is cut to what can be built and tested properly; everything cut is listed and moves to 1.0.1, so no requirement is lost.

**Day-by-day plan**

| Dates (Nov 2026) | Increment | Output | Gate |
| --- | --- | --- | --- |
| 8–10 | 0 Analysis close-out | Quick survey (5–10 people), lo-fi wireframes, accounts created, scope cut agreed, SRS v1.0 tagged | G0 on 10 Nov |
| 9–11 | 1 Foundation and auth | Spring Boot skeleton, Flyway V1, Neon + Render deploy with Docker, CI, register/login/refresh/logout/reset | — |
| 11–13 | 2 Tasks and dashboard | Tasks, categories, subtasks, recurrence engine (DEC-11 spike), dashboard API | — |
| 13–15 | 3 Calendar and notes | Events with recurrence and exceptions, task–event links, conflict warning, notes with search and pin | — |
| 14–16 | 4 Reminders and account | Reminder timer, email via Brevo, in-app notifications, export, deletion | — |
| 11–18 | Web app | React screens built as each API lands; deployed to Render static site | G1 on 18 Nov |
| 18–24 | Web beta | 5–10 testers use the live web app; daily bug triage | G2 starts 18 Nov |
| 17–22 | 5 Mobile app | Expo app on the same API; local-notification reminders; Android APK + iOS Expo Go link | G3 + G4 on 22 Nov |
| 22–24 | 6 Hardening and UAT | Security tests (IDOR, rate limits), exit criteria, fixes, release audit | — |
| 25 | Release 1.0 | Tag v1.0.0, announce to testers | G5 |

**Plan change of 14 November 2026 (DEC-15).** The backend increments and the web app finished ahead of the dates above, so the time gained was spent on the six features brought into Release 1.0. The release date stays 25 November. The mobile increment now carries more scope and is the main schedule risk.

| Dates (Nov 2026) | Work | Status on 15 Nov |
| --- | --- | --- |
| 9–12 | Increments 1 to 4: backend core | Done; tests pass locally |
| 12 | Web app for the daily core | Done; run locally against the API |
| 14–15 | Increment 4b: Inbox, goals, habits, responsibilities, planner and weekly review on the backend and web | Written; awaiting the local build and test |
| 15–21 | Increment 5: mobile app for the daily core, then the six added features | Starting |
| 18–24 | Web beta with testers, in parallel | Not started; needs the deployment |
| 22–24 | Increment 6: deployment, hardening and UAT | Not started |

**Fallback.** If the mobile app cannot cover all six added features by 22 November, it ships with the daily core plus the Inbox, habits and Plan my day, and the remaining screens follow in 1.0.1. The web app is not affected.

**Moved to Release 1.0.1** (target mid-December 2026)

| Item | Reason |
| --- | --- |
| FR-AUTH-12 Log out of all devices | Could priority |
| FR-CAL-05 "This and following" occurrence edits (keep "this occurrence" and "whole series") | Highest-risk recurrence path |
| FR-NOTE-04 Note categories; FR-NOTE-06 Markdown formatting | Should / Could priority |
| FR-REM-03 Server push and device registration (replaced by DEC-13 local notifications) | Needs a development build; not possible in Expo Go on Android |
| FR-REM-06 Snooze | Should priority |
| NFR-21 full load test (1.0 runs a 20-user smoke test) | Time |
| Admin audit table and scripts (20.4) beyond account deletion | Few users in the beta |

**Who does what**

| Analyst and product owner | Development (AI-assisted) |
| --- | --- |
| Create and own the accounts: GitHub repo, Neon (Frankfurt), Render, Brevo (verify sender), Expo, uptime monitor; keep all secrets | Write the backend, web and mobile code, migrations, tests and CI from this spec |
| Run the survey and recruit 5–10 testers | Keep the spec, RTM and decision register in step with the code |
| Review every pull request; test each increment on staging | Fix defects raised from testing |
| Approve gates G0–G5 | Prepare release notes and the audit checklist |

The analyst role needs about 3–5 hours a day for reviews, testing and tester follow-up.



---
[← Back to the Systems Analysis index](README.md)
