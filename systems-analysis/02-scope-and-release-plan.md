# 2. Scope and release plan

Release 1.0 is a usable daily core: accounts, dashboard, tasks, calendar, notes and reminders on web and mobile. Every other planned capability is assigned to a later release and only built after the release before it is stable. The table is the scope baseline. Changing it goes through change control (Section 17).

| Release | Theme | Modules and features | Platforms |
| --- | --- | --- | --- |
| 1.0 MVP | Daily core | Registration, login, logout, password reset, profile and settings (timezone, theme, notifications) · Dashboard (today's tasks, upcoming events, reminders, completion stats, quick add) · Tasks (CRUD, priority, due date, categories, subtasks, recurrence, filters, search) · Calendar (day, week and month views, events, recurrence, task–event link, conflict warning) · Notes (CRUD, categories, pin, search) · Reminders (task and event, push, in-app, email) · Account deletion and data export · Life Inbox (quick capture, user picks the type) · Goals and milestones (tasks linked to goals) · Habits (daily or weekly targets, streaks) · Life Responsibilities Tracker (bills and renewals, backed by tasks) · Smart Daily Planner (suggests, user approves) · Weekly life review | Web, then Android and iOS |
| 1.1 | Follow-ups | Habit reminders · Weekly review summary email · Suggested type for Inbox items · Planning hours as a user setting · Items moved out of 1.0 (Section 15.5) | Web + mobile |
| 2.0 | Life admin and sharing | Shopping lists and templates · Households (invite members, chores, shared lists) · Analytics and productivity insights · Life Timeline · Personal Progress Evidence · Decision Journal | Web + mobile |
| 3.0 | Intelligence and automation | Personal Workflow Automation (rules) · Personal Knowledge Connections · Life Balance Monitor · Life Admin Vault (encrypted documents, expiry reminders) · What If? scenario planner · Offline mode and sync | Web + mobile |
| 4.0 | AI assistant | Natural-language capture and commands with confirmation · AI-assisted Inbox classification · Personalised insights · Calendar sync (Google, Outlook) | Web + mobile |

**Scope change of 14 November 2026 (DEC-15).** The first web build covered the daily core but did not yet show what makes DailyLife different from a basic organiser. Six features were therefore brought forward into Release 1.0: the Life Inbox, goals, habits and the weekly review from Release 1.1, the Life Responsibilities Tracker from Release 2.0 and the Smart Daily Planner from Release 3.0. Each builds on the tasks, events and reminders already in place. The effect on the plan is in Section 15.5.

**Explicitly out of scope for Release 1.0:** shared or collaborative data of any kind, file attachments, offline editing, third-party calendar sync, AI features, payments and subscriptions, and an admin web console (admin tasks run as protected API or database scripts).

**Priority method.** Within each release, requirements carry MoSCoW priority (Must, Should, Could, Won't-this-release). Release 1.0 ships when every *Must* requirement passes its acceptance tests (Section 18).

## 2.1 Release 1.0 gates

Web and mobile have separate gates, so mobile work never hides problems in the core product. Mobile starts only once the API is stable and real users have tried the web app.

| Gate | Passes when | Increment |
| --- | --- | --- |
| G0 SRS baseline | Requirements validated with users, open decisions closed, SRS v1.0 tagged in GitHub | 0 |
| G1 Backend and web core complete | All Must FRs for the web pass their acceptance tests on staging; API v1 frozen (additive changes only) | 4 |
| G2 Web private beta | 5–10 testers use the web app for 2 weeks; S1/S2 defects fixed; usability targets (NFR-13) met | 4 → 5 |
| G3 Mobile feature-complete | Android and iOS apps implement all Release 1.0 stories against the frozen API; push works on real devices | 5 |
| G4 Cross-platform verified | A change on one client appears on the other after the next fetch; reminders, timezones and sessions behave the same on both | 6 |
| G5 Release 1.0 | Both clients pass the Release 1.0 exit criteria (Section 18.4) and the configuration audit (Section 17.4) | 6 |

If G3 slips because of R-02 or R-06, web ships as Release 1.0 and mobile follows as 1.0.1. The gates do not move the web release. Gate dates for the 25 November release are in Section 15.5; the beta in G2 is shortened to one week.



---
[← Back to the Systems Analysis index](README.md)
