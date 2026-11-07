# 1. Project proposal

DailyLife replaces the four to six separate apps people use to run their day with one connected platform on web, Android and iOS. The section follows the IFM3A Deliverable 1 structure: background, current procedures, problem, solution and benefits, then feasibility.

## 1.1 Background

Personal productivity is a crowded but fragmented market. Calendars (Google, Outlook), task apps (Todoist, Microsoft To Do), notes (Notion, Keep), habit trackers and shopping-list apps each solve one slice of daily life. Students and young professionals juggle assignments, work meetings, chores, errands and personal goals at the same time.

## 1.2 Current procedures followed

- **Tasks** sit in a to-do app, a notebook or WhatsApp-to-self messages. There is no link to the calendar.
- **Appointments** are in a phone calendar. Deadlines from university or work often live in a separate LMS or email.
- **Reminders** are set ad hoc as phone alarms, with no record of what they were for.
- **Notes and ideas** are spread across notes apps, screenshots and chats.
- **Shopping, chores, bills and renewals** (later releases) rely on memory, paper lists or shared group chats.

## 1.3 Problem statement

People who manage their lives across disconnected apps face three problems:

1. **No single view of the day.** Nothing shows today's tasks, appointments and reminders together, so items are missed or double-booked.
2. **Information does not connect.** A deadline, the task that serves it, the meeting about it and the notes from that meeting live in different places.
3. **No follow-through support.** Recurring responsibilities, goals and routines rely on memory, and there is no feedback on what keeps getting postponed.

## 1.4 Proposed solution and benefits

A secure, account-based platform with one Spring Boot backend and PostgreSQL database. It is served to a React web app and a React Native mobile app, so data is identical on every device. Modules for tasks, calendar, notes and reminders meet on one daily dashboard. Later releases add goals, habits, shopping, households, analytics, a smart planner and an AI assistant.

| Benefit | How DailyLife delivers it |
| --- | --- |
| One source of truth | Every task, event, note and reminder in one account, synced across web and mobile |
| Fewer missed commitments | Dashboard of today plus scheduled reminders by push, in-app or email |
| Connected information | Tasks linked to events, and later to goals, notes and documents |
| Better routines | Recurring tasks and events now, habits and weekly reviews in Release 1.1 |
| Privacy by design | Server-side ownership checks, hashed credentials, POPIA-aligned retention and deletion |

## 1.5 Feasibility study

**System feasibility (similar systems).** Every individual capability is proven elsewhere: Todoist and Microsoft To Do (tasks), Google Calendar (scheduling), Notion and Keep (notes), Habitica and Streaks (habits), AnyList and OurHome (shopping and chores). DailyLife's difference is integration and one dashboard, not new invention. That keeps the technical risk low and the differentiation in UX.

**Technical feasibility.** The stack is mainstream and matches the developer's existing Java, Spring Boot, Spring Security, PostgreSQL and React experience. The new skills to learn are React Native/Expo and push notifications.

| Component | Technology | Why |
| --- | --- | --- |
| Web frontend | React + TypeScript + Tailwind | Component-based, typed, responsive |
| Mobile | React Native + Expo | One codebase for Android and iOS |
| Backend | Java 21 + Spring Boot (modular monolith) | Existing skill; mature security and data stack |
| Database | PostgreSQL + Flyway | Relational integrity, TIMESTAMPTZ, versioned migrations |
| Notifications | Firebase Cloud Messaging + transactional email | Push for mobile, email for reset and digests |
| Hosting | Vercel (web), Render or similar (API), managed PostgreSQL | Free or low-cost tiers for private development |
| Tooling | GitHub, GitHub Actions, Docker | CI and reproducible environments |

Users need only a modern browser, or a phone on Android 10+ or a supported iOS version, with internet access.

**Economic feasibility.** During private development the cost is close to zero: free tiers and the developer's own time. Known later costs are an Apple Developer account (USD 99 per year), a Google Play registration (once-off USD 25), a domain name, and paid hosting once free-tier limits are reached. The proposed freemium model (Free, Plus, Family, Premium) is a hypothesis to test after launch, not a committed price list.

**Operational feasibility (human factor).** Adoption depends on the app being faster than the habits it replaces. That means quick capture, a useful dashboard on first login, and no setup burden. The main operational risk is one person building and supporting the system, which Sections 15–16 handle through scope control and risk planning.



---
[← Back to the Systems Analysis index](README.md)
